package com.example.satisfaction.ui.shorts

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.satisfaction.data.MediaFilter
import com.example.satisfaction.data.MediaItem
import com.example.satisfaction.data.MediaType
import com.example.satisfaction.data.RailSide
import com.example.satisfaction.data.ShortsControlAction
import com.example.satisfaction.data.ShortsHudConfig
import com.example.satisfaction.data.formatDuration
import com.example.satisfaction.ui.SatisfactionUiState
import com.example.satisfaction.ui.theme.ChampagneGold
import com.example.satisfaction.ui.theme.CrimsonPulse
import com.example.satisfaction.ui.theme.ObsidianElevated
import com.example.satisfaction.ui.theme.ObsidianHairline
import com.example.satisfaction.ui.theme.ObsidianSurface
import com.example.satisfaction.ui.theme.ObsidianVoid
import com.example.satisfaction.ui.theme.PearlText
import com.example.satisfaction.ui.theme.SlateMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun ShortsScreen(
    uiState: SatisfactionUiState,
    onSelectFilter: (MediaFilter) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onReshuffle: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onImportZipClick: () -> Unit,
    onImportFolderClick: () -> Unit,
    onOpenHudCustomizer: () -> Unit,
    onOpenFolderAssign: (MediaItem) -> Unit,
    onOpenVaultTab: () -> Unit
) {
    val items = uiState.filteredItems
    val hudConfig = uiState.shortsHudConfig
    var fillScreenMode by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        if (items.isEmpty()) {
            EmptyShortsState(
                hasAnyMedia = uiState.allItems.isNotEmpty(),
                currentFilter = uiState.selectedFilter,
                onResetFilter = { onSelectFilter(MediaFilter.ALL) },
                onImportZipClick = onImportZipClick,
                onImportFolderClick = onImportFolderClick,
                onOpenVault = onOpenVaultTab
            )
        } else {
            key(uiState.shortsSessionKey, items.size) {
                val initialPage = uiState.activeShortIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                val pagerState = rememberPagerState(
                    initialPage = initialPage,
                    pageCount = { items.size }
                )
                val coroutineScope = rememberCoroutineScope()

                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }
                        .distinctUntilChanged()
                        .collect { page -> onPageChanged(page) }
                }

                VerticalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                    key = { index -> items[index].id }
                ) { page ->
                    val item = items[page]
                    val isActive = pagerState.currentPage == page
                    val isFav = item.id in uiState.favorites
                    val inAnyFolder = uiState.virtualFolders.any { item.id in it.itemIds }

                    ShortPageItem(
                        item = item,
                        hudConfig = hudConfig,
                        isActive = isActive,
                        isFavorite = isFav,
                        isInFolder = inAnyFolder,
                        isMuted = uiState.isMuted,
                        playbackSpeed = uiState.playbackSpeed,
                        isAutoAdvance = uiState.isAutoAdvance,
                        fillScreenMode = fillScreenMode,
                        indexLabel = "${page + 1} / ${items.size}",
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onOpenFolderAssign = { onOpenFolderAssign(item) },
                        onToggleMute = onToggleMute,
                        onCycleSpeed = onCycleSpeed,
                        onToggleAutoAdvance = onToggleAutoAdvance,
                        onToggleFillScreen = { fillScreenMode = !fillScreenMode },
                        onReshuffle = onReshuffle,
                        onAutoNext = {
                            if (page + 1 < items.size) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(page + 1)
                                }
                            }
                        }
                    )
                }
            }
        }

        // Top overlay (modular filters + always-available customize pill)
        ShortsTopOverlay(
            showFilters = hudConfig.showTopFilters,
            selectedFilter = uiState.selectedFilter,
            totalCount = items.size,
            onSelectFilter = onSelectFilter,
            onOpenHudCustomizer = onOpenHudCustomizer,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    if (hudConfig.showTopFilters) {
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.82f),
                                ObsidianVoid.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    } else {
                        Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 14.dp)
        )
    }
}

