package com.plat.osmium.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plat.osmium.R
import com.plat.osmium.domain.UserSettingsViewModel
import com.plat.osmium.ui.components.OsmiumTopBar
import com.plat.osmium.utils.Common

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: UserSettingsViewModel = viewModel(
        factory = UserSettingsViewModel.Factory(Common.application.settingsRepository)
    ),
    canNavBack: Boolean = true,
    navBack: () -> Unit = {},
    bottonNavbar: @Composable () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OsmiumTopBar(
                navBack = navBack,
                title = stringResource(R.string.navbar_settings),
                canNavBack = canNavBack,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = bottonNavbar,
    ) {

    }
}