package com.example.satisfaction.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewComfy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.video.videoFrameMillis
import com.example.satisfaction.data.MediaFilter
import com.example.satisfaction.data.MediaItem
import com.example.satisfaction.data.MediaType
import com.example.satisfaction.data.SortOrder
import com.example.satisfaction.data.VirtualFolder
import com.example.satisfaction.ui.SatisfactionUiState
import com.example.satisfaction.ui.theme.ChampagneGold
import com.example.satisfaction.ui.theme.CrimsonPulse
import com.example.satisfaction.ui.theme.ObsidianCard
import com.example.satisfaction.ui.theme.ObsidianElevated
import com.example.satisfaction.ui.theme.ObsidianHairline
import com.example.satisfaction.ui.theme.ObsidianSurface
import com.example.satisfaction.ui.theme.ObsidianVoid
import com.example.satisfaction.ui.theme.PearlText
import com.example.satisfaction.ui.theme.SlateDim
import com.example.satisfaction.ui.theme.SlateMuted

@Composable
fun LibraryScreen(
    uiState: SatisfactionUiState,
    onSelectFilter: (MediaFilter) -> Unit,
    onSelectCollection: (String?) -> Unit,
    onSelectVirtualFolder: (String?) -> Unit,
    onCreateVirtualFolderClick: () -> Unit,
    onEditVirtualFolderClick: (VirtualFolder) -> Unit,
    onAssignItemToFolder: (MediaItem) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onToggleGridColumns: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenItem: (MediaItem) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val mediaById = remember(uiState.allItems) { uiState.allItems.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
    ) {
        // Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(CrimsonPulse)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SATISFACTION",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.6.sp
                        ),
                        color = PearlText
                    )
                    Text(
                        text = "${uiState.filteredItems.size} elementos · ${uiState.stats.formattedTotalSize}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleGridColumns) {
                    Icon(
                        imageVector = if (uiState.gridColumns == 2) Icons.Rounded.ViewComfy else Icons.Rounded.GridView,
                        contentDescription = "Cambiar cuadrícula",
                        tint = PearlText
                    )
                }

                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Ordenar",
                            tint = PearlText
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = ObsidianElevated
                    ) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = order.label,
                                        color = if (order == uiState.sortOrder) CrimsonPulse else PearlText,
                                        fontWeight = if (order == uiState.sortOrder) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSortOrder(order)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sleek Obsidian Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianSurface)
                .border(1.dp, ObsidianHairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.searchQuery.isEmpty()) {
                    Text(
                        text = "Buscar por nombre, carpeta o formato...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateDim
                    )
                }
                BasicTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PearlText),
                    cursorBrush = SolidColor(CrimsonPulse),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (uiState.searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Limpiar búsqueda",
                    tint = SlateMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onSearchChange("") }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Virtual Folders Carousel (name + custom cover photo)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "new_folder_btn") {
                NewVirtualFolderCard(onClick = onCreateVirtualFolderClick)
            }

            items(uiState.virtualFolders, key = { it.id }) { folder ->
                val selected = uiState.selectedVirtualFolderId == folder.id
                val coverItem = folder.coverMediaId?.let { mediaById[it] }
                    ?: folder.itemIds.firstOrNull()?.let { mediaById[it] }

                VirtualFolderCard(
                    folder = folder,
                    coverItem = coverItem,
                    selected = selected,
                    onClick = { onSelectVirtualFolder(if (selected) null else folder.id) },
                    onEditClick = { onEditVirtualFolderClick(folder) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MediaFilter.entries) { filter ->
                val selected = filter == uiState.selectedFilter
                FilterPill(
                    label = filter.label,
                    selected = selected,
                    onClick = { onSelectFilter(filter) }
                )
            }

            if (uiState.collections.size > 1) {
                items(uiState.collections) { col ->
                    val selected = uiState.selectedCollection == col
                    FilterPill(
                        label = col,
                        selected = selected,
                        accentGold = true,
                        onClick = {
                            onSelectCollection(if (selected) null else col)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Media Grid
        if (uiState.filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uiState.allItems.isEmpty()) {
                        "No hay archivos en la bóveda todavía."
                    } else {
                        "No se encontraron resultados con este filtro."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(uiState.gridColumns),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 2.dp,
                    bottom = 110.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                items(
                    items = uiState.filteredItems,
                    key = { it.id }
                ) { item ->
                    LibraryMediaCard(
                        item = item,
                        isFavorite = item.id in uiState.favorites,
                        compact = uiState.gridColumns == 3,
                        onClick = { onOpenItem(item) },
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onAssignFolder = { onAssignItemToFolder(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NewVirtualFolderCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurface)
            .border(1.dp, CrimsonPulse.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(CrimsonPulse.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Nueva carpeta",
                tint = CrimsonPulse,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Carpeta",
            style = MaterialTheme.typography.labelSmall,
            color = PearlText,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun VirtualFolderCard(
    folder: VirtualFolder,
    coverItem: MediaItem?,
    selected: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .width(122.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ChampagneGold else ObsidianHairline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (coverItem != null) {
            val request = remember(coverItem.uri, coverItem.type) {
                ImageRequest.Builder(context)
                    .data(coverItem.uri)
                    .apply {
                        if (coverItem.type == MediaType.VIDEO) videoFrameMillis(1000L)
                    }
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = folder.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = SlateDim,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.25f),
                            ObsidianVoid.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        // Edit icon
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(ObsidianVoid.copy(alpha = 0.65f))
                .clickable(onClick = onEditClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Editar carpeta",
                tint = PearlText,
                modifier = Modifier.size(13.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) ChampagneGold else PearlText,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${folder.itemIds.size} elementos",
                fontSize = 9.sp,
                color = SlateMuted
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accentGold: Boolean = false,
    onClick: () -> Unit
) {
    val activeColor = if (accentGold) ChampagneGold else CrimsonPulse
    val activeText = if (accentGold) ObsidianVoid else PearlText
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) activeColor else ObsidianSurface)
            .border(
                width = 1.dp,
                color = if (selected) activeColor else ObsidianHairline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) activeText else SlateMuted
        )
    }
}

@Composable
private fun LibraryMediaCard(
    item: MediaItem,
    isFavorite: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAssignFolder: () -> Unit
) {
    val context = LocalContext.current
    val imageRequest = remember(item.uri, item.type) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .apply {
                if (item.type == MediaType.VIDEO) {
                    videoFrameMillis(1000L)
                }
            }
            .crossfade(true)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (compact) 0.72f else 0.75f)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianHairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.25f),
                            Color.Transparent,
                            ObsidianVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(ObsidianVoid.copy(alpha = 0.65f))
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = if (item.type == MediaType.VIDEO) Icons.Rounded.PlayArrow else Icons.Rounded.Photo,
                contentDescription = null,
                tint = if (item.type == MediaType.VIDEO) CrimsonPulse else ChampagneGold,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = item.extension,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = PearlText
            )
        }

        // Top-right quick actions: Add to Folder + Favorite
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.58f))
                    .clickable(onClick = onAssignFolder),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = "Agregar a carpeta",
                    tint = ChampagneGold,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.58f))
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (isFavorite) CrimsonPulse else PearlText.copy(alpha = 0.8f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                color = PearlText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.collection} · ${item.formattedSize}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
