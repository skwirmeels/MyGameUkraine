package com.tuman.parliament

import android.content.Context
import android.media.MediaPlayer

object SoundManager {
    private var mediaPlayer: MediaPlayer? = null
    private var appContext: Context? = null
    private var currentTrackResId: Int = 0
    private var peaceIndex = 1
    private var warIndex = 1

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

    private fun findTrackResId(ctx: Context, prefix: String, index: Int): Int {
        return ctx.resources.getIdentifier("${prefix}_$index", "raw", ctx.packageName)
    }

    private fun playNextTrack(ctx: Context) {
        if (isMuted) return
        val prefix = if (isWarMode) "music_war" else "music_peace"
        var idx = if (isWarMode) warIndex else peaceIndex

        var resId = findTrackResId(ctx, prefix, idx)
        if (resId == 0 && idx > 1) {
            idx = 1
            resId = findTrackResId(ctx, prefix, 1)
        }
        // Если для войны трек ещё не загружен — играем мирный трек
        if (resId == 0 && isWarMode) {
            resId = findTrackResId(ctx, "music_peace", 1)
        }
        if (resId == 0) return

        if (isWarMode) warIndex = idx + 1 else peaceIndex = idx + 1
        currentTrackResId = resId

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
