package dev.ptc.james.presentation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ptc.james.domain.model.FolderAssignment

/**
 * Hauptbildschirm der App: Root-Ordner wählen, Chips sehen/auswählen,
 * Zielordner zuweisen und den Run starten.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: JamesViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // SAF-Picker: wird OHNE initiale URI gestartet. Eine harte Voreinstellung auf den
    // Download-Ordner (EXTRA_INITIAL_URI) blockiert auf manchen Android-Versionen die
    // Auswahl genau dieses Ordners („zum Schutz deiner Daten … anderen Ordner wählen“).
    // Default-Verhalten bleibt: Der Nutzer navigiert im Picker selbst zu „Download“.
    fun persistPermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Manche Geräte liefern keine persistierbare Berechtigung – dann ohne Persistenz weiter
        }
    }

    val rootPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            persistPermission(uri)
            viewModel.onRootFolderPicked(uri)
        }
    }
    val targetPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            persistPermission(uri)
            viewModel.onTargetFolderPicked(uri)
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("James") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Root-Ordner ---
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.rootUri?.let { "Root: $it" } ?: "Kein Root-Ordner gewählt (Default: Download)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Hinweis: Im Picker in den gewünschten Ordner hinein navigieren, dann „Auswählen“ tippen.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(onClick = { rootPicker.launch(null) }) {
                    Text("Ordner wählen")
                }
            }

            // --- Scan ---
            Button(
                onClick = { viewModel.scan() },
                enabled = state.rootUri != null && !state.scanning
            ) {
                Text(if (state.scanning) "Scanne…" else "Scan starten")
            }

            // --- Chip-Übersicht ---
            if (state.chips.isNotEmpty()) {
                Text("Endungen:", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.chips.forEach { chip ->
                        FilterChip(
                            selected = chip.extension in state.selectedExtensions,
                            onClick = { viewModel.toggleChip(chip.extension) },
                            label = { Text(if (chip.extension.isEmpty()) "(ohne Endung)" else chip.extension) },
                            trailingIcon = { Text("${chip.fileCount}") }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { targetPicker.launch(null) },
                    enabled = state.selectedExtensions.isNotEmpty()
                ) {
                    Text("Ausgewählte Ordner zuweisen (${state.selectedExtensions.size})")
                }
            }

            // --- Zuweisungen ---
            if (state.assignments.isNotEmpty()) {
                Text("Zuweisungen:", style = MaterialTheme.typography.titleMedium)
                state.assignments.forEach { assignment: FolderAssignment ->
                    AssignmentCard(assignment, onRemove = { viewModel.removeAssignment(assignment.targetFolderUri) })
                }
            }

            // --- Run ---
            Button(
                onClick = { viewModel.run() },
                enabled = state.rootUri != null && state.assignments.isNotEmpty() && !state.running
            ) {
                Text(if (state.running) "Läuft…" else "Run: Dateien verschieben")
            }
            if (state.running && state.progressTotal > 0) {
                LinearProgressIndicator(
                    progress = { state.progressDone.toFloat() / state.progressTotal },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("${state.progressDone} / ${state.progressTotal}")
            }
            if (state.message != null) {
                Text(state.message!!, style = MaterialTheme.typography.bodyMedium)
            }
            if (state.scanning) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun AssignmentCard(assignment: FolderAssignment, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = assignment.extensions.joinToString(", ") { it.ifEmpty { "(ohne Endung)" } },
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = assignment.targetFolderUri.substringAfterLast('/'),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = "Zuweisung entfernen")
            }
        }
    }
}
