package com.tuman.parliament

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

object SoundManager {
    private var playThread: Thread? = null
    @Volatile private var isRunning = false
    @Volatile var isMuted = false
    @Volatile var isWarMode = false

    fun start() {
        if (isRunning) return
        isRunning = true
        playThread = Thread {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuf, 4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                isRunning = false
                return@Thread
            }

            runCatching { track.play() }

            val samplesPerChunk = bufferSize / 2
            val buffer = ShortArray(samplesPerChunk)
            var sampleIndex = 0L

            // Аккорды для мирного времени (Am -> F -> C -> G) и военного (Dm -> Bb -> Gm -> A)
            val peaceChords = arrayOf(
                doubleArrayOf(110.0, 130.81, 164.81, 220.0), // Am
                doubleArrayOf(87.31, 130.81, 174.61, 220.0), // F
                doubleArrayOf(130.81, 164.81, 196.00, 261.63), // C
                doubleArrayOf(98.00, 123.47, 146.83, 196.00)  // G
            )
            val warChords = arrayOf(
                doubleArrayOf(73.42, 110.00, 146.83, 174.61), // Dm
                doubleArrayOf(58.27, 116.54, 146.83, 174.61), // Bb
                doubleArrayOf(98.00, 116.54, 146.83, 196.00), // Gm
                doubleArrayOf(55.00, 110.00, 138.59, 164.81)  // A
            )

            while (isRunning) {
                if (isMuted) {
                    buffer.fill(0)
                    runCatching { track.write(buffer, 0, buffer.size) }
                    Thread.sleep(80)
                    continue
                }

                val chords = if (isWarMode) warChords else peaceChords
                val chordDurationSec = if (isWarMode) 3.0 else 4.5

                for (i in 0 until samplesPerChunk) {
                    val t = sampleIndex.toDouble() / sampleRate
                    val chordIdx = ((t / chordDurationSec).toInt()) % chords.size
                    val chord = chords[chordIdx]

                    // Мягкая огибающая внутри каждого аккорда
                    val localT = t % chordDurationSec
                    val env = sin((localT / chordDurationSec) * PI).coerceIn(0.0, 1.0)

                    var wave = 0.0
                    for (freq in chord) {
                        wave += sin(2.0 * PI * freq * t)
                    }
                    wave /= chord.size

                    // В военном режиме добавляем тревожный низкий пульс
                    if (isWarMode) {
                        val pulse = 0.5 + 0.5 * sin(2.0 * PI * 1.8 * t)
                        wave = wave * (0.6 + 0.4 * pulse) + 0.25 * sin(2.0 * PI * 55.0 * t) * pulse
                    }

                    val amp = if (isWarMode) 2600.0 else 2100.0
                    buffer[i] = (wave * env * amp).toInt().coerceIn(-32000, 32000).toShort()
                    sampleIndex++
                }

                runCatching { track.write(buffer, 0, buffer.size) }
            }

            runCatching {
                track.stop()
                track.release()
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isRunning = false
        playThread = null
    }
}
