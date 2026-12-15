package com.rmc8.android.urara.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CountFormatterTest {

    @Test
    fun `formats counts cleanly for Japanese locale`() {
        assertEquals("999", CountFormatter.formatCompact(999, Locale.JAPANESE))
        assertEquals("1,234", CountFormatter.formatCompact(1_234, Locale.JAPANESE))
        assertEquals("1万", CountFormatter.formatCompact(10_000, Locale.JAPANESE))
        assertEquals("3.1万", CountFormatter.formatCompact(31_200, Locale.JAPANESE))
        assertEquals("1.2億", CountFormatter.formatCompact(125_000_000, Locale.JAPANESE))
    }

    @Test
    fun `formats counts cleanly for Korean locale`() {
        assertEquals("3.1만", CountFormatter.formatCompact(31_200, Locale.KOREAN))
        assertEquals("1억", CountFormatter.formatCompact(100_000_000, Locale.KOREAN))
    }

    @Test
    fun `formats counts cleanly for English locale`() {
        assertEquals("999", CountFormatter.formatCompact(999, Locale.ENGLISH))
        assertEquals("1.2K", CountFormatter.formatCompact(1_234, Locale.ENGLISH))
        assertEquals("31K", CountFormatter.formatCompact(31_000, Locale.ENGLISH))
        assertEquals("1.2M", CountFormatter.formatCompact(1_250_000, Locale.ENGLISH))
    }
}
