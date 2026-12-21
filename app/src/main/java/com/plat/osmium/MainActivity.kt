package com.plat.osmium

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.plat.osmium.ui.OsmiumApp
import com.plat.osmium.utils.requestStorageAccess

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        activityInstance = this
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            requestStorageAccess(this)

        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            OsmiumApp()
        }
    }

    companion object {
        lateinit var activityInstance: MainActivity
    }
}