package com.plat.osmium.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.R
import com.plat.osmium.domain.FilePickerViewModel
import com.plat.osmium.domain.UploadViewModel
import com.plat.osmium.ui.components.FileImageVisualisation
import com.plat.osmium.ui.components.FilePicker
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.ui.components.hapticClick
import com.plat.osmium.ui.components.hapticClickGeneric
import com.plat.osmium.ui.components.hapticConfirm
import com.plat.osmium.utils.fileSizeFormatter

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UploadScreen(
    viewModel: UploadViewModel,
    modifier: Modifier = Modifier,
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    bottomNavbar: @Composable () -> Unit = {},
) {
    val server = viewModel.server.collectAsState(null).value
    if (viewModel.pickerOpen.collectAsState().value)
        FilePicker(
            { viewModel.closeFilePicker() },
            { files -> if (server != null) viewModel.addFiles(files, server) },
            viewModel(factory = FilePickerViewModel.Factory(FilePickerViewModel.Target.MultiFile))
        )
    if (viewModel.isLoading.collectAsState().value)
        Dialog(onDismissRequest = {}) {
            ContainedLoadingIndicator(
                modifier = Modifier
                    .width(128.dp)
                    .height(128.dp)
            )
        }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OsmiumTopBar(
                navBack = navBack,
                title = stringResource(R.string.upload_header),
                subtitle = server?.name ?: "None",
                canNavBack = canNavBack,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = bottomNavbar
    ) { padding ->
        val currentFiles = viewModel.currentFiles.collectAsState().value
        val imageModifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            UploadFloatingActionButton(
                viewModel,
                navBack,
                Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(2f)
            )

            LazyColumn(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .zIndex(1f)
            ) {
                item(key = -1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                items(currentFiles.size, key = { idx -> currentFiles[idx].id }) { idx ->
                    val file = currentFiles[idx]
                    ListItem(
                        elevation = ListItemDefaults.elevation(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .animateItem(),
                        leadingContent = { FileImageVisualisation(file, imageModifier) },
                        trailingContent = {
                            FilledTonalIconButton(
                                onClick = hapticConfirm { viewModel.deleteFile(file) },
                                modifier = modifier.size(48.dp),
                                shape = ShapeDefaults.Medium,
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.icon_delete),
                                    tint = MaterialTheme.colorScheme.primary,
                                    contentDescription = stringResource(R.string.delete),
                                )
                            }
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
                item(key = -2) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadFloatingActionButton(
    viewModel: UploadViewModel,
    navBack: () -> Unit,
    modifier: Modifier
) {
    val fabMenuExpanded = viewModel.fabExpanded.collectAsState().value

    BackHandler(fabMenuExpanded) { viewModel.setFabExpanded(false) }

    FloatingActionButtonMenu(
        modifier = modifier,
        expanded = fabMenuExpanded,
        button = {
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        if (fabMenuExpanded) {
                            TooltipAnchorPosition.Start
                        } else {
                            TooltipAnchorPosition.Above
                        }
                    ),
                tooltip = {
                    PlainTooltip {
                        Text(stringResource(R.string.toggle_menu))
                    }
                },
                state = rememberTooltipState(),
            ) {
                ToggleFloatingActionButton(
                    modifier = Modifier
                        .animateFloatingActionButton(
                            visible = true,
                            alignment = Alignment.BottomEnd,
                        ),
                    checked = fabMenuExpanded,
                    onCheckedChange = hapticClickGeneric {
                        viewModel.setFabExpanded(!fabMenuExpanded)
                    },
                ) {
                    Icon(
                        painter = painterResource(if (checkedProgress > 0.5f) R.drawable.icon_close else R.drawable.icon_add),
                        contentDescription = null,
                        modifier = Modifier.animateIcon({ checkedProgress }),
                    )
                }
            }
        },
    ) {
        FloatingActionButtonMenuItem(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            onClick = hapticClick { viewModel.confirm(navBack, true) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.icon_up),
                    contentDescription = null,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.confirm_deleting)
                )
            },
        )
        FloatingActionButtonMenuItem(
            onClick = hapticClick { viewModel.confirm(navBack) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.icon_upload),
                    contentDescription = null,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.confirm)
                )
            },
        )
        FloatingActionButtonMenuItem(
            onClick = hapticClick {
                viewModel.openFilePicker()
                viewModel.setFabExpanded(false)
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.icon_add),
                    contentDescription = null,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.add_files)
                )
            },
        )
    }
}