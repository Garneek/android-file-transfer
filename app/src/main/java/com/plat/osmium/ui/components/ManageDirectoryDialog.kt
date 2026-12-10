package com.plat.osmium.ui.components

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.R
import com.plat.osmium.db.Server
import com.plat.osmium.domain.FilePickerViewModel
import com.plat.osmium.domain.DirectoriesListViewModel
import kotlin.math.min

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun ManageDirectoryDialog(
  directoryViewModel: DirectoriesListViewModel,
  onDismissRequest: () -> Unit,
) {
  val servers = directoryViewModel.servers.collectAsState(listOf()).value

  when (val dialogState = directoryViewModel.managementDialog.collectAsState().value) {
    DirectoriesListViewModel.ManagementDialogState.Start,
    DirectoriesListViewModel.ManagementDialogState.ConfirmDelete,
    DirectoriesListViewModel.ManagementDialogState.Edit,
    DirectoriesListViewModel.ManagementDialogState.EditServer ->
      DialogBase(
        onDismissRequest,
        height =
          when (dialogState) {
            DirectoriesListViewModel.ManagementDialogState.Edit -> 300.dp
            DirectoriesListViewModel.ManagementDialogState.EditServer ->
              min(150 + 80 * servers.size, 450).dp
            else -> 200.dp
          }
      ) {
        AnimatedVisibility(
          dialogState == DirectoriesListViewModel.ManagementDialogState.Start,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          StartDialog(onEdit = {
            directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.Edit)
          }, onDelete = {
            directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.ConfirmDelete)
          })
        }
        AnimatedVisibility(
          dialogState == DirectoriesListViewModel.ManagementDialogState.ConfirmDelete,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          ConfirmDeleteDialog(
            onDismissRequest,
            onDeleteConfirm = {
              directoryViewModel.deleteCurrentDirectory()
              onDismissRequest()
            }
          )
        }
        AnimatedVisibility(
          dialogState == DirectoriesListViewModel.ManagementDialogState.Edit,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          val editing = directoryViewModel.dialogType.collectAsState().value == DirectoriesListViewModel.DialogType.Edit
          EditDialog(
            dirState = directoryViewModel.directoryTfState,
            serverState = directoryViewModel.serverTfState,
            onEditDirectory = { directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.EditDirectory) },
            onEditServer = {
              directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.EditServer)
            },
            onConfirm = {
              if (!editing) directoryViewModel.saveDirectory()
              onDismissRequest()
            },
            canConfirm = directoryViewModel.dialogEntry.collectAsState().value?.serverId != null || editing,
            editing = editing,
          )
        }
        AnimatedVisibility(
          dialogState == DirectoriesListViewModel.ManagementDialogState.EditServer,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          ChooseServer(
            onDismissRequest,
            servers
          ) { id -> directoryViewModel.updateDirectory(serverId = id)
            directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.Edit)
          }
        }
      }

    DirectoriesListViewModel.ManagementDialogState.EditDirectory -> FilePicker(
      onDismissRequest = {
        directoryViewModel.setDialogState(DirectoriesListViewModel.ManagementDialogState.Edit)
      },
      onConfirm = { fileList ->
        if (fileList.isNotEmpty()) directoryViewModel.updateDirectory(
          fileList[0]
        )
      },
      filePickerViewModel = viewModel(
        factory = FilePickerViewModel.Factory(FilePickerViewModel.Target.Directory)
      ),
    )

    else -> {}
  }
}

