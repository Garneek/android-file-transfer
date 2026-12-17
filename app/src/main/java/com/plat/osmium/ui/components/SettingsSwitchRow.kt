package com.plat.osmium.ui.components

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SettingsSwitchRow(
  title: String,
  subtitle: String? = null,
  iconResId: Int,
  modifier: Modifier = Modifier,
  showDivider: Boolean = true,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,

  ) {
  SettingsRow(
    title = title,
    subtitle = subtitle,
    iconResId = iconResId,
    modifier = modifier,
    showDivider = showDivider,
    onClick = { onCheckedChange(!checked) },
  ) {
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange
    )
  }
}