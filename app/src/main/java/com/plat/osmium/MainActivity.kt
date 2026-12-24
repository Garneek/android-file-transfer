package com.plat.osmium

import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.plat.osmium.db.entity.File
import com.plat.osmium.domain.ManageServerViewModel
import com.plat.osmium.domain.ServerDetailsViewModel
import com.plat.osmium.domain.UploadViewModel
import com.plat.osmium.domain.UserSettingsViewModel
import com.plat.osmium.ui.ManageServerScreen
import com.plat.osmium.ui.OtherScreen
import com.plat.osmium.ui.ServerView
import com.plat.osmium.ui.ServersListScreen
import com.plat.osmium.ui.TransferScreen
import com.plat.osmium.ui.UploadScreen
import com.plat.osmium.ui.UserSettingsScreen
import com.plat.osmium.ui.components.OsmiumBottomNavbar
import com.plat.osmium.ui.theme.OsmiumTheme
import com.plat.osmium.utils.AddServerScreen
import com.plat.osmium.utils.MainScreen
import com.plat.osmium.utils.OtherScreen
import com.plat.osmium.utils.ServerScreen
import com.plat.osmium.utils.ServerSettingsScreen
import com.plat.osmium.utils.TransferScreen
import com.plat.osmium.utils.UploadScreen
import com.plat.osmium.utils.UserSettingsScreen
import com.plat.osmium.utils.navInjection
import com.plat.osmium.utils.navbarIndex
import com.plat.osmium.utils.requestStorageAccess
import com.plat.osmium.utils.unitNavInjection

class MainActivity : ComponentActivity() {
    var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        activityInstance = this
        requestStorageAccess(this)

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            OsmiumTheme {
                OsmiumApp()
            }
        }
    }

    fun dropMediaPlayer() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun preparePlayer(file: File) {
        if (file.thumbnailUri != null) {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
                mediaPlayer!!.setDataSource(file.thumbnailUri)
                mediaPlayer!!.prepare()
            }
        }
    }


    override fun onStop() {
        super.onStop()

        dropMediaPlayer()
        OsmiumApplication.appInstance.networkManager.queue.cancelAll { true }
    }

    companion object {
        lateinit var activityInstance: MainActivity
    }
}

@Composable
private fun OsmiumApp(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = MainScreen,// UploadScreen(1),
        enterTransition = { slideInHorizontally() },
        exitTransition = { slideOutHorizontally() },
        popEnterTransition = { slideInHorizontally() },
        popExitTransition = { slideOutHorizontally() },
        predictivePopEnterTransition = { slideInHorizontally() },
        predictivePopExitTransition = { slideOutHorizontally() },
    ) {
        val navBack = { from: Any -> unitNavInjection(from) { navController.navigateUp() } }
        val canNavBack = { navController.previousBackStackEntry != null }

        @Composable
        fun BottomNavbar(from: Any) {
            val idx = from.navbarIndex()
            OsmiumBottomNavbar(
                idx,
                unitNavInjection(from) {
                    navController.navigate(MainScreen)
                    while (navController.previousBackStackEntry != null)
                        navController.popBackStack()
                },
                unitNavInjection(from) { navController.navigate(TransferScreen) },
                unitNavInjection(from) { navController.navigate(UserSettingsScreen) },
//                navDebug = unitNavInjection(from) { navController.navigate(OtherScreen) }
            )
        }

        composable<MainScreen> {
            ServersListScreen(
                navBack = navBack(MainScreen),
                canNavBack = canNavBack(),
                navServer = navInjection(MainScreen) { id -> navController.navigate(ServerScreen(id)) },
                navAddServer = unitNavInjection(MainScreen) { navController.navigate(AddServerScreen) },
                bottomNavbar = { BottomNavbar(MainScreen) }
            )
        }

        composable<AddServerScreen> {
            ManageServerScreen(
                navBack = navBack(AddServerScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(AddServerScreen) }
            )
        }

        composable<ServerScreen> { backStackEntry ->
            val screen: ServerScreen = backStackEntry.toRoute()
            val sid = screen.id
            ServerView(
                serverViewModel = viewModel(
                    factory = ServerDetailsViewModel.Factory(
                        serverId = sid,
                    )
                ),
                navBack = navBack(ServerScreen),
                navUpload = unitNavInjection(ServerScreen) { navController.navigate(UploadScreen(sid)) },
                canNavBack = canNavBack(),
                navServerSettings = unitNavInjection(ServerScreen) {
                    navController.navigate(ServerSettingsScreen(sid))
                },
                bottomNavbar = { BottomNavbar(ServerScreen) }
            )
        }

        composable<UploadScreen> { backStackEntry ->
            val screen: UploadScreen = backStackEntry.toRoute()
            val sid = screen.id
            UploadScreen(
                viewModel = viewModel(factory = UploadViewModel.Factory(sid)),
                navBack = navBack(UploadScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(UploadScreen) },
            )
        }

        composable<ServerSettingsScreen> { backStackEntry ->
            val screen: ServerScreen = backStackEntry.toRoute()
            val sid = screen.id
            ManageServerScreen(
                navBack = navBack(ServerSettingsScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(ServerSettingsScreen) },
                manageServerViewModel = viewModel(
                    factory = ManageServerViewModel.Factory(sid)
                ),
                navHome = unitNavInjection(ServerSettingsScreen) {
                    navController.navigate(MainScreen)
                    while (navController.previousBackStackEntry != null)
                        navController.popBackStack()
                }
            )
        }

        composable<UserSettingsScreen> {
            UserSettingsScreen(
                navBack = navBack(UserSettingsScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(UserSettingsScreen) },
                userSettingsViewModel = viewModel(
                    factory = UserSettingsViewModel.Factory()
                ),
            )
        }

        composable<OtherScreen> {
            OtherScreen(
                navBack = navBack(OtherScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(OtherScreen) }
            )
        }

        composable<TransferScreen> {
            TransferScreen(
                navBack = navBack(TransferScreen),
                canNavBack = canNavBack(),
                bottomNavbar = { BottomNavbar(TransferScreen) }
            )
        }
    }
}
