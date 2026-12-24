package com.plat.osmium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.plat.osmium.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.db.entity.TransferDirection
import com.plat.osmium.domain.TransferViewModel
import com.plat.osmium.net.NetworkManager
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.ui.components.hapticClick
import com.plat.osmium.utils.fileSizeFormatter
import com.plat.osmium.utils.formatTimeSeconds
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

@Composable
fun TransferScreen(
    modifier: Modifier = Modifier,
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    viewModel: TransferViewModel = viewModel(),
    bottomNavbar: @Composable () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OsmiumTopBar(
                navBack = navBack,
                title = stringResource(R.string.tq_header),
                canNavBack = canNavBack,
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = bottomNavbar,
        floatingActionButton = {
            FloatingActionButton(
                onClick = hapticClick { },
                modifier = Modifier
                    .animateFloatingActionButton(
                        visible = true,
                        alignment = Alignment.BottomEnd,
                    ),
            ) {
                Icon(
                    painterResource(R.drawable.icon_speed),
                    contentDescription = "Speed up transfer",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) { padding ->
        val list = viewModel.visualisationList.collectAsState(listOf()).value
        val amounts = list.fold(Pair(0L, 0L)) { pair, entry ->
            Pair(pair.first + entry.sizeDownloaded, pair.second + entry.size)
        }
        val speed = viewModel.speedStatistics.collectAsState(
            NetworkManager.SpeedStatistics(
                0f,
                0f
            )
        ).value
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val scaledSpeed = min(1f, (speed.upload + speed.download) / 5242880f)
            item(key = -1) {
                Spacer(Modifier.height(12.dp))
                RateMonitor(speed, amounts.first, amounts.second, Modifier.padding(24.dp))
            }
            items(list.size, key = { idx -> list[idx].id }) { idx ->
                val entry = list[idx]
                ListItem(
                    elevation = ListItemDefaults.elevation(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .padding(horizontal = 8.dp),
                    leadingContent = {
                        CircularWavyProgressIndicator(
                            { entry.sizeDownloaded.toFloat() / entry.size },
                            amplitude = { scaledSpeed })
                    },
                    supportingContent = {
                        Text("${fileSizeFormatter(entry.sizeDownloaded)}/${fileSizeFormatter(entry.size)}")
                    },
                    overlineContent = {
                        Text(
                            "${entry.serverName} · " + stringResource(
                                if (entry.direction == TransferDirection.Download)
                                    R.string.downloading
                                else R.string.uploading
                            )
                        )
                    },
                    trailingContent = {
                        FilledTonalIconButton(
                            onClick = hapticClick { viewModel.cancelTransfer(entry) },
                            shape = ShapeDefaults.Medium
                        ) {
                            Icon(
                                painterResource(R.drawable.icon_close),
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                ) {
                    Text(entry.relativePath, maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.height(1.dp))
            }
        }
    }
}

@Composable
private fun RateMonitor(
    speed: NetworkManager.SpeedStatistics,
    downloadedSize: Long,
    totalSize: Long,
    modifier: Modifier = Modifier
) {
    @Composable
    fun SpeedMonitor(speed: Float, label: String) {
        val speed = if (speed < 512f) 0f else speed
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .width(128.dp)
        ) {
            Text(
                fileSizeFormatter(speed.toLong()) + "/s",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                label, style = MaterialTheme.typography.labelMedium,
            )
        }
    }

    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                SpeedMonitor(speed.download, stringResource(R.string.download))
                SpeedMonitor(speed.upload, stringResource(R.string.upload))
            }

            if (totalSize != 0L) {
                Spacer(Modifier.height(8.dp))

                val timeLeft =
                    ((totalSize - downloadedSize) / max(
                        1f,
                        speed.download + speed.upload
                    )).roundToLong()
                        .formatTimeSeconds()
                Text(
                    timeLeft + " · " + fileSizeFormatter(downloadedSize) + "/" + fileSizeFormatter(
                        totalSize
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
