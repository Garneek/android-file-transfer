package com.plat.osmium.utils

import kotlinx.serialization.Serializable

@Serializable
object MainScreen

@Serializable
object AddServerScreen

@Serializable
data class ServerScreen(val id: Int)

@Serializable
data class ServerSettingsScreen(val id: Int)

@Serializable
data class UploadScreen(val id: Int)

@Serializable
object TransferScreen
@Serializable
object UserSettingsScreen

@Serializable
object OtherScreen

object NavInjections {
    val injections: MutableMap<Any, () -> Unit> = HashMap()
}

fun <T> navInjection(from: Any, nav: (T) -> Unit): (T) -> Unit {
    val inj = NavInjections.injections[from]
    return if (inj != null) {
        { x ->
            inj()
            nav(x)
        }
    } else nav
}

fun unitNavInjection(from: Any, nav: () -> Unit): () -> Unit = {
    navInjection<Unit>(from) { nav() }(Unit)
}

fun Any.navbarIndex() =
    when (this) {
        is TransferScreen -> 1
        is UserSettingsScreen -> 2
        is OtherScreen -> 3
        else -> 0
    }
