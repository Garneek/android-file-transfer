package com.plat.osmium.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView

@SuppressLint("ViewConstructor")
class VideoPlayer(context: Context, private val mp: MediaPlayer) : TextureView(context),
    TextureView.SurfaceTextureListener {
    private var _surface: Surface? = null

    init {
        surfaceTextureListener = this
        isOpaque = true
    }

    override fun onSurfaceTextureAvailable(
        surface: SurfaceTexture,
        width: Int,
        height: Int
    ) {
        try {
            _surface = Surface(surface);
            mp.setSurface(_surface);
        } catch (e: Exception) {
            Log.e("VideoPlayer", e.message ?: "Exception while setting surface texture")
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = false

    override fun onSurfaceTextureSizeChanged(
        surface: SurfaceTexture,
        width: Int,
        height: Int
    ) {}

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

}