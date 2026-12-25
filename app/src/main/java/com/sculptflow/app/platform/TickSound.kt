package com.sculptflow.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.sculptflow.app.R

/**
 * dishé's own soft tick for the height ruler, weight dial and birthday wheels.
 *
 * It used to be Android's key click, which only plays when the phone's "Touch sounds" setting is
 * on, and that is off out of the box on realme and many other phones, so she heard nothing. This
 * plays a 30 ms tick bundled with the app (made for dishé, not taken from anywhere) through a tiny
 * SoundPool, so it starts with no delay. It follows the phone, not Touch sounds: silent when the
 * phone is on silent or vibrate, and as loud as the phone's system sounds otherwise.
 */
object TickSound {
    private const val VOLUME = 0.55f

    private var pool: SoundPool? = null
    private var audio: AudioManager? = null
    private var soundId = 0

    @Volatile
    private var ready = false

    /** Loads the tick once for the whole app; cheap to call from every ruler. */
    @Synchronized
    fun warmUp(context: Context) {
        if (pool != null) return
        runCatching {
            val app = context.applicationContext
            audio = app.getSystemService(AudioManager::class.java)
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val newPool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build()
            // Only one sound is ever loaded, so any successful load means the tick is ready.
            newPool.setOnLoadCompleteListener { _, _, status -> if (status == 0) ready = true }
            soundId = newPool.load(app, R.raw.dishe_tick, 1)
            pool = newPool
        }
    }

    /** One tick, unless the phone is on silent or vibrate. Never throws. */
    fun play() {
        val current = pool ?: return
        if (!ready) return
        if (audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        runCatching { current.play(soundId, VOLUME, VOLUME, 1, 0, 1f) }
    }
}
