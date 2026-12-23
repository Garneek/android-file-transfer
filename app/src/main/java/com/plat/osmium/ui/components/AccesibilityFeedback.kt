package com.plat.osmium.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun <T> clickAudio(function: (T) -> Unit): (T) -> Unit {
    val audioManager = LocalContext.current.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    return { x ->
        audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
        function(x)
    }
}

@Composable
fun <T> hapticClickGeneric(function: (T) -> Unit): (T) -> Unit {
    val haptics = LocalHapticFeedback.current
    return clickAudio { x ->
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        function(x)
    }
}

@Composable
fun hapticClick(function: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val cb = clickAudio<Unit> {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        function()
    }
    return { cb(Unit) }
}

@Composable
fun hapticLongPress(function: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val cb = clickAudio<Unit> {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        function()
    }
    return { cb(Unit) }
}

@Composable
fun hapticConfirm(function: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val cb = clickAudio<Unit> {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        function()
    }
    return { cb(Unit) }
}

@Composable
fun hapticReject(function: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val cb = clickAudio<Unit> {
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        function()
    }
    return { cb(Unit) }
}

@Composable
fun withHapticFeedback(type: HapticFeedbackType, function: () -> Unit): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val cb = clickAudio<Unit> {
        haptics.performHapticFeedback(type)
        function()
    }
    return { cb(Unit) }
}