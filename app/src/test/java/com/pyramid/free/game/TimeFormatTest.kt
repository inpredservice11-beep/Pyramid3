package com.pyramid.free.game

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun timerFormatsMinutesAndSeconds() {
        assertEquals("00:00", TimeFormat.timer(0))
        assertEquals("00:05", TimeFormat.timer(5_999))
        assertEquals("01:05", TimeFormat.timer(65_000))
        assertEquals("100:00", TimeFormat.timer(100 * 60 * 1000L))
    }

    @Test
    fun timerCoercesNegativeValuesToZero() {
        assertEquals("00:00", TimeFormat.timer(-5_000))
    }

    @Test
    fun shortFormatsWithoutLeadingZeroMinutes() {
        assertEquals("0:00", TimeFormat.short(0))
        assertEquals("0:05", TimeFormat.short(5_000))
        assertEquals("1:05", TimeFormat.short(65_000))
        assertEquals("12:34", TimeFormat.short(754_000))
    }

    @Test
    fun shortCoercesNegativeValuesToZero() {
        assertEquals("0:00", TimeFormat.short(-1))
    }
}
