@file:Suppress("FunctionName")

package com.plat.osmium.ui

import android.icu.util.Calendar
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.plat.osmium.db.entity.Directory
import com.plat.osmium.db.entity.Server
import com.plat.osmium.domain.MainScreenViewModel
import com.plat.osmium.ui.components.ManageDirectoryDialog
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.ui.components.SectionHeader
import com.plat.osmium.ui.components.hapticClick
import com.plat.osmium.ui.components.hapticConfirm
import com.plat.osmium.utils.formatTimeSeconds
import com.plat.osmium.utils.pathFormatter


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServersListScreen(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel(),
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    navServer: (Int) -> Unit = {},
    navAddServer: () -> Unit = {},
    bottomNavbar: @Composable () -> Unit = {},
) {
    val noneText = stringResource(R.string.none)
    val dialogState = viewModel.managementDialog.collectAsState().value
    if (dialogState != MainScreenViewModel.ManagementDialogState.Closed) {
      ManageDirectoryDialog(
          viewModel,
          onDismissRequest = {
              viewModel.setDialogState(MainScreenViewModel.ManagementDialogState.Closed)
          }
      )
    }
    if (viewModel.isLoading.collectAsState().value)
        Dialog(onDismissRequest = {}) {
            ContainedLoadingIndicator(
                modifier = Modifier
                  .width(128.dp)
                  .height(128.dp)
            )
        }

    // Screen body
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier
          .fillMaxSize()
          .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OsmiumTopBar(
                navBack = navBack,
                title = stringResource(R.string.servers_header_text),
                canNavBack = canNavBack,
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = bottomNavbar
    ) { padding ->

        val directories = viewModel.directories.collectAsState(listOf()).value
        val servers = viewModel.servers.collectAsState(listOf()).value

        LazyColumn(
            Modifier
              .padding(padding)
              .padding(vertical = 4.dp)
        ) {
            item(key = 9999) {
                SectionHeader(
                    stringResource(R.string.servers),
                    onIconPress = hapticConfirm(navAddServer),
                    iconResourceId = R.drawable.icon_add,
                )
            }
            items(servers.size, key = { it + 5000 }) { idx ->
                ServerListEntry(
                    servers[idx],
                    onClick = hapticClick { navServer(servers[idx].id) },
                )

                Spacer(Modifier.height(1.dp))
            }
            item(key = 9998) {
                Spacer(modifier = Modifier.height(20.dp))
            }
            item(key = 9997) {
                SectionHeader(
                    stringResource(R.string.directories_header_text),
                    onIconPress = hapticConfirm {
                        viewModel.startAdding(noneText)
                    },
                    iconResourceId = R.drawable.icon_add,
                )
            }
            items(directories.size, { it }) { idx ->
                DirectoryListEntry(
                    directories[idx],
                    onClick = hapticClick {
                        viewModel.startEditing(directories[idx], noneText)
                    },
                    onUploadClick = hapticConfirm { viewModel.uploadFiles(directories[idx]) },
                    servers = servers,
                )
                Spacer(Modifier.height(1.dp))
            }
        }
    }
}

@Composable
fun ServerListEntry(
    serverData: Server,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
) {
    val dateNow = Calendar.getInstance().time.time
    val lastPing = serverData.lastPing?.time ?: 0
    val secondsSince = (dateNow - lastPing) / 1000

    val isOnline = secondsSince < 60

    ListItem(
        elevation = ListItemDefaults.elevation(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
          .padding(horizontal = 8.dp)
          .combinedClickable(true, onClick = onClick, onLongClick = onLongClick),
        leadingContent = {
            Icon(
                painter = painterResource(id = if (isOnline) R.drawable.icon_link else R.drawable.icon_link_off),
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = stringResource(if (isOnline) R.string.server_online_desc else R.string.server_offline_desc),
            )
        },
        content = {
            Text(
                serverData.name,
                maxLines = 1,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        supportingContent = {
            Text(
                if (isOnline) stringResource(R.string.supporting_server_online)
                else if (!(serverData.passwordValid ?: true))
                    stringResource(R.string.invalid_password)
                else if (secondsSince >= 60 * 60 * 24 * 365)
                    stringResource(R.string.supporting_server_offline)
                else stringResource(R.string.supporting_server_offline_since)
                        + secondsSince.formatTimeSeconds()
                        + " "
                        + stringResource(R.string.ago),
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
    )
}

@Composable
fun DirectoryListEntry(
    dirData: Directory,
    onClick: () -> Unit,
    onUploadClick: () -> Unit,
    servers: List<Server>,
    modifier: Modifier = Modifier,
) {
    val serverName = servers.find { s -> s.id == dirData.serverId }?.name ?: "Null"

    ListItem(
        elevation = ListItemDefaults.elevation(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
              .padding(horizontal = 8.dp)
              .clickable(true, onClick = onClick),
        leadingContent = {
            Icon(
                painter = painterResource(id = R.drawable.icon_folder),
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = stringResource(R.string.directory_icon_desc),
            )
        },
        content = {
            Text(
                pathFormatter(dirData.path),
                maxLines = 1,
                style = MaterialTheme.typography.bodyLarge,
                softWrap = false
            )
        },
        supportingContent = {
            Text(
                serverName,
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
                softWrap = false
            )
        },
        trailingContent = {
            FilledTonalIconButton(
                onClick = onUploadClick, shape = ShapeDefaults.Medium
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.icon_upload),
                    tint = MaterialTheme.colorScheme.primary,
                    contentDescription = stringResource(R.string.upload_icon_desc),
                )
            }
        },
    )
}
