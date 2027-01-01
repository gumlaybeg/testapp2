package io.github.gumlaybeg.op.ui.screens

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.valentinilk.shimmer.shimmer
import io.github.gumlaybeg.op.LocalDatabase
import io.github.gumlaybeg.op.LocalDownloadUtil
import io.github.gumlaybeg.op.LocalPlayerAwareWindowInsets
import io.github.gumlaybeg.op.LocalPlayerConnection
import io.github.gumlaybeg.op.R
import io.github.gumlaybeg.op.constants.AppBarHeight
import io.github.gumlaybeg.op.db.entities.Album
import io.github.gumlaybeg.op.db.entities.AlbumWithSongs
import io.github.gumlaybeg.op.extensions.togglePlayPause
import io.github.gumlaybeg.op.playback.ExoDownloadService
import io.github.gumlaybeg.op.playback.queues.LocalAlbumRadio
import io.github.gumlaybeg.op.ui.utils.upgradeThumbnailUrl
import io.github.gumlaybeg.op.ui.component.LocalMenuState
import io.github.gumlaybeg.op.ui.component.SongListItem
import io.github.gumlaybeg.op.ui.component.YouTubeGridItem
import io.github.gumlaybeg.op.ui.component.shimmer.ListItemPlaceHolder
import io.github.gumlaybeg.op.ui.component.shimmer.ShimmerHost
import io.github.gumlaybeg.op.ui.component.shimmer.TextPlaceholder
import io.github.gumlaybeg.op.ui.menu.AlbumMenu
import io.github.gumlaybeg.op.ui.menu.SelectionSongMenu
import io.github.gumlaybeg.op.ui.menu.SongMenu
import io.github.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import io.github.gumlaybeg.op.ui.utils.ItemWrapper
import io.github.gumlaybeg.op.utils.makeTimeString
import io.github.gumlaybeg.op.viewmodels.AlbumViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun AlbumScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val playlistId by viewModel.playlistId.collectAsState()
    val albumWithSongs by viewModel.albumWithSongs.collectAsState()
    val otherVersions by viewModel.otherVersions.collectAsState()

    val wrappedSongs = remember(albumWithSongs?.songs) {
        albumWithSongs?.songs?.map { item -> ItemWrapper(item) }
    }
    var selection by remember { mutableStateOf(false) }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }

    val lazyListState = rememberLazyListState()
    val transparentAppBar by remember {
        derivedStateOf {
            !selection && lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset < 180
        }
    }
    val topBarContainerColor by animateColorAsState(
        targetValue = if (transparentAppBar) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "album_topbar_bg",
    )

    LaunchedEffect(albumWithSongs) {
        val songs = albumWithSongs?.songs?.map { it.id }
        if (songs.isNullOrEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (songs.all {
                        downloads[it]?.state == Download.STATE_QUEUED ||
                            downloads[it]?.state == Download.STATE_DOWNLOADING ||
                            downloads[it]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .add(
                    WindowInsets(
                        top = -WindowInsets.systemBars.asPaddingValues()
                            .calculateTopPadding() - AppBarHeight
                    )
                )
                .asPaddingValues(),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            val currentAlbum = albumWithSongs
            if (currentAlbum != null && currentAlbum.songs.isNotEmpty()) {
                item(key = "expressive_header") {
                    AlbumExpressiveHeader(
                        albumWithSongs = currentAlbum,
                        downloadState = downloadState,
                        onSaveCover = {
                            val coverUrl = currentAlbum.album.thumbnailUrl ?: return@AlbumExpressiveHeader
                            scope.launch(Dispatchers.IO) {
                                saveAlbumImageToGallery(
                                    context = context,
                                    imageUrl = coverUrl,
                                    albumTitle = currentAlbum.album.title,
                                )
                            }
                        },
                        onArtistClick = { artistId ->
                            navController.navigate("artist/$artistId")
                        },
                        onPlay = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            playerConnection.service.getAutomix(playlistId)
                            playerConnection.playQueue(LocalAlbumRadio(currentAlbum))
                        },
                        onShuffle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            playerConnection.service.getAutomix(playlistId)
                            playerConnection.playQueue(
                                LocalAlbumRadio(currentAlbum.copy(songs = currentAlbum.songs.shuffled()))
                            )
                        },
                        onToggleLike = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            database.query {
                                update(currentAlbum.album.toggleLike())
                            }
                        },
                        onDownloadToggle = {
                            when (downloadState) {
                                Download.STATE_COMPLETED, Download.STATE_DOWNLOADING -> {
                                    currentAlbum.songs.forEach { song ->
                                        DownloadService.sendRemoveDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            song.id,
                                            false,
                                        )
                                    }
                                }
                                else -> {
                                    currentAlbum.songs.forEach { song ->
                                        val downloadRequest = DownloadRequest
                                            .Builder(song.id, song.id.toUri())
                                            .setCustomCacheKey(song.id)
                                            .setData(song.song.title.toByteArray())
                                            .build()
                                        DownloadService.sendAddDownload(
                                            context,
                                            ExoDownloadService::class.java,
                                            downloadRequest,
                                            false,
                                        )
                                    }
                                }
                            }
                        },
                        onMoreClick = {
                            menuState.show {
                                AlbumMenu(
                                    originalAlbum = Album(
                                        currentAlbum.album,
                                        currentAlbum.artists,
                                    ),
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    )
                }

                // Segmented tonal tracklist
                if (wrappedSongs != null) {
                    item(key = "tracklist_spacer") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    itemsIndexed(
                        items = wrappedSongs,
                        key = { _, song -> song.item.id },
                    ) { index, songWrapper ->
                        val shape = albumSegmentedItemShape(index, wrappedSongs.size)
                        val isActive = songWrapper.item.id == mediaMetadata?.id
                        Surface(
                            color = if (isActive) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            shape = shape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 1.5.dp)
                                .clip(shape)
                                .combinedClickable(
                                    onClick = {
                                        if (!selection) {
                                            if (isActive) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                playerConnection.service.getAutomix(playlistId)
                                                playerConnection.playQueue(
                                                    LocalAlbumRadio(
                                                        currentAlbum,
                                                        startIndex = index,
                                                    ),
                                                )
                                            }
                                        } else {
                                            songWrapper.isSelected = !songWrapper.isSelected
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (!selection) {
                                            selection = true
                                        }
                                        wrappedSongs.forEach { it.isSelected = false }
                                        songWrapper.isSelected = true
                                    },
                                )
                                .animateItem(),
                        ) {
                            SongListItem(
                                song = songWrapper.item,
                                albumIndex = index + 1,
                                isActive = isActive,
                                isPlaying = isPlaying,
                                showInLibraryIcon = true,
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            menuState.show {
                                                SongMenu(
                                                    originalSong = songWrapper.item,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.more_options),
                                        )
                                    }
                                },
                                isSelected = songWrapper.isSelected && selection,
                            )
                        }
                    }
                }

                // Other versions carousel
                if (otherVersions.isNotEmpty()) {
                    item(key = "other_versions_header") {
                        Text(
                            text = stringResource(R.string.other_versions),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = 28.dp,
                                bottom = 12.dp,
                            ),
                        )
                    }
                    item(key = "other_versions_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = otherVersions,
                                key = { it.id },
                            ) { item ->
                                YouTubeGridItem(
                                    item = item,
                                    isActive = mediaMetadata?.album?.id == item.id,
                                    isPlaying = isPlaying,
                                    coroutineScope = scope,
                                    modifier = Modifier
                                        .combinedClickable(
                                            onClick = { navController.navigate("album/${item.id}") },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    YouTubeAlbumMenu(
                                                        albumItem = item,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                        .animateItem(),
                                )
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                item(key = "expressive_shimmer") {
                    AlbumExpressiveShimmer()
                }
            }
        }

        // Collapsing TopAppBar
        TopAppBar(
            title = {
                if (selection) {
                    val count = wrappedSongs?.count { it.isSelected } ?: 0
                    Text(
                        text = pluralStringResource(R.plurals.n_song, count, count),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    AnimatedVisibility(
                        visible = !transparentAppBar,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Text(
                            text = albumWithSongs?.album?.title.orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                val navBgColor by animateColorAsState(
                    targetValue = if (transparentAppBar) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
                    } else {
                        Color.Transparent
                    },
                    label = "album_nav_bg",
                )
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(navBgColor)
                        .combinedClickable(
                            onClick = {
                                if (selection) {
                                    selection = false
                                } else {
                                    navController.navigateUp()
                                }
                            },
                        )
                        .testTag("album_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (selection) {
                            Icons.Rounded.Close
                        } else {
                            Icons.AutoMirrored.Rounded.ArrowBack
                        },
                        contentDescription = stringResource(R.string.crash_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
            actions = {
                if (selection) {
                    val count = wrappedSongs?.count { it.isSelected } ?: 0
                    IconButton(
                        onClick = {
                            if (count == wrappedSongs?.size) {
                                wrappedSongs.forEach { it.isSelected = false }
                            } else {
                                wrappedSongs?.forEach { it.isSelected = true }
                            }
                        },
                        modifier = Modifier.testTag("album_select_all_button"),
                    ) {
                        Icon(
                            imageVector = if (count == wrappedSongs?.size) {
                                Icons.Rounded.Deselect
                            } else {
                                Icons.Rounded.SelectAll
                            },
                            contentDescription = stringResource(R.string.more_options),
                        )
                    }

                    IconButton(
                        onClick = {
                            val selectedSongs = wrappedSongs
                                ?.filter { it.isSelected }
                                ?.map { it.item }
                                .orEmpty()
                            if (selectedSongs.isNotEmpty()) {
                                menuState.show {
                                    SelectionSongMenu(
                                        songSelection = selectedSongs,
                                        onDismiss = menuState::dismiss,
                                        clearAction = { selection = false },
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("album_selection_more_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.more_options),
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = topBarContainerColor,
                scrolledContainerColor = topBarContainerColor,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumExpressiveHeader(
    albumWithSongs: AlbumWithSongs,
    downloadState: Int,
    onSaveCover: () -> Unit,
    onArtistClick: (String) -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleLike: () -> Unit,
    onDownloadToggle: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    val scrim = MaterialTheme.colorScheme.scrim
    val isLiked = albumWithSongs.album.bookmarkedAt != null

    val likeCorner by animateDpAsState(
        targetValue = if (isLiked) 16.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "album_like_corner",
    )
    val likeContainerColor by animateColorAsState(
        targetValue = if (isLiked) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "album_like_bg",
    )
    val likeContentColor by animateColorAsState(
        targetValue = if (isLiked) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        label = "album_like_fg",
    )

    val totalDurationMs = remember(albumWithSongs.songs) {
        albumWithSongs.songs.sumOf { it.song.duration.toLong() } * 1000L
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Blurred tonal hero backdrop
        val coverUrl = albumWithSongs.album.thumbnailUrl
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .blur(32.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }

        // Smooth tonal scrim blending into surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to scrim.copy(alpha = 0.28f),
                            0.45f to surface.copy(alpha = 0.62f),
                            0.85f to surface.copy(alpha = 0.94f),
                            1.0f to surface,
                        )
                    )
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 56.dp,
                    bottom = 16.dp,
                    start = 20.dp,
                    end = 20.dp,
                ),
        ) {
            // Elevated rounded-squircle album artwork with floating save cover button
            Box(modifier = Modifier.size(204.dp)) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (!coverUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = albumWithSongs.album.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(72.dp),
                            )
                        }
                    }
                }

                if (!coverUrl.isNullOrBlank()) {
                    FilledTonalIconButton(
                        onClick = onSaveCover,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .testTag("album_save_cover_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = stringResource(R.string.album_save_cover),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bold album title
            Text(
                text = albumWithSongs.album.title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Clickable artist pills
            if (albumWithSongs.artists.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    albumWithSongs.artists.forEach { artist ->
                        Surface(
                            onClick = { onArtistClick(artist.id) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .padding(vertical = 6.dp)
                                .testTag("album_artist_chip_${artist.id}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Metadata pills (year, song count, total duration)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                albumWithSongs.album.year?.let { year ->
                    AlbumMetaPill(text = year.toString())
                }
                AlbumMetaPill(
                    text = pluralStringResource(
                        R.plurals.n_song,
                        albumWithSongs.songs.size,
                        albumWithSongs.songs.size,
                    )
                )
                if (totalDurationMs > 0L) {
                    AlbumMetaPill(text = makeTimeString(totalDurationMs))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Expressive action bar: connected Play/Shuffle split group + morphing Like + Download + More
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Connected Play / Shuffle split group
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        onClick = onPlay,
                        shape = RoundedCornerShape(
                            topStart = 28.dp,
                            bottomStart = 28.dp,
                            topEnd = 10.dp,
                            bottomEnd = 10.dp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("album_play_button"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.play),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }

                    Surface(
                        onClick = onShuffle,
                        shape = RoundedCornerShape(
                            topStart = 10.dp,
                            bottomStart = 10.dp,
                            topEnd = 28.dp,
                            bottomEnd = 28.dp,
                        ),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(width = 56.dp, height = 52.dp)
                            .testTag("album_shuffle_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.shuffle),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Morphing Like button
                Surface(
                    onClick = onToggleLike,
                    shape = RoundedCornerShape(likeCorner),
                    color = likeContainerColor,
                    contentColor = likeContentColor,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("album_like_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isLiked) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = stringResource(R.string.liked),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Download button
                FilledTonalIconButton(
                    onClick = onDownloadToggle,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("album_download_button"),
                ) {
                    when (downloadState) {
                        Download.STATE_COMPLETED -> {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = stringResource(R.string.remove_download),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Download.STATE_DOWNLOADING -> {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.download),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // More options button
                FilledTonalIconButton(
                    onClick = onMoreClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("album_more_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumMetaPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private fun albumSegmentedItemShape(index: Int, total: Int): RoundedCornerShape {
    val large = 24.dp
    val small = 6.dp
    return when {
        total <= 1 -> RoundedCornerShape(large)
        index == 0 -> RoundedCornerShape(
            topStart = large,
            topEnd = large,
            bottomStart = small,
            bottomEnd = small,
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = small,
            topEnd = small,
            bottomStart = large,
            bottomEnd = large,
        )
        else -> RoundedCornerShape(small)
    }
}

@Composable
private fun AlbumExpressiveShimmer() {
    ShimmerHost {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 64.dp,
                    start = 20.dp,
                    end = 20.dp,
                ),
        ) {
            Box(
                modifier = Modifier
                    .size(204.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .shimmer()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Spacer(modifier = Modifier.height(20.dp))
            TextPlaceholder(
                height = 28.dp,
                modifier = Modifier.width(200.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextPlaceholder(
                height = 20.dp,
                modifier = Modifier.width(130.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            repeat(6) {
                ListItemPlaceHolder()
            }
        }
    }
}

suspend fun saveAlbumImageToGallery(context: Context, imageUrl: String, albumTitle: String) {
    try {
        val request = ImageRequest.Builder(context)
            .data(imageUrl.upgradeThumbnailUrl(1200))
            .build()

        val drawable = context.imageLoader.execute(request).drawable ?: run {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.album_cover_save_failed, Toast.LENGTH_SHORT).show()
            }
            return
        }

        val bitmap = drawable.toBitmap()
        val safeName = albumTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "album_cover" }
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
        }

        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues,
        )

        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.album_cover_saved, Toast.LENGTH_SHORT).show()
            }
        } else {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.album_cover_save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    } catch (e: Exception) {
        io.github.gumlaybeg.op.utils.reportException(e, tag = "AlbumScreen")
        withContext(Dispatchers.Main) {
            Toast.makeText(context, R.string.album_cover_save_failed, Toast.LENGTH_SHORT).show()
        }
    }
}