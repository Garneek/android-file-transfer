package com.plat.osmium.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.R
import com.plat.osmium.domain.UserSettingsViewModel
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.ui.components.SettingsRow
import com.plat.osmium.ui.components.SettingsSwitchRow

// TODO: dialogi, wyświetlenie nazwy default servera, ustawienia użytkownika
@Composable
fun UserSettingsScreen(
  modifier: Modifier = Modifier,
  userSettingsViewModel: UserSettingsViewModel = viewModel(),
  canNavBack: Boolean = true,
  navBack: () -> Unit = {},
  bottomNavbar: @Composable () -> Unit = {},
) {
  val settings = userSettingsViewModel.settings.collectAsState().value

  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  Scaffold(
    modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      OsmiumTopBar(
        navBack = navBack,
        title = stringResource(R.string.settings_header_text),
        canNavBack = canNavBack,
        scrollBehavior = scrollBehavior,
      )
    },
    bottomBar = bottomNavbar,
  ) { padding ->
    Column(
      Modifier
        .padding(padding)
        .padding(vertical = 4.dp)
    ) {
      SettingsRow(
        title = stringResource(R.string.settings_default_server_title),
        iconResId = R.drawable.icon_upload,
      )
      SettingsRow(
        title = stringResource(R.string.settings_device_name_title),
        subtitle = settings.deviceName,
        iconResId = R.drawable.ic_home,
      )
      SettingsSwitchRow(
        title = stringResource(R.string.settings_image_preview_title),
        subtitle = stringResource(
          if (settings.imagePreview) {
            R.string.settings_setting_on
          } else {
            R.string.settings_setting_off
          }
        ),
        iconResId = R.drawable.icon_image,
        checked = settings.imagePreview,
        onCheckedChange = { userSettingsViewModel.setImagePreview(it) },
      )
      SettingsSwitchRow(
        title = stringResource(R.string.settings_media_preview_title),
        subtitle = stringResource(
          if (settings.mediaPreview) {
            R.string.settings_setting_on
          } else {
            R.string.settings_setting_off
          }
        ),
        iconResId = R.drawable.icon_video_library,
        checked = settings.mediaPreview,
        onCheckedChange = { userSettingsViewModel.setMediaPreview(it) }
      )
      SettingsRow( //wyświetlenie hasła imo przez jakiś dialog albo inną interakcję
        title = stringResource(R.string.settings_default_server_password),
        iconResId = R.drawable.icon_archive
      )
      SettingsRow(
        title = stringResource(R.string.settings_default_download_directory),
        subtitle = settings.defaultDownloadDirectory,
        iconResId = R.drawable.icon_settings
      )
    }
  }
}