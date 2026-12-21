package com.tuman.parliament

import android.content.Context
import android.media.MediaPlayer
import kotlin.random.Random

object SoundManager {
    private var mediaPlayer: MediaPlayer? = null
    private var appContext: Context? = null
    private var lastPeaceTrack = 0
    private var lastWarTrack = 0

    var isMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                runCatching { mediaPlayer?.pause() }
            } else {
                if (mediaPlayer != null) {
                    runCatching { mediaPlayer?.start() }
                } else {
                    appContext?.let { playNextTrack(it) }
                }
            }
        }

    var isWarMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                appContext?.let { playNextTrack(it) }
            }
        }

    fun start(ctx: Context) {
        appContext = ctx.applicationContext
        if (isMuted) return
        if (mediaPlayer != null) {
            runCatching {
                if (mediaPlayer?.isPlaying == false) mediaPlayer?.start()
            }
            return
        }
        playNextTrack(ctx.applicationContext)
    }

    fun playEventTheme(theme: String) {
        val warTheme = theme.lowercase().contains("war") ||
                theme.lowercase().contains("front") ||
                theme.lowercase().contains("missile") ||
                theme.lowercase().contains("battle")
        isWarMode = warTheme
    }

    private fun pickNextIndex(isWar: Boolean): Int {
        val last = if (isWar) lastWarTrack else lastPeaceTrack
        var next = Random.nextInt(1, 6) // От 1 до 5
        if (next == last) {
            next = (next % 5) + 1
        }
        if (isWar) lastWarTrack = next else lastPeaceTrack = next
        return next
    }

    private fun playNextTrack(ctx: Context) {
        if (isMuted) return
        val prefix = if (isWarMode) "music_war" else "music_peace"
        val idx = pickNextIndex(isWarMode)

        var resId = ctx.resources.getIdentifier("${prefix}_$idx", "raw", ctx.packageName)
        if (resId == 0) {
            resId = ctx.resources.getIdentifier("${prefix}_1", "raw", ctx.packageName)
        }
        if (resId == 0) return

        releasePlayer()
        runCatching {
            mediaPlayer = MediaPlayer.create(ctx, resId)?.apply {
                setVolume(0.75f, 0.75f)
                setOnCompletionListener {
                    playNextTrack(ctx)
                }
                start()
            }
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun stop() {
        releasePlayer()
    }
}
