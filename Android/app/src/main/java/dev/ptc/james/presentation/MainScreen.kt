package dev.ptc.james.presentation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ptc.james.domain.model.FolderAssignment

/**
 * Hauptbildschirm der App: Root-Ordner (Default: Download), Chips sehen/auswählen,
 * Zielordner zuweisen und den Run starten.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: JamesViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Berechtigungs-Status aktualisieren, wenn die App wieder in den Vordergrund kommt
    // (z. B. nach dem Erteilen von „Zugriff auf alle Dateien" in den Settings)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissionStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Dialog: Zielordner-Pfad für die ausgewählten Chips
    var showAssignDialog by remember { mutableStateOf(false) }
    var targetPath by remember { mutableStateOf("") }
    if (showAssignDialog) {
        AlertDialog(
            onDismissRequest = { showAssignDialog = false },
            title = { Text("Zielordner für ${state.selectedExtensions.size} Endung(en)") },
            text = {
                OutlinedTextField(
                    value = targetPath,
                    onValueChange = { targetPath = it },
                    label = { Text("Zielordner-Pfad") },
                    singleLine = true,
                    placeholder = { Text((state.rootPath ?: "") + "/Neu") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.assignSelectedToFolder(targetPath.trim())
                    showAssignDialog = false
                }) { Text("Zuweisen") }
            },
            dismissButton = {
                TextButton(onClick = { showAssignDialog = false }) { Text("Abbrechen") }
            }
        )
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
            // --- Berechtigung „Zugriff auf alle Dateien" ---
            if (!state.hasAllFilesAccess) {
                Text(
                    text = "Damit James Dateien verschieben darf, wird „Zugriff auf alle Dateien“ benötigt.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(onClick = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }) {
                    Text("Berechtigung erteilen")
                }
            }

            // --- Root-Ordner ---
            OutlinedTextField(
                value = state.rootPath ?: "",
                onValueChange = { viewModel.setRootPath(it) },
                label = { Text("Root-Ordner (Default: Download)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // --- Scan ---
            Button(
                onClick = { viewModel.scan() },
                enabled = state.rootPath != null && !state.scanning && state.hasAllFilesAccess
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
                    onClick = {
                        targetPath = (state.rootPath ?: "") + "/Zugewiesen"
                        showAssignDialog = true
                    },
                    enabled = state.selectedExtensions.isNotEmpty()
                ) {
                    Text("Ausgewählte Ordner zuweisen (${state.selectedExtensions.size})")
                }
            }

            // --- Zuweisungen ---
            if (state.assignments.isNotEmpty()) {
                Text("Zuweisungen:", style = MaterialTheme.typography.titleMedium)
                state.assignments.forEach { assignment: FolderAssignment ->
                    AssignmentCard(assignment, onRemove = { viewModel.removeAssignment(assignment.targetFolderPath) })
                }
            }

            // --- Run ---
            Button(
                onClick = { viewModel.run() },
                enabled = state.rootPath != null && state.assignments.isNotEmpty() && !state.running && state.hasAllFilesAccess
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
                    text = assignment.targetFolderPath,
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
