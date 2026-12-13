package dev.ptc.james.presentation

import androidx.compose.animation.animateContentSize
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.ptc.james.R
import dev.ptc.james.domain.model.ExtensionChip
import dev.ptc.james.domain.model.FolderFileInfo
import dev.ptc.james.domain.model.ThemeMode
import dev.ptc.james.domain.util.formatSize
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

/** Aktiver Drag-Vorgang: gezogener Chip + aktuelle Finger-Position (global). */
private data class ChipDrag(val extension: String, val position: Offset)

/**
 * Öffnet einen Ordner im Dateimanager – direkt in diesem Ordner.
 * Pfade auf dem externen Speicher (z. B. Download) gehen über die DocumentsContract-URI
 * des Systems („primary:…“), die den System-Dateimanager genau in diesem Ordner öffnet.
 * Alle anderen Pfade fallen auf FileProvider (content://) zurück, da file://-URIs ab
 * targetSdk 24 an andere Apps nicht mehr weitergegeben werden dürfen.
 */
private fun openInFileManager(context: Context, path: String) {
    val file = File(path)
    val externalRoot = Environment.getExternalStorageDirectory().absolutePath
    val docUri = if (file.absolutePath.startsWith(externalRoot)) {
        val rel = file.absolutePath.removePrefix(externalRoot).trimStart('/')
        DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:$rel")
    } else null

    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (docUri != null) {
            setDataAndType(docUri, "vnd.android.document/directory")
        } else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            setDataAndType(uri, "resource/folder")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Fallback: FileProvider-URI über Chooser (Dateimanager ohne DocumentsContract-Support)
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "resource/folder")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallback, context.getString(R.string.open_in_file_manager)))
        } catch (_: ActivityNotFoundException) {
            // kein Dateimanager installiert – nichts weiter tun
        }
    }
}

/** Rand (dp) am Listenrand, in dem beim Drag auto-gescrollt wird. */
private const val AUTOSCROLL_EDGE_DP = 56f

/** Ab dieser Breite gilt das Layout als Tablet (zweispaltig). */
private val TABLET_MIN_WIDTH = 600.dp

