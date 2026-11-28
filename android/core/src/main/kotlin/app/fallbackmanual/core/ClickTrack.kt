package app.fallbackmanual.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * An endless click track at [bpm], as 16-bit mono PCM: a short, soft click at the start of each
 * beat and silence between. The beat positions are computed from the total sample count, so the
 * tempo never drifts however long it plays (at 110 a minute, a beat is a fractional number of
 * samples). Played through a continuous audio stream, the timing comes from the audio clock, not
 * from timers.
 */
class ClickTrack(private val sampleRate: Int, val bpm: Int) {
    init {
        require(sampleRate > 0 && bpm in 1..300)
    }

    /** Samples per beat, as a fraction. */
    private val period = sampleRate * 60.0 / bpm
    private val clickLength = (sampleRate * CLICK_SECONDS).toInt()
    private val click = ShortArray(clickLength) { i ->
        val t = i.toDouble() / sampleRate
        // A 1.5 kHz tone with a fast decay: short and clear, not harsh.
        (sin(2 * PI * CLICK_HZ * t) * exp(-t * DECAY) * AMPLITUDE * Short.MAX_VALUE).toInt().toShort()
    }

    /** The next sample to write, counted from the first beat. */
    private var position = 0L

    /** Index of the beat at or before [sample]. */
    private fun beatAt(sample: Long): Long = (sample / period).toLong()
    private fun beatStart(beat: Long): Long = (beat * period).roundToLong()

    /** Fills [buffer] with the next stretch of the track. */
    fun fill(buffer: ShortArray) {
        for (i in buffer.indices) {
            val s = position + i
            var beat = beatAt(s)
            if (beatStart(beat + 1) <= s) beat++ // rounding at a beat boundary
            val offset = s - beatStart(beat)
            buffer[i] = if (offset in 0 until clickLength) click[offset.toInt()] else 0
        }
        position += buffer.size
    }

    companion object {
        const val CLICK_SECONDS = 0.03
        const val CLICK_HZ = 1500.0
        const val DECAY = 120.0
        /** Fraction of full scale: loud enough to hear, with room left for the voice. */
        const val AMPLITUDE = 0.6
    }
}
