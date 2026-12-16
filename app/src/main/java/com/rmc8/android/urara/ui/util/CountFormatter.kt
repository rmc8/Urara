package com.rmc8.android.urara.ui.util

import java.text.NumberFormat
import java.util.Locale

object CountFormatter {
    fun formatCompact(
        count: Int,
        locale: Locale = Locale.getDefault(),
    ): String {
        val value = count.coerceAtLeast(0)
        return when (locale.language) {
            "ja" -> formatEastAsian(value, tenThousand = "万", hundredMillion = "億", locale = locale)
            "ko" -> formatEastAsian(value, tenThousand = "만", hundredMillion = "억", locale = locale)
            else -> formatWestern(value, locale)
        }
    }

    private fun formatEastAsian(
        value: Int,
        tenThousand: String,
        hundredMillion: String,
        locale: Locale,
    ): String =
        when {
            value >= 100_000_000 -> "${formatOneDecimal(value / 100_000_000.0, locale)}$hundredMillion"
            value >= 10_000 -> "${formatOneDecimal(value / 10_000.0, locale)}$tenThousand"
            else -> NumberFormat.getIntegerInstance(locale).format(value)
        }

    private fun formatWestern(
        value: Int,
        locale: Locale,
    ): String =
        when {
            value >= 1_000_000 -> "${formatOneDecimal(value / 1_000_000.0, locale)}M"
            value >= 1_000 -> "${formatOneDecimal(value / 1_000.0, locale)}K"
            else -> NumberFormat.getIntegerInstance(locale).format(value)
        }

    private fun formatOneDecimal(
        number: Double,
        locale: Locale,
    ): String {
        val truncated = kotlin.math.floor(number * 10.0 + 1e-9) / 10.0
        return if (truncated % 1.0 == 0.0) {
            truncated.toLong().toString()
        } else {
            String.format(locale, "%.1f", truncated)
        }
    }
}
