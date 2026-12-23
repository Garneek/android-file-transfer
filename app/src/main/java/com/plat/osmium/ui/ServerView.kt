package com.plat.osmium.ui

import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.plat.osmium.MainActivity
import com.plat.osmium.R
import com.plat.osmium.db.entity.DownloadStatus
import com.plat.osmium.db.entity.File
import com.plat.osmium.domain.ServerDetailsViewModel
import com.plat.osmium.ui.components.InternalImage
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.ui.components.UriImage
import com.plat.osmium.ui.components.VideoPlayer
import com.plat.osmium.ui.components.hapticClick
import com.plat.osmium.utils.FileType
import com.plat.osmium.utils.fileSizeFormatter
import com.plat.osmium.utils.type

const val dialogButtonScale = 1.25f

@Composable
fun FilePreviewDialog(
    file: File,
    viewModel: ServerDetailsViewModel,
    onDismissRequest: () -> Unit
) {
    val t = file.type()
    val mediaModifier = Modifier.fillMaxWidth()
    Dialog(onDismissRequest) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            val close = @Composable { h: Dp, v: Dp ->
                IconButton(
                    onClick = hapticClick(onDismissRequest),
                    modifier = Modifier
                        .padding(horizontal = h, vertical = v)
                        .scale(dialogButtonScale)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icon_close),
                        tint = MaterialTheme.colorScheme.primary,
                        contentDescription = stringResource(R.string.close),
                    )
                }
            }
            when (t) {
                FileType.Image ->
                    Box(contentAlignment = Alignment.TopEnd) {
                        UriImage(file.thumbnailUri, modifier = mediaModifier)
                        close(12.dp, 12.dp)
                    }

                FileType.Video ->
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val mp = MainActivity.activityInstance.mediaPlayer!!
                        val ctx = LocalContext.current
                        val paused = viewModel.paused.collectAsState().value
                        AndroidView(
                            factory = {
                                VideoPlayer(ctx, mp).apply {
                                    layoutParams =
                                        FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                                }
                            },
                            modifier = mediaModifier.aspectRatio(mp.videoWidth.toFloat() / mp.videoHeight.toFloat())
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            IconButton(
                                onClick = hapticClick {
                                    if (!paused) {
                                        mp.pause()
                                        viewModel.setPause(true)
                                    } else {
                                        mp.seekTo(0)
                                        mp.start()
                                        viewModel.setPause(false)
                                        viewModel.trackPlaybackPosition()
                                    }
                                },
                                modifier = Modifier
                                    .scale(dialogButtonScale)
                            ) {
                                Icon(
                                    painter = painterResource(if (!paused) R.drawable.icon_stop else R.drawable.icon_play),
                                    tint = MaterialTheme.colorScheme.primary,
                                    contentDescription = stringResource(R.string.close),
                                )
                            }
                            Spacer(Modifier.width(2.dp))
                            val progress = viewModel.playbackPosition.collectAsState().value
                            AnimatedVisibility(
                                paused,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.weight(1f)
                            ) {
                                LinearProgressIndicator(progress = { progress })
                            }
                            AnimatedVisibility(
                                !paused,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.weight(1f)
                            ) {
                                LinearWavyProgressIndicator(progress = { progress })
                            }
                            Spacer(Modifier.width(2.dp))
                            close(0.dp, 0.dp)
                        }
                    }
                else -> throw RuntimeException("Audio and document file types should not be previewed")
            }
        }
    }
}


