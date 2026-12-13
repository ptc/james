package dev.ptc.james.presentation

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.ptc.james.R
import dev.ptc.james.data.fs.FileSystemBrowser
import dev.ptc.james.data.fs.JamesConfigFile
import dev.ptc.james.data.fs.FileSystemMover
import dev.ptc.james.data.fs.FileSystemScanner
import dev.ptc.james.data.prefs.AssignmentRepositoryImpl
import dev.ptc.james.domain.model.ExtensionChip
import dev.ptc.james.domain.model.FileEntry
import dev.ptc.james.domain.model.FolderAssignment
import dev.ptc.james.domain.model.ThemeMode
import dev.ptc.james.domain.move.filesForAssignment
import dev.ptc.james.domain.move.planMoves
import dev.ptc.james.domain.scan.FolderScanner
import dev.ptc.james.domain.scan.groupByExtension
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Zentrales ViewModel: hält den UI-State und verdrahtet Domain-Logik mit der Data-Schicht.
 *
 * Dateizugriff direkt über das Dateisystem (erfordert „Zugriff auf alle Dateien“).
 */
class JamesViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner: FolderScanner = FileSystemScanner()
    private val mover = FileSystemMover()
    private val browser = FileSystemBrowser()
    private val repository = AssignmentRepositoryImpl(application)

    /** Modus des Ordner-Browsers. */
    enum class BrowseMode { ROOT, TARGET }

    /** Aktueller UI-State. */
    data class UiState(
        val rootPath: String? = null,
        val hasAllFilesAccess: Boolean = false,
        val chips: List<ExtensionChip> = emptyList(),
        val selectedExtensions: Set<String> = emptySet(),
        val assignments: List<FolderAssignment> = emptyList(),
        /** Unterordner des Root-Ordners (Drop-Ziele für die Chips). */
        val rootFolders: List<String> = emptyList(),
        /** Zusätzlich ausgewählte Zielordner außerhalb des Root (Drop-Ziele). */
        val extraTargetFolders: List<String> = emptyList(),
        /** Anzahl der Dateien pro Ordner (für die Anzeige in der Ordnerliste). */
        val folderFileCounts: Map<String, Int> = emptyMap(),
        /** Aufgeklappte Ordner in der Liste (zeigen ihre Dateien an). */
        val expandedFolders: Set<String> = emptySet(),
        /** Dateien pro aufgeklapptem Ordner. */
        val folderFiles: Map<String, List<dev.ptc.james.domain.model.FolderFileInfo>> = emptyMap(),
        /** Aktueller Pfad im Ordner-Browser; null = Browser geschlossen. */
        val browsePath: String? = null,
        val browseMode: BrowseMode = BrowseMode.ROOT,
        val scanning: Boolean = false,
        val running: Boolean = false,
        /** Darstellungsmodus (System/Hell/Dunkel) – in den Einstellungen änderbar. */
        val themeMode: ThemeMode = ThemeMode.SYSTEM,
        /** Ob die `.james`-Config-Datei im Root-Ordner geschrieben wird (Default: an). */
        val jamesConfigEnabled: Boolean = true,
        val progressDone: Int = 0,
        val progressTotal: Int = 0,
        val message: String? = null
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Zuletzt gescannte Dateien – Basis für den Run. */
    private var lastScannedFiles: List<FileEntry> = emptyList()

    init {
        viewModelScope.launch {
            val root = repository.getRootPath() ?: defaultRootPath()
            _state.update {
                it.copy(
                    rootPath = root,
                    assignments = repository.getAssignments(),
                    themeMode = repository.getThemeMode(),
                    jamesConfigEnabled = repository.getJamesConfigEnabled(),
                    hasAllFilesAccess = Environment.isExternalStorageManager()
                )
            }
            loadConfigFromRoot(root) // .james-Datei einlesen, falls vorhanden
            refreshRootFolders()
            scan() // beim Start automatisch scannen
        }
    }

    /** Default-Root: der Download-Ordner. */
    fun defaultRootPath(): String =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath

    /** Aktualisiert den Status der Berechtigung „Zugriff auf alle Dateien“ (z. B. nach Rückkehr aus den Settings). */
    fun refreshPermissionStatus() {
        _state.update { it.copy(hasAllFilesAccess = Environment.isExternalStorageManager()) }
    }

    /** Setzt den Darstellungsmodus (System/Hell/Dunkel) und speichert ihn persistent. */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            _state.update { it.copy(themeMode = mode) }
        }
    }

    /** Setzt den Root-Ordner (Pfad), speichert ihn persistent, lädt die Unterordner und startet automatisch einen Scan. */
    fun setRootPath(path: String) {
        viewModelScope.launch {
            repository.setRootPath(path)
            _state.update { it.copy(rootPath = path, message = null) }
            loadConfigFromRoot(path) // .james-Datei des neuen Root einlesen
            refreshRootFolders()
            scan()
        }
    }

    /** Persistiert Zuweisungen im DataStore UND (falls aktiviert) als `.james`-Datei im Root-Ordner. */
    private suspend fun persistAssignments(assignments: List<FolderAssignment>) {
        repository.setAssignments(assignments)
        state.value.rootPath?.let { root ->
            if (state.value.jamesConfigEnabled) {
                runCatching { JamesConfigFile.write(root, assignments) }
            }
        }
    }

    /** Schaltet die `.james`-Config-Datei in den Einstellungen um (Default: an). */
    fun setJamesConfigEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setJamesConfigEnabled(enabled)
            _state.update { it.copy(jamesConfigEnabled = enabled) }
            state.value.rootPath?.let { root ->
                if (enabled) {
                    // sofort aktuelle Zuweisungen schreiben
                    runCatching { JamesConfigFile.write(root, state.value.assignments) }
                } else {
                    // deaktiviert: vorhandene Datei entfernen
                    runCatching { File(root, JamesConfigFile.FILE_NAME).delete() }
                }
            }
        }
    }

    /** Liest `<root>/.james` ein und übernimmt die Zuweisungen (z. B. nach App-Neuinstallation). */
    private suspend fun loadConfigFromRoot(root: String) {
        val fromFile = JamesConfigFile.read(root) ?: return
        if (fromFile.isEmpty()) return
        repository.setAssignments(fromFile)
        _state.update { it.copy(assignments = fromFile) }
    }

    /** Lädt die Unterordner des aktuellen Root-Ordners (Drop-Ziele) inkl. Dateizahl pro Ordner. */
    fun refreshRootFolders() {
        val root = state.value.rootPath ?: return
        viewModelScope.launch {
            val dirs = browser.listDirs(root).map { it.absolutePath }
            val counts = (dirs + state.value.extraTargetFolders).associateWith { browser.countFiles(it) }
            _state.update { it.copy(rootFolders = dirs, folderFileCounts = counts) }
        }
    }

    // --- Ordner-Browser (Root-Auswahl ohne Textfeld) ---

    /** Öffnet den Browser im aktuellen Root-Ordner (Modus: Root wählen). */
    fun openRootBrowser() {
        val start = state.value.rootPath ?: defaultRootPath()
        viewModelScope.launch {
            val dirs = browser.listDirs(start)
            _state.update {
                it.copy(browsePath = start, browseMode = BrowseMode.ROOT, rootFolders = dirs.map { f -> f.absolutePath })
            }
        }
    }

    /**
     * Öffnet den Browser eine Ebene ÜBER dem Root (Modus: Zielordner wählen) –
     * so lassen sich auch Ordner auf gleicher Ebene wie Download oder ganz woanders
     * als Drop-Ziel/Zielordner auswählen.
     */
    fun openTargetBrowser() {
        val root = state.value.rootPath ?: defaultRootPath()
        val start = java.io.File(root).parentFile?.absolutePath ?: root
        viewModelScope.launch {
            val dirs = browser.listDirs(start)
            _state.update {
                it.copy(browsePath = start, browseMode = BrowseMode.TARGET, rootFolders = dirs.map { f -> f.absolutePath })
            }
        }
    }

    /** Navigiert im Browser in einen Unterordner. */
    fun browseTo(path: String) {
        viewModelScope.launch {
            val dirs = browser.listDirs(path)
            _state.update { it.copy(browsePath = path, rootFolders = dirs.map { it.absolutePath }) }
        }
    }

    /** Navigiert im Browser eine Ebene hoch. */
    fun browseUp() {
        val current = state.value.browsePath ?: return
        val parent = java.io.File(current).parentFile?.absolutePath ?: return
        browseTo(parent)
    }

    /** Übernimmt den aktuell gebrowsten Ordner: als Root (Modus ROOT) oder als zusätzliches Drop-Ziel (Modus TARGET). */
    fun confirmBrowsedFolder() {
        val path = state.value.browsePath ?: return
        if (state.value.browseMode == BrowseMode.ROOT) {
            setRootPath(path)
        } else {
            _state.update {
                it.copy(
                    extraTargetFolders = (it.extraTargetFolders + path).distinct(),
                    browsePath = null
                )
            }
            refreshRootFolders()
        }
    }

    /** Schließt den Browser. */
    fun closeRootBrowser() {
        _state.update { it.copy(browsePath = null) }
        refreshRootFolders()
    }

    /** Legt im Root-Ordner einen neuen Unterordner an. */
    fun createFolderInRoot(name: String): String? {
        val root = state.value.rootPath ?: return null
        var created: String? = null
        viewModelScope.launch {
            created = browser.createDir(root, name.trim())
            refreshRootFolders()
        }
        return created
    }

    /** Scannt den Root-Ordner rekursiv und aktualisiert die Chip-Übersicht. */
    fun scan() {
        val root = state.value.rootPath ?: return
        viewModelScope.launch {
            _state.update { it.copy(scanning = true, message = null) }
            try {
                // Zielordner der Zuweisungen werden beim Scan ausgespart
                val skipDirs = state.value.assignments.map { it.targetFolderPath }.toSet()
                lastScannedFiles = scanner.scan(root, skipDirs)
                _state.update {
                    it.copy(chips = groupByExtension(lastScannedFiles), scanning = false)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(scanning = false, message = getApplication<Application>().getString(R.string.scan_failed, e.message ?: e.javaClass.simpleName))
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

    /** Weist beliebige Endungen (z. B. per Drag & Drop) einem Zielordner zu. */
    fun assignChipsToFolder(extensions: Set<String>, targetPath: String) {
        if (extensions.isEmpty() || targetPath.isBlank()) return
        viewModelScope.launch {
            val current = repository.getAssignments().toMutableList()
            val existingIndex = current.indexOfFirst { it.targetFolderPath == targetPath }
            if (existingIndex >= 0) {
                val merged = current[existingIndex].extensions + extensions
                current[existingIndex] = current[existingIndex].copy(extensions = merged)
            } else {
                current += FolderAssignment(targetFolderPath = targetPath, extensions = extensions)
            }
            persistAssignments(current)
            _state.update { it.copy(assignments = current) }
        }
    }

    /** Weist die ausgewählten Endungs-Chips einem Zielordner (Pfad) zu. */
    fun assignSelectedToFolder(targetPath: String) {
        val selected = state.value.selectedExtensions
        if (selected.isEmpty() || targetPath.isBlank()) return
        viewModelScope.launch {
            val current = repository.getAssignments().toMutableList()
            val existingIndex = current.indexOfFirst { it.targetFolderPath == targetPath }
            if (existingIndex >= 0) {
                // Ordner bereits zugewiesen: Endungen hinzumischen
                val merged = current[existingIndex].extensions + selected
                current[existingIndex] = current[existingIndex].copy(extensions = merged)
            } else {
                current += FolderAssignment(targetFolderPath = targetPath, extensions = selected)
            }
            persistAssignments(current)
            _state.update { it.copy(assignments = current, selectedExtensions = emptySet()) }
        }
    }

    /** Klappt einen Ordner in der Liste auf (lädt seine Dateien) bzw. zu. */
    fun toggleFolderExpanded(path: String) {
        val expanded = state.value.expandedFolders
        if (path in expanded) {
            _state.update { it.copy(expandedFolders = expanded - path) }
        } else {
            _state.update { it.copy(expandedFolders = expanded + path) }
            viewModelScope.launch {
                val files = browser.listFiles(path)
                _state.update { it.copy(folderFiles = it.folderFiles + (path to files)) }
            }
        }
    }

    /** Entfernt eine einzelne Endung aus einer Zuweisung (wenn danach keine übrig bleibt, wird die Zuweisung gelöscht). */
    fun removeExtensionFromAssignment(targetFolderPath: String, extension: String) {
        viewModelScope.launch {
            val current = repository.getAssignments().mapNotNull { a ->
                if (a.targetFolderPath == targetFolderPath) {
                    val remaining = a.extensions - extension
                    if (remaining.isEmpty()) null else a.copy(extensions = remaining)
                } else a
            }
            persistAssignments(current)
            _state.update { it.copy(assignments = current) }
        }
    }

    /** Entfernt eine Zuweisung. */
    fun removeAssignment(targetFolderPath: String) {
        viewModelScope.launch {
            val current = repository.getAssignments().filterNot { it.targetFolderPath == targetFolderPath }
            persistAssignments(current)
            _state.update { it.copy(assignments = current) }
        }
    }

    /**
     * Führt den Run aus: verschiebt alle Dateien mit zugewiesener Endung in die Zielordner.
     * Dateien ohne Zuweisung bleiben liegen.
     */
    fun run() {
        val root = state.value.rootPath ?: return
        viewModelScope.launch {
            _state.update { it.copy(running = true, message = null, progressDone = 0, progressTotal = 0) }
            try {
                // Vor jedem Run frisch scannen, damit Zähler und Verschiebung konsistent sind
                // (sonst wären lastScannedFiles leer, wenn ohne vorherigen Scan „Run“ gedrückt wurde)
                val skipDirs = state.value.assignments.map { it.targetFolderPath }.toSet()
                lastScannedFiles = scanner.scan(root, skipDirs)
                var moved = 0
                for (assignment in state.value.assignments) {
                    val relevant = filesForAssignment(lastScannedFiles, assignment)
                    if (relevant.isEmpty()) continue
                    val existing = mover.listTargetNames(assignment.targetFolderPath)
                    val moves = planMoves(relevant, existing)
                    _state.update { it.copy(progressTotal = it.progressTotal + moves.size) }
                    mover.moveAll(root, assignment.targetFolderPath, moves) { _, _ ->
                        _state.update { it.copy(progressDone = it.progressDone + 1) }
                    }
                    moved += moves.size
                }
                _state.update {
                    it.copy(running = false, message = getApplication<Application>().resources.getQuantityString(R.plurals.run_done, moved, moved))
                }
                scan() // Chip-Übersicht aktualisieren
                refreshRootFolders() // Datei-Anzahl pro Ordner aktualisieren
                // aufgeklappte Ordner neu laden, damit deren Dateiliste stimmt
                state.value.expandedFolders.forEach { path ->
                    viewModelScope.launch {
                        val files = browser.listFiles(path)
                        _state.update { it.copy(folderFiles = it.folderFiles + (path to files)) }
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(running = false, message = getApplication<Application>().getString(R.string.run_failed, e.message ?: e.javaClass.simpleName))
                }
            }
        }
    }
}
