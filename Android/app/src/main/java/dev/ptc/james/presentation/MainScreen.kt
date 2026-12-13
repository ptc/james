package dev.ptc.james.presentation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ptc.james.domain.model.ExtensionChip
import dev.ptc.james.domain.model.FolderAssignment
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/** Aktiver Drag-Vorgang: gezogener Chip + aktuelle Finger-Position (global). */
private data class ChipDrag(val extension: String, val position: Offset)

/** Bereich (px) am oberen/unteren Rand der Ordnerliste, in dem auto-gescrollt wird. */
private const val AUTOSCROLL_EDGE_DP = 56f

/**
 * Hauptbildschirm der App – zweispaltig:
 * links Root/Scan/Chips/Zuweisungen/Run, rechts die Ordnerliste als eigene Spalte
 * (mit Auto-Scroll beim Drag & Drop an den Rändern).
 *
 * - Root-Ordner wird über einen In-App-Ordnerbrowser gewählt (kein Textfeld), Default: Download.
 * - Endungs-Chips sind bunt (Farbe pro Endung) und per Drag & Drop auf Ordner ziehbar.
 * - Als Drop-Ziele dienen Unterordner des Root plus frei gewählte Ordner im System.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: JamesViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // Drag & Drop: aktuell gezogener Chip + globale Bounds der Ordner-Zeilen (Hit-Test)
    var drag by remember { mutableStateOf<ChipDrag?>(null) }
    val folderBounds = remember { mutableStateMapOf<String, Rect>() }
    var folderListBounds by remember { mutableStateOf<Rect?>(null) }
    val folderListState = rememberLazyListState()

    // Auto-Scroll der Ordnerliste, solange ein Chip gedraggt wird und nahe am Rand ist
    LaunchedEffect(drag) {
        while (drag != null) {
            val d = drag!!
            val bounds = folderListBounds
            if (bounds != null) {
                val edge = AUTOSCROLL_EDGE_DP * context.resources.displayMetrics.density
                when {
                    d.position.y < bounds.top + edge -> folderListState.scrollBy(-160f)
                    d.position.y > bounds.bottom - edge -> folderListState.scrollBy(160f)
                }
            }
            delay(16)
        }
    }

    // Berechtigungs-Status aktualisieren, wenn die App wieder in den Vordergrund kommt
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissionStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Dialog: neuen Ordner im Root anlegen
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Neuer Ordner") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Ordnername") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createFolderInRoot(newFolderName)
                    newFolderName = ""
                    showNewFolderDialog = false
                }) { Text("Anlegen") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Abbrechen") }
            }
        )
    }

    // Ordner-Browser: Root-Ordner ODER Zielordner auswählen (ersetzt Textfelder)
    if (state.browsePath != null) {
        val isRootMode = state.browseMode == JamesViewModel.BrowseMode.ROOT
        RootBrowserDialog(
            title = if (isRootMode) "Root-Ordner wählen" else "Zielordner wählen",
            confirmLabel = if (isRootMode) "Diesen Ordner als Root verwenden" else "Diesen Ordner als Ziel verwenden",
            currentPath = state.browsePath!!,
            folders = state.rootFolders,
            onEnter = { viewModel.browseTo(it) },
            onUp = { viewModel.browseUp() },
            onConfirm = { viewModel.confirmBrowsedFolder() },
            onDismiss = { viewModel.closeRootBrowser() }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("James") }) }
    ) { padding ->
        // WICHTIG: innerPadding des Scaffold auf die Content-Wurzel anwenden,
        // sonst liegen die obersten Inhalte unter der TopAppBar
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // --- Oben über die ganze Breite: Root-Ordner (Anzeige + Browser) ---
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.rootPath ?: "…",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(onClick = { viewModel.openRootBrowser() }) {
                        Text("Ordner wählen")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                // --- Linke Spalte: Scan, Chips, Zuweisungen, Run ---
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Berechtigung
                    if (!state.hasAllFilesAccess) {
                        Text(
                            text = "Damit James Dateien verschieben darf, wird „Zugriff auf alle Dateien“ benötigt.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Berechtigung erteilen")
                        }
                    }

                    // Scan
                    Button(
                        onClick = { viewModel.scan() },
                        enabled = state.rootPath != null && !state.scanning && state.hasAllFilesAccess,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (state.scanning) "Scanne…" else "Scan starten")
                    }

                    // Bunte Endungs-Chips (dragbar)
                    if (state.chips.isNotEmpty()) {
                        Text("Endungen (auf einen Ordner rechts ziehen):", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.chips.forEach { chip ->
                                DraggableChip(
                                    chip = chip,
                                    selected = chip.extension in state.selectedExtensions,
                                    onToggle = { viewModel.toggleChip(chip.extension) },
                                    onDragStart = { globalPos -> drag = ChipDrag(chip.extension, globalPos) },
                                    onDragMove = { amount ->
                                        drag?.let { d -> drag = d.copy(position = d.position + amount) }
                                    },
                                    onDragEnd = {
                                        val d = drag
                                        if (d != null) {
                                            val target = folderBounds.entries
                                                .firstOrNull { it.value.contains(d.position) }
                                                ?.key
                                            if (target != null) {
                                                viewModel.assignChipsToFolder(setOf(d.extension), target)
                                            }
                                        }
                                        drag = null
                                    }
                                )
                            }
                        }
                    }

                    // Zuweisungen
                    if (state.assignments.isNotEmpty()) {
                        Text("Zuweisungen:", style = MaterialTheme.typography.titleMedium)
                        state.assignments.forEach { assignment: FolderAssignment ->
                            AssignmentCard(
                                assignment,
                                onRemove = { viewModel.removeAssignment(assignment.targetFolderPath) }
                            )
                        }
                    }

                    // Run
                    Button(
                        onClick = { viewModel.run() },
                        enabled = state.rootPath != null && state.assignments.isNotEmpty() && !state.running && state.hasAllFilesAccess,
                        modifier = Modifier.fillMaxWidth()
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

                // --- Rechte Spalte: Ordnerliste (Drop-Ziele) mit Auto-Scroll, 50 % Breite ---
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Zielordner", style = MaterialTheme.typography.titleMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.openTargetBrowser() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Anderer Ordner…")
                        }
                        OutlinedButton(
                            onClick = { showNewFolderDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Neu")
                        }
                    }
                    val allTargets = state.rootFolders + state.extraTargetFolders
                    if (allTargets.isEmpty()) {
                        Text(
                            "(noch keine Ordner – „Neu“ oder „Anderer Ordner…“)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    LazyColumn(
                        state = folderListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { folderListBounds = it.boundsInWindow() },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allTargets, key = { it }) { folderPath ->
                            FolderDropTarget(
                                folderPath = folderPath,
                                highlighted = drag != null && folderBounds[folderPath]?.contains(drag!!.position) == true,
                                onBounds = { folderBounds[folderPath] = it }
                            )
                        }
                    }
                }
                }  // innere Row (zwei Spalten)
            }  // äußere Column (Top-Zeile + zwei Spalten)

            // --- Drag-Ghost: gezogener Chip schwebt über dem Finger ---
            drag?.let { d ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorForExtension(d.extension),
                    shadowElevation = 8.dp,
                    modifier = Modifier.offset { IntOffset(d.position.x.roundToInt(), d.position.y.roundToInt()) - IntOffset(40, 20) }
                ) {
                    Text(
                        text = d.extension.ifEmpty { "(ohne Endung)" },
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Bunter, per Drag & Drop ziehbarer Endungs-Chip. */
@Composable
private fun DraggableChip(
    chip: ExtensionChip,
    selected: Boolean,
    onToggle: () -> Unit,
    onDragStart: (globalPos: Offset) -> Unit,
    onDragMove: (dragAmount: Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val base = colorForExtension(chip.extension)
    var chipGlobal by remember { mutableStateOf(Offset.Zero) }
    FilterChip(
        selected = selected,
        onClick = onToggle,
        label = { Text(if (chip.extension.isEmpty()) "(ohne Endung)" else chip.extension) },
        trailingIcon = { Text("${chip.fileCount}") },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = base.copy(alpha = 0.30f),
            selectedContainerColor = base,
            labelColor = base.copy(alpha = 0.95f),
            selectedLabelColor = Color.White
        ),
        modifier = Modifier
            .onGloballyPositioned { chipGlobal = it.boundsInWindow().topLeft }
            .pointerInput(chip.extension) {
                detectDragGestures(
                    onDragStart = { pos -> onDragStart(chipGlobal + pos) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragMove(dragAmount)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
    )
}

/** Ordner-Zeile als Drop-Ziel für Chips (Highlight beim Darüberziehen). */
@Composable
private fun FolderDropTarget(folderPath: String, highlighted: Boolean, onBounds: (Rect) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (highlighted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Folder, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = File(folderPath).name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** In-App-Ordnerbrowser zum Auswählen von Root- oder Zielordnern. */
@Composable
private fun RootBrowserDialog(
    title: String,
    confirmLabel: String,
    currentPath: String,
    folders: List<String>,
    onEnter: (String) -> Unit,
    onUp: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(currentPath, style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onUp)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(".. (eine Ebene hoch)")
                }
                folders.forEach { path ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEnter(path) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(File(path).name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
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
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    assignment.targetFolderPath,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = "Zuweisung entfernen")
            }
        }
    }
}
