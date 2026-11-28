package app.fallbackmanual.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ClickTrackTest {
    /** Sample indexes where a click starts (silence before, sound at). */
    private fun onsets(track: ClickTrack, samples: Int, chunk: Int): List<Int> {
        val all = ShortArray(samples)
        val buf = ShortArray(chunk)
        var at = 0
        while (at < samples) {
            track.fill(buf)
            val n = minOf(chunk, samples - at)
            System.arraycopy(buf, 0, all, at, n)
            at += n
        }
        // The click starts at phase 0 of a sine, so its first sample is 0: an onset is the first
        // nonzero sample after a long silence, minus one.
        val out = mutableListOf<Int>()
        var silent = 1_000_000 // silence before the first beat
        for (i in all.indices) {
            if (all[i].toInt() == 0) silent++ else {
                if (silent > 1000) out += i - 1
                silent = 0
            }
        }
        return out
    }

    @Test
    fun keepsExactTempoOverAMinute() {
        val rate = 44_100
        val track = ClickTrack(rate, 110)
        val beats = onsets(track, rate * 60, chunk = 2048)
        assertEquals(110, beats.size) // exactly 110 clicks in one minute
        val period = rate * 60.0 / 110
        beats.forEachIndexed { k, s -> assertTrue("beat $k at $s", abs(s - k * period) <= 1.0) } // no drift
    }

    @Test
    fun chunkSizeDoesNotChangeTheTrack() {
        val a = ClickTrack(48_000, 110)
        val b = ClickTrack(48_000, 110)
        assertEquals(onsets(a, 48_000 * 5, 512), onsets(b, 48_000 * 5, 4096))
    }

    @Test
    fun clickIsShortAndBelowFullScale() {
        val track = ClickTrack(44_100, 110)
        val buf = ShortArray(44_100 * 60 / 110)
        track.fill(buf)
        val loud = buf.indexOfLast { abs(it.toInt()) > 0 }
        assertTrue("click lasts ${loud}samples", loud < 44_100 * ClickTrack.CLICK_SECONDS)
        assertTrue(buf.maxOf { abs(it.toInt()) } <= Short.MAX_VALUE * ClickTrack.AMPLITUDE)
    }
}
