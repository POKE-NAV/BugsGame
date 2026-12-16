package com.example.bugsgame.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.bugsgame.R


class SoundPlayer(context: Context) {

    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedSoundIds = mutableSetOf<Int>()

    private val screamSoundId: Int

    private var screamStreamId: Int = 0

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
            }
        }

        screamSoundId = soundPool.load(appContext, R.raw.bugs_scream, 1)
    }

    // Запуск зацикленного «крика жуков» на время действия эффекта
    fun startScream() {
        if (screamSoundId !in loadedSoundIds) return
        if (screamStreamId != 0) return

        screamStreamId = soundPool.play(
            screamSoundId,
            SCREAM_MIN_VOLUME,
            SCREAM_MIN_VOLUME,
            SCREAM_PRIORITY,
            LOOP_FOREVER,
            1f,
        )
    }

    // Громкость и тон крика зависят от силы наклона
    fun updateScream(tiltMagnitude: Float) {
        val streamId = screamStreamId
        if (streamId == 0) return

        val intensity = tiltMagnitude.coerceIn(0f, 1f)
        val volume = (SCREAM_MIN_VOLUME + (1f - SCREAM_MIN_VOLUME) * intensity)
            .coerceIn(0f, 1f)
        val rate = (SCREAM_MIN_RATE + (SCREAM_MAX_RATE - SCREAM_MIN_RATE) * intensity)
            .coerceIn(0.5f, 2f)

        soundPool.setVolume(streamId, volume, volume)
        soundPool.setRate(streamId, rate)
    }

    fun stopScream() {
        val streamId = screamStreamId
        if (streamId != 0) {
            soundPool.stop(streamId)
            screamStreamId = 0
        }
    }

    fun release() {
        stopScream()
        soundPool.release()
    }

    private companion object {
        const val MAX_STREAMS = 4
        const val LOOP_FOREVER = -1
        const val SCREAM_PRIORITY = 1
        const val SCREAM_MIN_VOLUME = 0.35f
        const val SCREAM_MIN_RATE = 0.9f
        const val SCREAM_MAX_RATE = 1.1f
    }
}
