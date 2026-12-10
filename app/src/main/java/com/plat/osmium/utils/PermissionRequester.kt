package com.plat.osmium.utils

import android.content.pm.PackageManager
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
