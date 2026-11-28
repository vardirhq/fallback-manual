package app.fallbackmanual

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import app.fallbackmanual.core.ClickTrack

/**
 * Plays a [ClickTrack] through one continuous audio stream on its own thread, so the beat keeps
 * the audio clock's time. Plays as media: it follows the media volume and the volume buttons,
 * mixes with the read-aloud voice, and does not sound when the phone is muted.
 */
class BeatSound(private val bpm: Int) {
    @Volatile private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ play() }, "beat-sound").apply { isDaemon = true; start() }
    }

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
    }

    private fun play() {
        val track = ClickTrack(SAMPLE_RATE, bpm)
        val min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val chunk = ShortArray(SAMPLE_RATE / 20) // 50 ms
        val audio = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder().setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setBufferSizeInBytes(maxOf(min, chunk.size * 2 * 2))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return
        try {
            audio.play()
            while (running) {
                track.fill(chunk)
                val started = System.nanoTime()
                if (audio.write(chunk, 0, chunk.size) < 0) break
                // write() blocks on a phone; where it returns at once (tests, some emulators),
                // wait instead of spinning.
                if (System.nanoTime() - started < 1_000_000) Thread.sleep(40)
            }
        } catch (_: Exception) {
            // No sound is better than a crash in the middle of CPR.
        } finally {
            runCatching { audio.stop() }
            audio.release()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
    }
}
