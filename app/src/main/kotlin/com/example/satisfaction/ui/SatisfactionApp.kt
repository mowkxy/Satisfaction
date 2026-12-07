package com.example.satisfaction.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.video.videoFrameMillis
import com.example.satisfaction.data.AppTab
import com.example.satisfaction.data.ImportProgress
import com.example.satisfaction.data.MediaItem
import com.example.satisfaction.data.MediaType
import com.example.satisfaction.data.RailSide
import com.example.satisfaction.data.ShortsControlAction
import com.example.satisfaction.data.ShortsHudConfig
import com.example.satisfaction.data.VirtualFolder
import com.example.satisfaction.data.formatBytes
import com.example.satisfaction.ui.library.LibraryScreen
import com.example.satisfaction.ui.shorts.ShortsScreen
import com.example.satisfaction.ui.theme.ChampagneGold
import com.example.satisfaction.ui.theme.CrimsonPulse
import com.example.satisfaction.ui.theme.EmeraldShield
import com.example.satisfaction.ui.theme.ObsidianElevated
import com.example.satisfaction.ui.theme.ObsidianHairline
import com.example.satisfaction.ui.theme.ObsidianSurface
import com.example.satisfaction.ui.theme.ObsidianVoid
import com.example.satisfaction.ui.theme.PearlText
import com.example.satisfaction.ui.theme.SlateMuted
import com.example.satisfaction.ui.vault.VaultScreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SatisfactionApp(
    onPrivacyShieldChanged: (Boolean) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit = {},
    viewModel: SatisfactionViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showHudSheet by remember { mutableStateOf(false) }
    var folderAssignTarget by remember { mutableStateOf<MediaItem?>(null) }
    var editingFolder by remember { mutableStateOf<VirtualFolder?>(null) }
    var showCreateFolderSheet by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isPrivacyShieldEnabled) {
        onPrivacyShieldChanged(uiState.isPrivacyShieldEnabled)
    }

    LaunchedEffect(uiState.isImporting) {
        onKeepScreenOnChanged(uiState.isImporting)
    }

    LaunchedEffect(uiState.importStatusMessage) {
        if (uiState.importStatusMessage != null) {
            delay(4500)
            viewModel.dismissImportStatus()
        }
    }

    val linkFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            viewModel.linkExternalFolder(uri)
        }
    }

    val importFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.importFolderToVault(uri)
        }
    }

    val zipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importZipPackage(uri)
        }
    }

    val launchZipPicker: () -> Unit = {
        zipPickerLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
    }
    val launchFolderImporter: () -> Unit = {
        importFolderLauncher.launch(null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        when (uiState.selectedTab) {
            AppTab.SHORTS -> ShortsScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectFilter,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleMute = viewModel::toggleMute,
                onCycleSpeed = viewModel::cyclePlaybackSpeed,
                onToggleAutoAdvance = viewModel::toggleAutoAdvance,
                onReshuffle = viewModel::reshuffleFeed,
                onPageChanged = viewModel::updateActiveShortIndex,
                onImportZipClick = launchZipPicker,
                onImportFolderClick = launchFolderImporter,
                onOpenHudCustomizer = { showHudSheet = true },
                onOpenFolderAssign = { item -> folderAssignTarget = item },
                onOpenVaultTab = { viewModel.selectTab(AppTab.VAULT) }
            )

            AppTab.LIBRARY -> LibraryScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectFilter,
                onSelectCollection = viewModel::selectCollection,
                onSelectVirtualFolder = viewModel::selectVirtualFolder,
                onCreateVirtualFolderClick = { showCreateFolderSheet = true },
                onEditVirtualFolderClick = { folder -> editingFolder = folder },
                onAssignItemToFolder = { item -> folderAssignTarget = item },
                onSearchChange = viewModel::updateSearchQuery,
                onSelectSortOrder = viewModel::selectSortOrder,
                onToggleGridColumns = viewModel::toggleGridColumns,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenItem = viewModel::openInShorts
            )

            AppTab.VAULT -> VaultScreen(
                uiState = uiState,
                onRefreshVault = viewModel::refreshVault,
                onImportZipPackage = launchZipPicker,
                onImportFolderToVault = launchFolderImporter,
                onPickExternalFolder = { linkFolderLauncher.launch(null) },
                onUnlinkExternalFolder = { viewModel.linkExternalFolder(null) },
                onTogglePrivacyShield = viewModel::togglePrivacyShield,
                onToggleAutoAdvance = viewModel::toggleAutoAdvance,
                onOpenHudCustomizer = { showHudSheet = true },
                onCheckForUpdate = viewModel::checkForAppUpdate,
                onDownloadUpdate = viewModel::downloadAndInstallUpdate
            )
        }

        FloatingSatisfactionNavBar(
            selectedTab = uiState.selectedTab,
            onSelectTab = viewModel::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        )

        uiState.importStatusMessage?.let { message ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated.copy(alpha = 0.96f))
                    .border(1.dp, EmeraldShield.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable { viewModel.dismissImportStatus() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldShield, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = PearlText)
            }
        }

        if (uiState.isImporting) {
            ImportOverlay(progress = uiState.importProgress ?: ImportProgress())
        }
    }

    // 1. Modular Shorts HUD Customizer Sheet
    if (showHudSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHudSheet = false },
            containerColor = ObsidianSurface
        ) {
            ShortsHudCustomizerSheet(
                config = uiState.shortsHudConfig,
                onToggleAction = viewModel::toggleHudAction,
                onMoveAction = viewModel::moveHudAction,
                onSetRailSide = viewModel::setHudRailSide,
                onToggleTopFilters = viewModel::toggleHudTopFilters,
                onToggleMetadata = viewModel::toggleHudMetadata,
                onToggleScrubber = viewModel::toggleHudScrubber,
                onReset = viewModel::resetHudConfig
            )
        }
    }

    // 2. Assign Media Item to Virtual Folders Sheet
    folderAssignTarget?.let { targetItem ->
        ModalBottomSheet(
            onDismissRequest = { folderAssignTarget = null },
            containerColor = ObsidianSurface
        ) {
            AssignToFolderSheet(
                item = targetItem,
                folders = uiState.virtualFolders,
                onToggleInFolder = { folderId ->
                    viewModel.toggleItemInVirtualFolder(folderId, targetItem.id)
                },
                onCreateNewWithItem = { name ->
                    viewModel.createVirtualFolder(name, coverMediaId = targetItem.id, initialItemId = targetItem.id)
                },
                onDone = { folderAssignTarget = null }
            )
        }
    }

    // 3. Create or Edit Virtual Folder Sheet (Name + Cover Image Picker)
    if (showCreateFolderSheet || editingFolder != null) {
        val currentEdit = editingFolder
        ModalBottomSheet(
            onDismissRequest = {
                showCreateFolderSheet = false
                editingFolder = null
            },
            containerColor = ObsidianSurface
        ) {
            VirtualFolderEditorSheet(
                existing = currentEdit,
                availableMedia = uiState.allItems,
                onSave = { name, coverId ->
                    if (currentEdit == null) {
                        viewModel.createVirtualFolder(name, coverId)
                    } else {
                        viewModel.updateVirtualFolder(currentEdit.id, name, coverId)
                    }
                    showCreateFolderSheet = false
                    editingFolder = null
                },
                onDelete = currentEdit?.let { folder ->
                    {
                        viewModel.deleteVirtualFolder(folder.id)
                        editingFolder = null
                    }
                }
            )
        }
    }
}