@Composable
fun ServerView(
    serverViewModel: ServerDetailsViewModel,
    modifier: Modifier = Modifier,
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    navUpload: () -> Unit = {},
    navServerSettings: () -> Unit = {},
    bottomNavbar: @Composable () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val server = serverViewModel.server.collectAsState(null).value
    val previewing = serverViewModel.previewing.collectAsState().value
    val playing = serverViewModel.filePlaying.collectAsState().value
    if (previewing != null) {
        if (previewing.thumbnailUri != null) {
            val isVideo = previewing.type() == FileType.Video
            if (isVideo && playing != previewing) {
                serverViewModel.playbackJob?.cancel()
                MainActivity.activityInstance.dropMediaPlayer()
                MainActivity.activityInstance.preparePlayer(previewing)
                MainActivity.activityInstance.mediaPlayer!!.start()
                serverViewModel.setPause(false)
                serverViewModel.playFile(previewing)
                serverViewModel.trackPlaybackPosition()
            }
            FilePreviewDialog(previewing, serverViewModel) {
                if (isVideo) {
                    serverViewModel.playbackJob?.cancel()
                    MainActivity.activityInstance.dropMediaPlayer()
                    serverViewModel.playFile(null)
                }
                serverViewModel.preview(null)
            }
        }
    }

    Scaffold(
        modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            val subtitle = (server?.host ?: "Loading") + ":" + (server?.port ?: "?")
            Column {
                OsmiumTopBar(
                    navBack = navBack,
                    title = server?.name ?: "Loading",
                    subtitle = subtitle,
                    canNavBack = canNavBack,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = hapticClick(navUpload)) {
                            Icon(
                                painter = painterResource(R.drawable.icon_upload),
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(R.string.upload_icon_desc),
                            )
                        }
                        IconButton(onClick = hapticClick(navServerSettings)) {
                            Icon(
                                painter = painterResource(R.drawable.icon_settings),
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = stringResource(R.string.server_settings),
                            )
                        }
                    }
                )

            }
        },
        bottomBar = bottomNavbar
    ) { padding ->
        if (server != null) {
            val files = serverViewModel.files.collectAsState(listOf()).value
            serverViewModel.prepareThumbnails(server, files)
            val listView = serverViewModel.listView.collectAsState().value
            val fPlaying = serverViewModel.filePlaying.collectAsState().value
            if (listView)
                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .padding(horizontal = 8.dp)
                ) {
                    item(key = -2) {
                        ChipWheel(serverViewModel, Modifier.animateItem())
                    }
                    item(key = -1) {
                        OrderTab(serverViewModel, true, modifier.animateItem())
                    }
                    items(files.size, key = { idx -> files[idx].id }) { idx ->
                        val file = files[idx]
                        val imageModifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                        ListItem(
                            elevation = ListItemDefaults.elevation(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .animateItem(),
                            onClick = hapticClick { previewFile(file, serverViewModel, fPlaying) },
                            leadingContent = {
                                FileImage(file, imageModifier, serverViewModel, true)
                            },
                            trailingContent = {
                                DownloadButton(file, serverViewModel)
                            },
                            supportingContent = {
                                Text(text = fileSizeFormatter(file.size))
                            },
                            content = {
                                Text(
                                    text = file.relativePath,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                        )
                        Spacer(Modifier.height(1.dp))
                    }
                    item(key = -3) {
                        Spacer(Modifier.height(15.dp))
                    }
                }
            else
                LazyVerticalGrid(
                    modifier = Modifier
                        .padding(padding)
                        .padding(horizontal = 8.dp),
                    columns = GridCells.Adaptive(150.dp),
                ) {
                    item(key = -2, span = { GridItemSpan(maxLineSpan) }) {
                        ChipWheel(
                            serverViewModel, Modifier
                                .animateItem()
                                .padding(vertical = 4.dp)
                        )
                    }
                    item(key = -1, span = { GridItemSpan(maxLineSpan) }) {
                        OrderTab(
                            serverViewModel,
                            false,
                            modifier
                                .animateItem()
                                .padding(vertical = 4.dp)
                        )
                    }

                    items(files.size, key = { idx -> files[idx].id }) { idx ->
                        val file = files[idx]
                        val imageModifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.5f)
                            .clip(RoundedCornerShape(16.dp))

                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(4.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            FileImage(file, imageModifier, serverViewModel)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, bottom = 4.dp)
                                    .height(48.dp),
                                Arrangement.Start,
                                Alignment.CenterVertically
                            ) {
                                DownloadButton(file, serverViewModel)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.fillMaxSize(), Arrangement.Center) {
                                    Text(
                                        file.relativePath,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = modifier.padding(end = 4.dp),
                                    )
                                    Text(
                                        fileSizeFormatter(file.size),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                    item(key = -3) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
        }
    }
}

private fun previewFile(file: File, viewModel: ServerDetailsViewModel, fPlaying: File?) {
    if (file.type() != FileType.Audio) viewModel.preview(file)
    else if (fPlaying != file) {
        viewModel.playbackJob?.cancel()
        MainActivity.activityInstance.dropMediaPlayer()
        MainActivity.activityInstance.preparePlayer(file)
        MainActivity.activityInstance.mediaPlayer!!.start()
        viewModel.playFile(file)
        viewModel.trackPlaybackPosition()
    } else {
        viewModel.playbackJob?.cancel()
        MainActivity.activityInstance.dropMediaPlayer()
        viewModel.playFile(null)
    }
}

@Composable
private fun FileImage(
    file: File,
    modifier: Modifier = Modifier,
    viewModel: ServerDetailsViewModel,
    listView: Boolean = false
) {
    val t = file.type()
    val fPlaying = viewModel.filePlaying.collectAsState().value

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.clickable(
            enabled = t != FileType.Other,
            onClick = hapticClick { if (!listView) previewFile(file, viewModel, fPlaying) }
        )
    ) {
        when (t) {
            FileType.Audio, FileType.Other -> {
                InternalImage(
                    painterResource(
                        when (t) {
                            FileType.Audio -> R.drawable.img_aud
                            FileType.Other -> R.drawable.img_file
                        }
                    ),
                    false,
                    modifier
                )
            }

            FileType.Video, FileType.Image -> UriImage(
                file.thumbnailUri,
                modifier = modifier,
            )
        }
        if (t == FileType.Audio && fPlaying == file) {
            val progress = viewModel.playbackPosition.collectAsState().value
            CircularWavyProgressIndicator(
                progress = { progress }, modifier = Modifier.scale(
                    if (listView) 1.0f else 1.75f
                )
            )
        }
        val playIcon = @Composable {
            Icon(
                painter = painterResource(R.drawable.icon_play),
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = stringResource(R.string.download),
                modifier = Modifier.scale(2.0f)
            )
        }
        when (t) {
            FileType.Audio ->
                if (fPlaying != file) playIcon()

            FileType.Video -> playIcon()
            else -> {}
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadButton(
    file: File,
    serverViewModel: ServerDetailsViewModel,
    modifier: Modifier = Modifier
) {
    when (file.downloadStatus) {
        DownloadStatus.Downloaded -> FilledIconButton(
            onClick = hapticClick {
                serverViewModel.removeFile(
                    file
                )
            },
            modifier = modifier.size(48.dp),
            shape = ShapeDefaults.Medium,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.icon_close),
                tint = MaterialTheme.colorScheme.onPrimary,
                contentDescription = stringResource(R.string.delete),
            )
        }

        DownloadStatus.Downloading -> ContainedLoadingIndicator(modifier.size(48.dp))
        DownloadStatus.None -> FilledTonalIconButton(
            onClick = hapticClick {
                serverViewModel.downloadFile(
                    file
                )
            },
            modifier = modifier.size(48.dp),
            shape = ShapeDefaults.Medium,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.icon_download),
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = stringResource(R.string.download),
            )
        }
    }
}

@Composable
private fun ChipWheel(
    serverViewModel: ServerDetailsViewModel,
    modifier: Modifier = Modifier
) {
    Spacer(Modifier.height(4.dp))
    val filters = serverViewModel.filters.collectAsState().value
    LazyRow(
        modifier.fillMaxWidth()
    ) {
        val filtersAll = ServerDetailsViewModel.Filter.entries

        items(filtersAll.size) { idx ->
            val filter = filtersAll[idx]
            val selected = filters.contains(filter)
            FilterChip(
                selected = selected,
                onClick = hapticClick {
                    serverViewModel.toggleFilter(selected, filter)
                },
                label = { Text(filter.name) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            painter = painterResource(id = R.drawable.icon_check),
                            tint = MaterialTheme.colorScheme.primary,
                            contentDescription = stringResource(R.string.selected),
                        )
                    }
                } else {
                    null
                },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun OrderTab(
    serverViewModel: ServerDetailsViewModel,
    listView: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(
                onClick = hapticClick { serverViewModel.nextOrdering() }
            ),
        horizontalArrangement = Arrangement.Start,
        Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.icon_swap_vert),
            tint = MaterialTheme.colorScheme.primary,
            contentDescription = stringResource(R.string.change_ordering),
        )
        Spacer(Modifier.width(4.dp))
        Text(stringResource(serverViewModel.order.collectAsState().value.resourceId))
        Row(
            Modifier.fillMaxWidth(),
            Arrangement.End,
            Alignment.CenterVertically
        ) {
            IconButton(
                onClick = hapticClick { serverViewModel.toggleView() }
            ) {
                Icon(
                    painter = painterResource(if (listView) R.drawable.icon_grid else R.drawable.icon_list),
                    tint = MaterialTheme.colorScheme.primary,
                    contentDescription = stringResource(R.string.change_ordering),
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}
