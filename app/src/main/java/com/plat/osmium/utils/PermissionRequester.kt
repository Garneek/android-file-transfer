package com.plat.osmium.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.plat.osmium.MainActivity
import com.plat.osmium.OsmiumApplication

class PermissionRequester(val requestValues: RequestedValues) {
    enum class RequestedValues {
        Any, All
    }

    val permissions: ArrayList<String> = arrayListOf()

    fun add(permission: String) = permissions.add(permission)
    fun add(pms: Collection<String>) = permissions.addAll(pms)

    fun request() {
        val granted: List<Boolean> = permissions.map { p ->
            OsmiumApplication.appInstance.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
        }

        val satisfied = granted.fold(false) { ret, v ->
            when (requestValues) {
                RequestedValues.Any -> ret && v
                RequestedValues.All -> ret || v
            }
        }
        if (!satisfied) {
            val filteredPermissions =
                permissions.filterIndexed { index, _ -> !granted[index] }.toTypedArray()

            if (filteredPermissions.isNotEmpty())
                MainActivity.activityInstance.requestPermissions(
                    filteredPermissions, 1234
                )
        }
    }
}


@RequiresApi(Build.VERSION_CODES.R)
fun requestStorageAccess(context: Context) {
    if (!Environment.isExternalStorageManager()) {
        try {
            Log.i("REQUEST_STORAGE_ACCESS", "Asking for file access")
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    "package:${context.packageName}".toUri()
                )
            )
        } catch (_: Exception) {
            Log.w("REQUEST_STORAGE_ACCESS", "Using fallback intent when asking for file access")
            val fallbackIntent = Intent(
                Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
            )
            context.startActivity(fallbackIntent)
        }
    }
}