@Composable
private fun ShortsTopOverlay(
    showFilters: Boolean,
    selectedFilter: MediaFilter,
    totalCount: Int,
    onSelectFilter: (MediaFilter) -> Unit,
    onOpenHudCustomizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (showFilters) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(MediaFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) CrimsonPulse else ObsidianSurface.copy(alpha = 0.65f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) CrimsonPulse else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) PearlText else PearlText.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showFilters && totalCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianVoid.copy(alpha = 0.6f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.62f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .clickable(onClick = onOpenHudCustomizer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Personalizar UI",
                    tint = PearlText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ShortPageItem(
    item: MediaItem,
    hudConfig: ShortsHudConfig,
    isActive: Boolean,
    isFavorite: Boolean,
    isInFolder: Boolean,
    isMuted: Boolean,
    playbackSpeed: Float,
    isAutoAdvance: Boolean,
    fillScreenMode: Boolean,
    indexLabel: String,
    onToggleFavorite: () -> Unit,
    onOpenFolderAssign: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleAutoAdvance: () -> Unit,
    onToggleFillScreen: () -> Unit,
    onReshuffle: () -> Unit,
    onAutoNext: () -> Unit
) {
    var showHeartBurst by remember { mutableStateOf(false) }
    var isUserPaused by remember { mutableStateOf(false) }
    var isBoostingSpeed by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var isDraggingSeek by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650)
            showHeartBurst = false
        }
    }

    LaunchedEffect(isActive) {
        if (!isActive) {
            isUserPaused = false
            isBoostingSpeed = false
        }
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(item.id) {
        if (item.type == MediaType.VIDEO) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(Media3Item.fromUri(item.uri))
                prepare()
            }
        } else {
            null
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        if (exoPlayer == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                    Lifecycle.Event.ON_RESUME -> {
                        if (isActive && !isUserPaused) exoPlayer.play()
                    }
                    else -> Unit
                }
            }
            val playerListener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && isAutoAdvance && isActive) {
                        onAutoNext()
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            exoPlayer.addListener(playerListener)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                exoPlayer.removeListener(playerListener)
                exoPlayer.release()
            }
        }
    }

    LaunchedEffect(exoPlayer, isActive, isUserPaused, isMuted, playbackSpeed, isBoostingSpeed, isAutoAdvance) {
        if (exoPlayer != null) {
            exoPlayer.repeatMode = if (isAutoAdvance) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
            exoPlayer.volume = if (isMuted) 0f else 1f
            val effectiveSpeed = if (isBoostingSpeed) 2.0f else playbackSpeed
            exoPlayer.playbackParameters = PlaybackParameters(effectiveSpeed)
            exoPlayer.playWhenReady = isActive && !isUserPaused
            if (!isActive) {
                exoPlayer.seekTo(0)
            }
        }
    }

    LaunchedEffect(exoPlayer, isActive, isDraggingSeek) {
        if (exoPlayer != null && isActive) {
            while (true) {
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                durationMs = dur
                if (!isDraggingSeek) {
                    currentPosMs = pos
                    seekFraction = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                }
                delay(180)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = {
                        if (item.type == MediaType.VIDEO) {
                            isUserPaused = !isUserPaused
                        }
                    },
                    onDoubleTap = {
                        if (!isFavorite) {
                            onToggleFavorite()
                        }
                        showHeartBurst = true
                    },
                    onPress = {
                        if (item.type == MediaType.VIDEO) {
                            val pressJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                delay(350)
                                isBoostingSpeed = true
                            }
                            tryAwaitRelease()
                            pressJob.cancel()
                            isBoostingSpeed = false
                        }
                    }
                )
            }
    ) {
        if (item.type == MediaType.VIDEO && exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        resizeMode = if (fillScreenMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { playerView ->
                    playerView.player = exoPlayer
                    playerView.resizeMode = if (fillScreenMode) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.uri)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = if (fillScreenMode) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedVisibility(
            visible = item.type == MediaType.VIDEO && isUserPaused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(ObsidianVoid.copy(alpha = 0.62f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Reanudar",
                    tint = PearlText,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isBoostingSpeed,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(CrimsonPulse.copy(alpha = 0.92f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "2.0× RÁPIDO",
                    style = MaterialTheme.typography.labelMedium,
                    color = PearlText,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val heartScale by animateFloatAsState(
            targetValue = if (showHeartBurst) 1.25f else 0.4f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "heartBurst"
        )
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CrimsonPulse,
                modifier = Modifier
                    .size(96.dp)
                    .scale(heartScale)
            )
        }

        // Bottom cinema scrim + metadata + scrubber (modular visibility & padding)
        val hasRail = hudConfig.enabledActions.isNotEmpty()
        val startPad = if (hasRail && hudConfig.railSide == RailSide.LEFT) 78.dp else 16.dp
        val endPad = if (hasRail && hudConfig.railSide == RailSide.RIGHT) 78.dp else 16.dp

        if (hudConfig.showMetadata || (hudConfig.showScrubber && item.type == MediaType.VIDEO && durationMs > 0L)) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.65f),
                                ObsidianVoid.copy(alpha = 0.94f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(start = startPad, end = endPad, top = 36.dp, bottom = 84.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hudConfig.showMetadata) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CrimsonPulse.copy(alpha = 0.22f))
                                    .border(1.dp, CrimsonPulse.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = item.collection.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonPulse,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "${item.extension} · ${item.formattedSize} · $indexLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hudConfig.showScrubber && item.type == MediaType.VIDEO && durationMs > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formatDuration(currentPosMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = PearlText.copy(alpha = 0.85f)
                            )
                            Slider(
                                value = seekFraction,
                                onValueChange = { fraction ->
                                    isDraggingSeek = true
                                    seekFraction = fraction
                                    currentPosMs = (fraction * durationMs).toLong()
                                },
                                onValueChangeFinished = {
                                    exoPlayer?.seekTo((seekFraction * durationMs).toLong())
                                    isDraggingSeek = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = CrimsonPulse,
                                    activeTrackColor = CrimsonPulse,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }

        // Modular Floating Action Rail (supports custom order, add/remove, and Left/Right side)
        if (hasRail) {
            val railAlignment = if (hudConfig.railSide == RailSide.LEFT) {
                Alignment.BottomStart
            } else {
                Alignment.BottomEnd
            }
            Column(
                modifier = Modifier
                    .align(railAlignment)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 92.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                hudConfig.enabledActions.forEach { action ->
                    when (action) {
                        ShortsControlAction.FAVORITE -> ShortActionPill(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = if (isFavorite) "Guardado" else "Me gusta",
                            tint = if (isFavorite) CrimsonPulse else PearlText,
                            highlighted = isFavorite,
                            onClick = onToggleFavorite
                        )

                        ShortsControlAction.FOLDER -> ShortActionPill(
                            icon = Icons.Rounded.CreateNewFolder,
                            label = "Carpeta",
                            tint = if (isInFolder) ChampagneGold else PearlText,
                            highlighted = isInFolder,
                            onClick = onOpenFolderAssign
                        )

                        ShortsControlAction.MUTE -> if (item.type == MediaType.VIDEO) {
                            ShortActionPill(
                                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                label = if (isMuted) "Silencio" else "Audio",
                                tint = if (isMuted) SlateMuted else PearlText,
                                onClick = onToggleMute
                            )
                        }

                        ShortsControlAction.SPEED -> if (item.type == MediaType.VIDEO) {
                            ShortActionPill(
                                icon = Icons.Rounded.Speed,
                                label = "${playbackSpeed}x",
                                tint = if (playbackSpeed != 1.0f) ChampagneGold else PearlText,
                                onClick = onCycleSpeed
                            )
                        }

                        ShortsControlAction.AUTO_ADVANCE -> if (item.type == MediaType.VIDEO) {
                            ShortActionPill(
                                icon = if (isAutoAdvance) Icons.Rounded.SkipNext else Icons.Rounded.RepeatOne,
                                label = if (isAutoAdvance) "Auto" else "Bucle",
                                tint = if (isAutoAdvance) ChampagneGold else PearlText,
                                onClick = onToggleAutoAdvance
                            )
                        }

                        ShortsControlAction.ASPECT_RATIO -> ShortActionPill(
                            icon = Icons.Rounded.AspectRatio,
                            label = if (fillScreenMode) "Llenar" else "Ajustar",
                            tint = if (fillScreenMode) ChampagneGold else PearlText,
                            onClick = onToggleFillScreen
                        )

                        ShortsControlAction.SHUFFLE -> ShortActionPill(
                            icon = Icons.Rounded.Shuffle,
                            label = "Mezclar",
                            tint = PearlText,
                            onClick = onReshuffle
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(
                    if (highlighted) CrimsonPulse.copy(alpha = 0.22f)
                    else ObsidianVoid.copy(alpha = 0.58f)
                )
                .border(
                    width = 1.dp,
                    color = if (highlighted) CrimsonPulse.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = PearlText.copy(alpha = 0.85f),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun EmptyShortsState(
    hasAnyMedia: Boolean,
    currentFilter: MediaFilter,
    onResetFilter: () -> Unit,
    onImportZipClick: () -> Unit,
    onImportFolderClick: () -> Unit,
    onOpenVault: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(ObsidianElevated)
                .border(1.dp, ObsidianHairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = CrimsonPulse,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (hasAnyMedia) {
                "Sin elementos en ${currentFilter.label}"
            } else {
                "Tu bóveda está lista"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = PearlText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasAnyMedia) {
                "Cambia el filtro superior o guarda favoritos para verlos aquí."
            } else {
                "Importa tus archivos desde paquetes .zip o directamente desde una carpeta. Los duplicados se omiten automáticamente."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted
        )
        Spacer(modifier = Modifier.height(22.dp))
        if (hasAnyMedia) {
            Button(
                onClick = onResetFilter,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Ver todo",
                    color = PearlText,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
        } else {
            Button(
                onClick = onImportZipClick,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPulse),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth(0.78f)
            ) {
                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importar paquete .zip", color = PearlText, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onImportFolderClick,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth(0.78f)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = PearlText, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Importar carpeta", color = PearlText, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "O configura desde Bóveda",
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted,
                modifier = Modifier
                    .clickable(onClick = onOpenVault)
                    .padding(8.dp)
            )
        }
    }
}