/**
 * Hauptbildschirm – responsiv:
 * - Telefon: oben Endungs-Chips als fixierte einzeilige horizontal scrollbare Zeile,
 *   darunter die scrollbare Ordnerliste.
 * - Tablet (>= 600 dp): links die Chips, rechts die scrollbare Ordnerliste.
 * Run als feste Bottom-Bar, Settings (Root-Wahl, Berechtigung) in der TopAppBar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen(viewModel: JamesViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var drag by remember { mutableStateOf<ChipDrag?>(null) }
    val folderBounds = remember { mutableStateMapOf<String, Rect>() }
    var listBounds by remember { mutableStateOf<Rect?>(null) }
    val listScrollState = rememberLazyListState()

    // Auto-Scroll am oberen/unteren Rand der Ordnerliste während des Drags – organisch:
    // Geschwindigkeit kubisch zur Eindringtiefe in die Randzone
    LaunchedEffect(drag) {
        while (drag != null) {
            val d = drag!!
            val bounds = listBounds
            if (bounds != null) {
                val edge = AUTOSCROLL_EDGE_DP * context.resources.displayMetrics.density
                val maxSpeed = 22f
                val intensity = when {
                    d.position.y < bounds.top + edge -> ((bounds.top + edge - d.position.y) / edge).coerceIn(0f, 1f)
                    d.position.y > bounds.bottom - edge -> ((d.position.y - (bounds.bottom - edge)) / edge).coerceIn(0f, 1f)
                    else -> 0f
                }
                if (intensity > 0f) {
                    val speed = intensity * intensity * intensity * maxSpeed
                    if (d.position.y < bounds.top + edge) listScrollState.scrollBy(-speed) else listScrollState.scrollBy(speed)
                }
            }
            delay(16)
        }
    }

    // Berechtigungs-Status aktualisieren bei Rückkehr in den Vordergrund
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissionStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showSettings by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showRunConfirm by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    // Endungen, die bereits zugewiesen sind (Check-Icon auf den Chips)
    val assignedExtensions = state.assignments.flatMap { it.extensions }.toSet()
    // Anzahl der Dateien, die beim Run verschoben würden (für die Bestätigung)
    val moveCount = state.chips.filter { it.extension in assignedExtensions }.sumOf { it.fileCount }
    // Ordner -> zugewiesene Suffixe (für die Chip-Zeile unter dem Ordnernamen)
    val assignedByFolder = state.assignments.associate { it.targetFolderPath to it.extensions }
    val allTargets = state.rootFolders + state.extraTargetFolders

    // Chip-Callbacks (Auswahl + Drag & Drop) – in beiden Layouts identisch
    val onChipToggle: (String) -> Unit = { viewModel.toggleChip(it) }
    val onChipDragStart: (String, Offset) -> Unit = { ext, pos -> drag = ChipDrag(ext, pos) }
    val onChipDragMove: (Offset) -> Unit = { amount -> drag?.let { d -> drag = d.copy(position = d.position + amount) } }
    val onChipDragEnd: () -> Unit = {
        val d = drag
        if (d != null) {
            val target = folderBounds.entries.firstOrNull { it.value.contains(d.position) }?.key
            if (target != null) viewModel.assignChipsToFolder(setOf(d.extension), target)
        }
        drag = null
    }

    if (showSettings) {
        SettingsDialog(
            state = state,
            onDismiss = { showSettings = false },
            onChangeRoot = { viewModel.openRootBrowser() },
            onThemeModeChange = { viewModel.setThemeMode(it) },
            onJamesConfigChange = { viewModel.setJamesConfigEnabled(it) },
            onGrantPermission = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )
    }
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text(stringResource(R.string.new_folder_title)) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text(stringResource(R.string.folder_name_label)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.createFolderInRoot(newFolderName)
                    newFolderName = ""
                    showNewFolderDialog = false
                }) { Text(stringResource(R.string.create)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    if (showRunConfirm) {
        AlertDialog(
            onDismissRequest = { showRunConfirm = false },
            title = { Text(stringResource(R.string.run_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pluralStringResource(R.plurals.run_confirm_files, moveCount, moveCount))
                    Text(
                        stringResource(R.string.run_confirm_risk),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showRunConfirm = false
                    viewModel.run()
                }) { Text(stringResource(R.string.run_confirm_move)) }
            },
            dismissButton = {
                TextButton(onClick = { showRunConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    if (state.browsePath != null) {
        val isRootMode = state.browseMode == JamesViewModel.BrowseMode.ROOT
        RootBrowserDialog(
            title = stringResource(if (isRootMode) R.string.root_browser_title else R.string.target_browser_title),
            confirmLabel = stringResource(if (isRootMode) R.string.use_as_root else R.string.use_as_target),
            currentPath = state.browsePath!!,
            folders = state.rootFolders,
            onEnter = { viewModel.browseTo(it) },
            onUp = { viewModel.browseUp() },
            onConfirm = { viewModel.confirmBrowsedFolder() },
            onDismiss = { viewModel.closeRootBrowser() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.app_name))
                    }
                },
                actions = {
                    // Scan als Symbol neben dem Zahnrad
                    IconButton(
                        onClick = { viewModel.scan() },
                        enabled = state.rootPath != null && !state.scanning && state.hasAllFilesAccess
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_scan))
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.running && state.progressTotal > 0) {
                    LinearProgressIndicator(
                        progress = { state.progressDone.toFloat() / state.progressTotal },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${state.progressDone} / ${state.progressTotal}", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { showRunConfirm = true },
                    enabled = state.rootPath != null && state.assignments.isNotEmpty() && !state.running && state.hasAllFilesAccess,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (state.running) stringResource(R.string.running) else stringResource(R.string.run_button))
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isTablet = maxWidth >= TABLET_MIN_WIDTH
                Column(modifier = Modifier.fillMaxSize()) {
                    // --- Oben: Berechtigung + Scan (volle Breite) ---
                    // Block nur rendern, wenn etwas zu zeigen ist – sonst klafft
                    // ein leerer Abstand zwischen App-Header und Chip-Zeile.
                    if (!state.hasAllFilesAccess || state.scanning) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!state.hasAllFilesAccess) {
                                Text(
                                    text = stringResource(R.string.permission_missing),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (state.scanning) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.scanning), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (isTablet) {
                        // --- Tablet: zweispaltig ---
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            // links: Chips (umbrechend, vertikal scrollbar)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChipsContent(
                                    state = state,
                                    assignedExtensions = assignedExtensions,
                                    horizontal = false,
                                    onToggle = onChipToggle,
                                    onDragStart = onChipDragStart,
                                    onDragMove = onChipDragMove,
                                    onDragEnd = onChipDragEnd
                                )
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            // rechts: Ordnerliste (scrollbar, Auto-Scroll beim Drag)
                            FoldersContent(
                                modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 16.dp),
                                state = state,
                                allTargets = allTargets,
                                assignedByFolder = assignedByFolder,
                                drag = drag,
                                folderBounds = folderBounds,
                                listScrollState = listScrollState,
                                onBounds = { path, rect -> folderBounds[path] = rect },
                                onListBounds = { listBounds = it },
                                onToggleFolder = { viewModel.toggleFolderExpanded(it) },
                                onOpenExternal = { path -> openInFileManager(context, path) },
                                onOpenTargetBrowser = { viewModel.openTargetBrowser() },
                                onNewFolder = { showNewFolderDialog = true },
                                onRemoveExtension = { path, ext -> viewModel.removeExtensionFromAssignment(path, ext) }
                            )
                        }
                    } else {
                        // --- Telefon: eine scrollbare Liste; nur die Chip-Zeile ist sticky ---
                        // Am Listenanfang (nach dem Laden) Chips vollständig umbrechend.
                        // Einklappen direkt beim ersten Runter scrollen: sobald der oberste
                        // Ordnerkopf seine natürliche Position unter dem ausgeklappten Header
                        // verlässt. Ausklappen erst, wenn die Liste ganz oben ist UND weiter
                        // nach unten gezogen wird (Pull am oberen Rand, siehe pointerInput).
                        var chipsCompact by remember { mutableStateOf(false) }
                        var chipsHeaderExpanded by remember { mutableStateOf(0f) }
                        var foldersHeadTop by remember { mutableStateOf<Float?>(null) }
                        LaunchedEffect(foldersHeadTop, listBounds, chipsHeaderExpanded) {
                            val head = foldersHeadTop
                            val top = listBounds?.top
                            if (!chipsCompact && chipsHeaderExpanded > 0f && head != null && top != null &&
                                head < top + chipsHeaderExpanded - 1f
                            ) {
                                chipsCompact = true
                            }
                        }
                        LazyColumn(
                            state = listScrollState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .onGloballyPositioned { listBounds = it.boundsInWindow() }
                                .pointerInput(chipsCompact) {
                                    // Ausklappen erst, wenn ganz oben und weiter nach unten gezogen wird.
                                    // Positionen direkt auslesen: detectDragGestures sähe den Pull nicht,
                                    // weil das Scrollable die Events konsumiert.
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            for (change in event.changes) {
                                                val delta = change.position - change.previousPosition
                                                if (chipsCompact &&
                                                    listScrollState.firstVisibleItemIndex == 0 &&
                                                    listScrollState.firstVisibleItemScrollOffset <= 0 &&
                                                    delta.y > 0f
                                                ) {
                                                    chipsCompact = false
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            if (state.chips.isNotEmpty()) {
                                stickyHeader(key = "chips") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            // Hintergrund, damit Listeneinträge nicht durchscheinen
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(vertical = 8.dp)
                                            // weiches Ein-/Ausklappen statt abruptem Wechsel
                                            .animateContentSize()
                                            // volle Header-Höhe merken, solange die Zeile ausgeklappt ist
                                            .onGloballyPositioned {
                                                if (!chipsCompact) chipsHeaderExpanded = it.size.height.toFloat()
                                            },
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ChipsContent(
                                            state = state,
                                            assignedExtensions = assignedExtensions,
                                            horizontal = chipsCompact,
                                            onToggle = onChipToggle,
                                            onDragStart = onChipDragStart,
                                            onDragMove = onChipDragMove,
                                            onDragEnd = onChipDragEnd
                                        )
                                    }
                                }
                            }
                            item(key = "folders-head") {
                                Column(
                                    modifier = Modifier.onGloballyPositioned {
                                        foldersHeadTop = it.boundsInWindow().top
                                    }
                                ) {
                                    FoldersHeadContent(
                                        allTargets = allTargets,
                                        onOpenTargetBrowser = { viewModel.openTargetBrowser() },
                                        onNewFolder = { showNewFolderDialog = true }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                            foldersItems(
                                state = state,
                                allTargets = allTargets,
                                assignedByFolder = assignedByFolder,
                                drag = drag,
                                folderBounds = folderBounds,
                                onBounds = { path, rect -> folderBounds[path] = rect },
                                onToggleFolder = { viewModel.toggleFolderExpanded(it) },
                                onOpenExternal = { path -> openInFileManager(context, path) },
                                onRemoveExtension = { path, ext -> viewModel.removeExtensionFromAssignment(path, ext) }
                            )
                            if (state.message != null) {
                                item(key = "message") {
                                    Text(state.message!!, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Drag-Ghost
            drag?.let { d ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorForExtension(d.extension),
                    shadowElevation = 8.dp,
                    modifier = Modifier.offset { IntOffset(d.position.x.roundToInt(), d.position.y.roundToInt()) - IntOffset(40, 20) }
                ) {
                    Text(
                        text = d.extension.ifEmpty { stringResource(R.string.no_extension_ghost) },
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

/** Endungs-Chips: horizontal = eine scrollbare Zeile (Phone), sonst umbrechend (Tablet). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsContent(
    state: JamesViewModel.UiState,
    assignedExtensions: Set<String>,
    horizontal: Boolean,
    onToggle: (String) -> Unit,
    onDragStart: (String, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    if (state.chips.isEmpty()) return
    if (!horizontal) {
        Text(stringResource(R.string.chips_hint), style = MaterialTheme.typography.titleMedium)
    }
    if (horizontal) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.chips.forEach { chip ->
                DraggableChip(chip, state, assignedExtensions, onToggle, onDragStart, onDragMove, onDragEnd)
            }
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.chips.forEach { chip ->
                DraggableChip(chip, state, assignedExtensions, onToggle, onDragStart, onDragMove, onDragEnd)
            }
        }
    }
}

/** Ordnerliste (Drop-Ziele) mit Trennlinien, Datei-Badges und Suffix-Chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoldersContent(
    modifier: Modifier = Modifier,
    state: JamesViewModel.UiState,
    allTargets: List<String>,
    assignedByFolder: Map<String, Set<String>>,
    drag: ChipDrag?,
    folderBounds: Map<String, Rect>,
    listScrollState: androidx.compose.foundation.lazy.LazyListState,
    onBounds: (String, Rect) -> Unit,
    onListBounds: (Rect) -> Unit,
    onToggleFolder: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    onOpenTargetBrowser: () -> Unit,
    onNewFolder: () -> Unit,
    onRemoveExtension: (String, String) -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FoldersHeadContent(allTargets, onOpenTargetBrowser, onNewFolder)
        // --- Ordnerliste: aufgeklappte Ordner mit sticky Header, sonst einfache Zeile ---
        LazyColumn(
            state = listScrollState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { onListBounds(it.boundsInWindow()) },
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            foldersItems(state, allTargets, assignedByFolder, drag, folderBounds, onBounds, onToggleFolder, onOpenExternal, onRemoveExtension)
        }
        if (state.message != null) {
            Text(state.message!!, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Kopfbereich der Ordnerliste: Titel + Aktions-Buttons (Tablet und Telefon gemeinsam). */
