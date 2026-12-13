package dev.ptc.james.presentation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.ptc.james.data.prefs.AssignmentRepositoryImpl
import dev.ptc.james.data.saf.SafFileMover
import dev.ptc.james.data.saf.SafFolderScanner
import dev.ptc.james.data.saf.SafTargetFolder
import dev.ptc.james.data.saf.treeUriToDocumentUri
import dev.ptc.james.domain.model.ExtensionChip
import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.model.FolderAssignment
import dev.ptc.james.domain.move.filesForAssignment
import dev.ptc.james.domain.move.planMoves
import dev.ptc.james.domain.scan.FolderScanner
import dev.ptc.james.domain.scan.groupByExtension
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Zentrales ViewModel: hält den UI-State und verdrahtet Domain-Logik mit Data-Schicht.
 */
class JamesViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner: FolderScanner = SafFolderScanner(application)
    private val repository = AssignmentRepositoryImpl(application)
    private val mover = SafFileMover(application)
    private val targetFolder = SafTargetFolder(application)

    /** Aktueller UI-State. */
    data class UiState(
        val rootUri: String? = null,
        val chips: List<ExtensionChip> = emptyList(),
        val selectedExtensions: Set<String> = emptySet(),
        val assignments: List<FolderAssignment> = emptyList(),
        val scanning: Boolean = false,
        val running: Boolean = false,
        val progressDone: Int = 0,
        val progressTotal: Int = 0,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Zuletzt gescannte Dateien – Basis für den Run. */
    private var lastScannedFiles: List<FileEntry> = emptyList()

    init {
        // Gespeicherte Werte (Root-Ordner, Zuweisungen) laden
        viewModelScope.launch {
            _state.update {
                it.copy(
                    rootUri = repository.getRootUri(),
                    assignments = repository.getAssignments()
                )
            }
        }
    }

    /** Wird aufgerufen, wenn der Nutzer den Root-Ordner über den SAF-Picker gewählt hat. */
    fun onRootFolderPicked(uri: Uri) {
        viewModelScope.launch {
            repository.setRootUri(uri.toString())
            _state.update { it.copy(rootUri = uri.toString(), message = null) }
            scan()
        }
    }

    /** Scannt den Root-Ordner rekursiv und aktualisiert die Chip-Übersicht. */
    fun scan() {
        val root = state.value.rootUri ?: return
        viewModelScope.launch {
            _state.update { it.copy(scanning = true, message = null) }
            try {
                // Zielordner der Zuweisungen werden beim Scan ausgespart
                val skipDirs = state.value.assignments.map { treeUriToDocumentUri(it.targetFolderUri) }.toSet()
                lastScannedFiles = scanner.scan(root, skipDirs)
                _state.update {
                    it.copy(chips = groupByExtension(lastScannedFiles), scanning = false)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(scanning = false, message = "Scan fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}")
                }
            }
        }
    }

    /** (De-)selektiert einen Endungs-Chip. */
    fun toggleChip(extension: String) {
        _state.update {
            val sel = it.selectedExtensions.toMutableSet()
            if (extension in sel) sel.remove(extension) else sel.add(extension)
            it.copy(selectedExtensions = sel)
        }
    }

    /** Wird aufgerufen, wenn der Nutzer einen Zielordner für die ausgewählten Chips gewählt hat. */
    fun onTargetFolderPicked(uri: Uri) {
        val selected = state.value.selectedExtensions
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val current = repository.getAssignments().toMutableList()
            val existingIndex = current.indexOfFirst { it.targetFolderUri == uri.toString() }
            if (existingIndex >= 0) {
                // Ordner bereits zugewiesen: Endungen hinzumischen
                val merged = current[existingIndex].extensions + selected
                current[existingIndex] = current[existingIndex].copy(extensions = merged)
            } else {
                current += FolderAssignment(targetFolderUri = uri.toString(), extensions = selected)
            }
            repository.setAssignments(current)
            _state.update { it.copy(assignments = current, selectedExtensions = emptySet()) }
        }
    }

    /** Entfernt eine Zuweisung. */
    fun removeAssignment(targetFolderUri: String) {
        viewModelScope.launch {
            val current = repository.getAssignments().filterNot { it.targetFolderUri == targetFolderUri }
            repository.setAssignments(current)
            _state.update { it.copy(assignments = current) }
        }
    }

    /**
     * Führt den Run aus: verschiebt alle Dateien mit zugewiesener Endung in die Zielordner.
     * Dateien ohne Zuweisung bleiben liegen.
     */
    fun run() {
        val root = state.value.rootUri ?: return
        viewModelScope.launch {
            _state.update { it.copy(running = true, message = null, progressDone = 0, progressTotal = 0) }
            try {
                var moved = 0
                for (assignment in state.value.assignments) {
                    val relevant = filesForAssignment(lastScannedFiles, assignment)
                    if (relevant.isEmpty()) continue
                    val existing = targetFolder.listChildNames(assignment.targetFolderUri)
                    val moves = planMoves(relevant, existing)
                    _state.update { it.copy(progressTotal = it.progressTotal + moves.size) }
                    mover.moveAll(root, assignment.targetFolderUri, moves) { _, _ ->
                        _state.update { it.copy(progressDone = it.progressDone + 1) }
                    }
                    moved += moves.size
                }
                _state.update {
                    it.copy(running = false, message = "Fertig: $moved Datei(en) verschoben.")
                }
                scan() // Übersicht aktualisieren
            } catch (e: Exception) {
                _state.update {
                    it.copy(running = false, message = "Run fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}")
                }
            }
        }
    }
}