@Composable
private fun ChooseServer(
  onDismissRequest: () -> Unit,
  serverList: List<Server>,
  onPicked: (Int) -> Unit
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      Text(
        stringResource(R.string.dialog_directory_edit_server_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(16.dp),
      )
    },
    bottomBar = {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End
      ) {
        TextButton(onClick = hapticClick(onDismissRequest)) {
          Text(
            stringResource(R.string.cancel),
            maxLines = 1
          )
        }
      }
    }
  ) { paddingValues ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
    ) {
      item{
        Spacer(Modifier.height(4.dp))
      }
      items(serverList.size) { idx ->
        ListItem(
          onClick = hapticConfirm {onPicked(serverList[idx].id)},
          elevation = ListItemDefaults.elevation(2.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 16.dp),
          leadingContent = {
            Icon(
              painter = painterResource(id = R.drawable.icon_wifi),
              tint = MaterialTheme.colorScheme.primary,
              contentDescription = stringResource(R.string.servers_header_text),
            )
          },
          content = {
            Text(
              serverList[idx].name,
              maxLines = 1,
              style = MaterialTheme.typography.bodyLarge,
            )
          },
          supportingContent = {
            Text(
              serverList[idx].host + ":" + serverList[idx].port,
              maxLines = 1,
              style = MaterialTheme.typography.bodyMedium,
            )
          },
        )

        Spacer(Modifier.height(4.dp))
      }
    }
  }
}

@Composable
private fun StartDialog(
  onEdit: () -> Unit = {},
  onDelete: () -> Unit = {},
) {
  DialogContent(
    stringResource(R.string.popup_dir_manage_title),
    stringResource(R.string.popup_dir_manage_text),
  ) {
    TextButton(onClick = hapticClick(onEdit)) {
      Text(
        stringResource(R.string.edit), color = MaterialTheme.colorScheme.secondary, maxLines = 1
      )
    }
    Spacer(Modifier.width(16.dp))
    TextButton(onClick = hapticClick(onDelete)) {
      Text(
        stringResource(R.string.delete), maxLines = 1
      )
    }
  }
}

@Composable
private fun EditDialog(
  dirState: TextFieldState,
  serverState: TextFieldState,
  onEditDirectory: () -> Unit,
  onEditServer: () -> Unit,
  onConfirm: () -> Unit,
  editing: Boolean = true,
  canConfirm: Boolean = true,
) {
  Column(
    modifier = Modifier
      .fillMaxHeight(),
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    Column() {
      Text(
        stringResource(
          if (editing) R.string.dialog_directory_edit_title
          else R.string.dialog_directory_add_title
        ),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(16.dp)
      )

      OutlinedTextField(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 16.dp)
          .padding(horizontal = 16.dp),
        readOnly = true,
        state = dirState,
        label = { Text(stringResource(R.string.dialog_directory_edit_dir_label)) },
        trailingIcon = {
          IconButton(onClick = hapticClick(onEditDirectory)) {
            Icon(
              painter = painterResource(id = R.drawable.icon_edit),
              tint = MaterialTheme.colorScheme.primary,
              contentDescription = stringResource(R.string.edit),
            )
          }
        },
        shape = OutlinedTextFieldDefaults.roundedShape,
        lineLimits = TextFieldLineLimits.SingleLine
      )

      OutlinedTextField(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        readOnly = true,
        state = serverState,
        label = { Text(stringResource(R.string.dialog_directory_edit_server_label)) },
        trailingIcon = {
          IconButton(onClick = hapticClick(onEditServer)) {
            Icon(
              painter = painterResource(id = R.drawable.icon_edit),
              tint = MaterialTheme.colorScheme.primary,
              contentDescription = stringResource(R.string.edit),
            )
          }
        },
        shape = OutlinedTextFieldDefaults.roundedShape,
        lineLimits = TextFieldLineLimits.SingleLine
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.End
    ) {
      TextButton(onClick = hapticClick(onConfirm), enabled = canConfirm) {
        Text(
          stringResource(R.string.confirm),
          maxLines = 1
        )
      }
    }
  }
}

@Composable
private fun ConfirmDeleteDialog(
  onDismissRequest: () -> Unit = {},
  onDeleteConfirm: () -> Unit = {},
) {
  DialogContent(
    stringResource(R.string.popup_dir_confirm_delete_title),
    stringResource(R.string.popup_dir_confirm_delete_text),
  ) {
    TextButton(onClick = hapticClick(onDismissRequest)) {
      Text(
        stringResource(R.string.cancel),
        color = MaterialTheme.colorScheme.secondary,
        maxLines = 1
      )
    }
    Spacer(Modifier.width(16.dp))
    TextButton(onClick = hapticConfirm(onDeleteConfirm)) {
      Text(
        stringResource(R.string.delete),
        maxLines = 1
      )
    }
  }
}