@Composable
private fun FoldersHeadContent(
    allTargets: List<String>,
    onOpenTargetBrowser: () -> Unit,
    onNewFolder: () -> Unit
) {
    Text(stringResource(R.string.targets_title), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onOpenTargetBrowser, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.other_folder))
        }
        OutlinedButton(onClick = onNewFolder, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.CreateNewFolder, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.new_folder))
        }
    }
    if (allTargets.isEmpty()) {
        Text(
            stringResource(R.string.no_folders),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/**
 * Listeneinträge der Ordnerliste: aufgeklappte Ordner mit sticky Header und Dateizeilen,
 * eingeklappte als einfache Zeile. Wird vom Tablet (eigene Spalte) und vom Telefon
 * (eine gemeinsame Liste unter den Chips) verwendet.
 */
private fun LazyListScope.foldersItems(
    state: JamesViewModel.UiState,
    allTargets: List<String>,
    assignedByFolder: Map<String, Set<String>>,
    drag: ChipDrag?,
    folderBounds: Map<String, Rect>,
    onBounds: (String, Rect) -> Unit,
    onToggleFolder: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    onRemoveExtension: (String, String) -> Unit
) {
    allTargets.forEachIndexed { index, folderPath ->
        val expanded = folderPath in state.expandedFolders
        if (expanded) {
            // sticky: bleibt oben haften, bis der nächste Ordner erreicht ist
            stickyHeader(key = "header-$folderPath") {
                FolderHeader(
                    folderPath = folderPath,
                    fileCount = state.folderFileCounts[folderPath],
                    assignedExtensions = assignedByFolder[folderPath].orEmpty(),
                    expanded = true,
                    highlighted = drag != null && folderBounds[folderPath]?.contains(drag.position) == true,
                    onBounds = { onBounds(folderPath, it) },
                    onToggle = { onToggleFolder(folderPath) },
                    onOpenExternal = { onOpenExternal(folderPath) },
                    onRemoveExtension = { ext -> onRemoveExtension(folderPath, ext) }
                )
            }
            items(
                items = state.folderFiles[folderPath].orEmpty(),
                key = { "file-$folderPath-${it.name}" }
            ) { file ->
                FileRow(file = file)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        } else {
            item(key = "header-$folderPath") {
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                FolderHeader(
                    folderPath = folderPath,
                    fileCount = state.folderFileCounts[folderPath],
                    assignedExtensions = assignedByFolder[folderPath].orEmpty(),
                    expanded = false,
                    highlighted = drag != null && folderBounds[folderPath]?.contains(drag.position) == true,
                    onBounds = { onBounds(folderPath, it) },
                    onToggle = { onToggleFolder(folderPath) },
                    onOpenExternal = { onOpenExternal(folderPath) },
                    onRemoveExtension = { ext -> onRemoveExtension(folderPath, ext) }
                )
            }
        }
    }
}

/** Bunter Chip; Check-Icon, wenn die Endung bereits zugewiesen ist. */
@Composable
private fun DraggableChip(
    chip: ExtensionChip,
    state: JamesViewModel.UiState,
    assignedExtensions: Set<String>,
    onToggle: (String) -> Unit,
    onDragStart: (String, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val base = colorForExtension(chip.extension)
    var chipGlobal by remember { mutableStateOf(Offset.Zero) }
    FilterChip(
        selected = chip.extension in state.selectedExtensions,
        onClick = { onToggle(chip.extension) },
        label = { Text(if (chip.extension.isEmpty()) stringResource(R.string.no_extension_chip) else chip.extension) },
        leadingIcon = if (chip.extension in assignedExtensions) ({
            Icon(Icons.Default.CheckCircle, contentDescription = stringResource(R.string.cd_assigned), modifier = Modifier.size(18.dp))
        }) else null,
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
                // Long-Press startet den Drag – normaler Swipe scrollt weiter
                detectDragGesturesAfterLongPress(
                    onDragStart = { pos -> onDragStart(chip.extension, chipGlobal + pos) },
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

/**
 * Ordner-Kopfzeile: Klick klappt den Ordner auf/zu (Pfeil), Name + Datei-Badge,
 * darunter Pfad und zugewiesene Suffix-Chips. Nimmt per Drag & Drop Chips entgegen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderHeader(
    folderPath: String,
    fileCount: Int?,
    assignedExtensions: Set<String>,
    expanded: Boolean,
    highlighted: Boolean,
    onBounds: (Rect) -> Unit,
    onToggle: () -> Unit,
    onOpenExternal: () -> Unit,
    onRemoveExtension: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            // eigener Hintergrund, damit beim Scrollen keine Dateizeilen durchscheinen
            .background(if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onToggle)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Folder, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = File(folderPath).name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (fileCount != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.file_count, fileCount, fileCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            // im Dateimanager öffnen (IconButton konsumiert den Klick – klappt nicht um)
            IconButton(onClick = onOpenExternal, modifier = Modifier.size(24.dp)) {
                Icon(
                    Icons.Default.OpenInNew,
                    contentDescription = stringResource(R.string.cd_open_external),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = folderPath,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (assignedExtensions.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                assignedExtensions.sorted().forEach { ext ->
                    SmallAssignedChip(extension = ext, onRemove = { onRemoveExtension(ext) })
                }
            }
        }
    }
}

/** Eine Datei innerhalb eines aufgeklappten Ordners: Icon, Name und Größe. */
@Composable
private fun FileRow(file: FolderFileInfo) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Icon(
            Icons.Default.InsertDriveFile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = file.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = formatSize(file.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Kompakter Suffix-Chip unter dem Ordnernamen; × entfernt die Endung aus dem Ordner. */
@Composable
private fun SmallAssignedChip(extension: String, onRemove: () -> Unit) {
    val color = colorForExtension(extension)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.25f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = extension.ifEmpty { stringResource(R.string.no_extension_chip) },
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.95f)
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(18.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_remove_extension),
                    tint = color.copy(alpha = 0.8f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/** Einstellungs-Dialog: Root-Ordner + Berechtigung. */
@Composable
private fun SettingsDialog(
    state: JamesViewModel.UiState,
    onDismiss: () -> Unit,
    onChangeRoot: () -> Unit,
    onGrantPermission: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onJamesConfigChange: (Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Darstellungsmodus: System / Hell / Dunkel als Toggle-Chips
                Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            ThemeMode.SYSTEM -> R.string.theme_system
                                            ThemeMode.LIGHT -> R.string.theme_light
                                            ThemeMode.DARK -> R.string.theme_dark
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
                // .james-Config-Datei im Root-Ordner (Default: an)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.settings_james_config),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.jamesConfigEnabled,
                        onCheckedChange = onJamesConfigChange
                    )
                }
                Text(stringResource(R.string.root_folder_label), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = state.rootPath ?: stringResource(R.string.root_default),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedButton(onClick = onChangeRoot, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.change_root))
                }
                if (!state.hasAllFilesAccess) {
                    Text(stringResource(R.string.permission_missing_short), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onGrantPermission, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.grant_permission))
                    }
                } else {
                    Text(stringResource(R.string.permission_active), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )
}

/** In-App-Ordnerbrowser. */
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
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onUp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.up_one_level))
                }
                folders.forEach { path ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onEnter(path) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(File(path).name)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
