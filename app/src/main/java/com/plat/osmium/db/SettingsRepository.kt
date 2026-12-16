package com.plat.osmium.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.plat.osmium.utils.defaultDir
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class UserSettings(
    val defaultServer: Int? = null,
    val deviceName: String = android.os.Build.MODEL,
    val imagePreview: Boolean = true,
    val mediaPreview: Boolean = true,
    val defaultServerPassword: String = "password",
    val defaultDownloadDirectory: String = defaultDir().path + "/Download",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val DEFAULT_SERVER = intPreferencesKey("default_server")
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val IMAGE_PREVIEW = booleanPreferencesKey("image_preview")
        val MEDIA_PREVIEW = booleanPreferencesKey("media_preview")
        val DEFAULT_SERVER_PASSWORD = stringPreferencesKey("default_server_password")
        val DEFAULT_DOWNLOAD_DIRECTORY = stringPreferencesKey("default_download_directory")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            defaultServer = p[Keys.DEFAULT_SERVER],
            deviceName = p[Keys.DEVICE_NAME] ?: android.os.Build.MODEL,
            imagePreview = p[Keys.IMAGE_PREVIEW] ?: true,
            mediaPreview = p[Keys.MEDIA_PREVIEW] ?: true,
            defaultServerPassword = p[Keys.DEFAULT_SERVER_PASSWORD] ?: "password",
            defaultDownloadDirectory = p[Keys.DEFAULT_DOWNLOAD_DIRECTORY]
                ?: (defaultDir().path + "/Download"),
        )
    }

    suspend fun setDefaultServer(v: Int?) = context.dataStore.edit { // taki check jest ok?
        if (v != null) {
            it[Keys.DEFAULT_SERVER] = v
        } else {
            it.remove(Keys.DEFAULT_SERVER)
        }
    }

    suspend fun setDeviceName(v: String) = context.dataStore.edit { it[Keys.DEVICE_NAME] = v }
    suspend fun setImagePreview(v: Boolean) = context.dataStore.edit { it[Keys.IMAGE_PREVIEW] = v }
    suspend fun setMediaPreview(v: Boolean) = context.dataStore.edit { it[Keys.MEDIA_PREVIEW] = v }
    suspend fun setDefaultServerPassword(v: String) = context.dataStore.edit {
        it[Keys.DEFAULT_SERVER_PASSWORD] = v
    }
    suspend fun setDefaultDownloadDirectory(v: String) = context.dataStore.edit {
        it[Keys.DEFAULT_DOWNLOAD_DIRECTORY] = v
    }
}