@Composable
private fun ShortsHudCustomizerSheet(
    config: ShortsHudConfig,
    onToggleAction: (ShortsControlAction) -> Unit,
    onMoveAction: (ShortsControlAction, Int) -> Unit,
    onSetRailSide: (RailSide) -> Unit,
    onToggleTopFilters: () -> Unit,
    onToggleMetadata: () -> Unit,
    onToggleScrubber: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("UI Modular de Shorts", style = MaterialTheme.typography.headlineSmall, color = PearlText)
            TextButton(onClick = onReset) {
                Text("Restablecer", color = CrimsonPulse)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Rail Side Selector
        Text("POSICIÓN DE BOTONES", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RailSide.entries.forEach { side ->
                val selected = config.railSide == side
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CrimsonPulse else ObsidianElevated)
                        .clickable { onSetRailSide(side) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(side.label, color = PearlText, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Element Visibility Toggles
        HudSwitchRow("Barra superior de filtros", config.showTopFilters, onToggleTopFilters)
        HudSwitchRow("Título y etiqueta inferior", config.showMetadata, onToggleMetadata)
        HudSwitchRow("Barra de progreso de video", config.showScrubber, onToggleScrubber)

        Spacer(modifier = Modifier.height(14.dp))
        Text("BOTONES ACTIVOS (AGREGAR, QUITAR Y ORDENAR)", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        Spacer(modifier = Modifier.height(8.dp))

        // Active actions in order (with up/down reorder)
        config.enabledActions.forEachIndexed { idx, action ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = true,
                    onCheckedChange = { onToggleAction(action) },
                    colors = CheckboxDefaults.colors(checkedColor = CrimsonPulse)
                )
                Text(action.label, color = PearlText, modifier = Modifier.weight(1f))
                IconButton(onClick = { onMoveAction(action, -1) }, enabled = idx > 0) {
                    Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Subir",
                        tint = if (idx > 0) PearlText else SlateMuted.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { onMoveAction(action, 1) }, enabled = idx < config.enabledActions.lastIndex) {
                    Icon(
                        Icons.Rounded.ArrowDownward,
                        contentDescription = "Bajar",
                        tint = if (idx < config.enabledActions.lastIndex) PearlText else SlateMuted.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Disabled actions that can be added back
        val disabled = ShortsControlAction.entries.filter { it !in config.enabledActions }
        if (disabled.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("DISPONIBLES PARA AGREGAR", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Spacer(modifier = Modifier.height(6.dp))
            disabled.forEach { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianVoid)
                        .border(1.dp, ObsidianHairline, RoundedCornerShape(12.dp))
                        .clickable { onToggleAction(action) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(action.label, color = SlateMuted)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun HudSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = PearlText)
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = PearlText,
                checkedTrackColor = CrimsonPulse,
                uncheckedThumbColor = SlateMuted,
                uncheckedTrackColor = ObsidianElevated
            )
        )
    }
}

@Composable
private fun AssignToFolderSheet(
    item: MediaItem,
    folders: List<VirtualFolder>,
    onToggleInFolder: (String) -> Unit,
    onCreateNewWithItem: (String) -> Unit,
    onDone: () -> Unit
) {
    var quickName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .navigationBarsPadding()
    ) {
        Text("Guardar en carpeta", style = MaterialTheme.typography.headlineSmall, color = PearlText)
        Text(
            text = "Las carpetas son virtuales: el archivo permanece en un solo lugar sin duplicarse.",
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickName,
                onValueChange = { quickName = it },
                placeholder = { Text("Nueva carpeta...", color = SlateMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonPulse,
                    unfocusedBorderColor = ObsidianHairline,
                    focusedTextColor = PearlText,
                    unfocusedTextColor = PearlText
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (quickName.isNotBlank()) {
                        onCreateNewWithItem(quickName)
                        quickName = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Crear")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (folders.isEmpty()) {
            Text("Todavía no tienes carpetas creadas.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
        } else {
            folders.forEach { folder ->
                val checked = item.id in folder.itemIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianElevated)
                        .clickable { onToggleInFolder(folder.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = if (checked) ChampagneGold else SlateMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(folder.name, color = PearlText, fontWeight = FontWeight.SemiBold)
                        Text("${folder.itemIds.size} elementos", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleInFolder(folder.id) },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonPulse)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Listo", color = PearlText)
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun VirtualFolderEditorSheet(
    existing: VirtualFolder?,
    availableMedia: List<MediaItem>,
    onSave: (String, String?) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var selectedCoverId by remember(existing?.id) { mutableStateOf(existing?.coverMediaId) }
    val coverCandidates = remember(availableMedia) { availableMedia.take(40) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (existing == null) "Nueva carpeta virtual" else "Editar carpeta",
                style = MaterialTheme.typography.headlineSmall,
                color = PearlText
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar carpeta", tint = CrimsonPulse)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre de la carpeta", color = SlateMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CrimsonPulse,
                unfocusedBorderColor = ObsidianHairline,
                focusedTextColor = PearlText,
                unfocusedTextColor = PearlText
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (coverCandidates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("FOTO DE PORTADA", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(coverCandidates, key = { it.id }) { media ->
                    val isSelected = selectedCoverId == media.id
                    val req = remember(media.uri, media.type) {
                        ImageRequest.Builder(context)
                            .data(media.uri)
                            .apply {
                                if (media.type == MediaType.VIDEO) videoFrameMillis(1000L)
                            }
                            .crossfade(true)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) ChampagneGold else ObsidianHairline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedCoverId = media.id }
                    ) {
                        AsyncImage(
                            model = req,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(ChampagneGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = { if (name.isNotBlank()) onSave(name, selectedCoverId) },
            enabled = name.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar carpeta", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ImportOverlay(progress: ImportProgress) {
    val pct = (progress.fraction * 100).toInt()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.88f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ObsidianSurface)
                .border(1.dp, CrimsonPulse.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = CrimsonPulse, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Importando ${progress.sourceLabel}", style = MaterialTheme.typography.headlineSmall, color = PearlText)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${progress.filesImported} nuevos · ${progress.filesSkipped} duplicados omitidos",
                style = MaterialTheme.typography.bodyMedium,
                color = ChampagneGold,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatBytes(progress.bytesProcessed),
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(18.dp))
            if (progress.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    color = CrimsonPulse,
                    trackColor = ObsidianHairline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("$pct%", style = MaterialTheme.typography.labelMedium, color = PearlText)
            } else {
                LinearProgressIndicator(
                    color = CrimsonPulse,
                    trackColor = ObsidianHairline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Mantén la app abierta hasta finalizar.",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun FloatingSatisfactionNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ObsidianSurface.copy(alpha = 0.88f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavPillItem(Icons.Rounded.PlayCircle, AppTab.SHORTS.label, selectedTab == AppTab.SHORTS) {
            onSelectTab(AppTab.SHORTS)
        }
        NavPillItem(Icons.Rounded.GridView, AppTab.LIBRARY.label, selectedTab == AppTab.LIBRARY) {
            onSelectTab(AppTab.LIBRARY)
        }
        NavPillItem(Icons.Rounded.Lock, AppTab.VAULT.label, selectedTab == AppTab.VAULT) {
            onSelectTab(AppTab.VAULT)
        }
    }
}

@Composable
private fun NavPillItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) CrimsonPulse else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) PearlText else SlateMuted,
            modifier = Modifier.size(19.dp)
        )
        if (selected) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = PearlText, fontWeight = FontWeight.Bold)
        }
    }
}
