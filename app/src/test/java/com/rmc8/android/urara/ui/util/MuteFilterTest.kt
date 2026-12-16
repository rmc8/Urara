package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.data.local.LocalMuteRule
import com.rmc8.android.urara.data.remote.model.MutedWord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MuteFilterTest {
    @Test
    fun `matches local substring and regex rules`() {
        val filter =
            MuteFilter(
                localRules =
                    listOf(
                        LocalMuteRule(pattern = "spoiler"),
                        LocalMuteRule(pattern = "con.*nt", isRegex = true),
                    ),
            )
        assertTrue(filter.matches("This is a SPOILER"))
        assertTrue(filter.matches("content here"))
        assertFalse(filter.matches("hello world"))
    }

    @Test
    fun `matches active server muted words case-insensitively`() {
        val filter = MuteFilter(serverWords = listOf(MutedWord(value = "crypto")))
        assertTrue(filter.matches("Buy CRYPTO now"))
        assertFalse(filter.matches("hello world"))
    }

    @Test
    fun `activeServerWords drops expired and blank words`() {
        val now = Instant.parse("2026-12-16T00:00:00Z")
        val words =
            listOf(
                MutedWord(value = "active"),
                MutedWord(value = "expired", expiresAt = "2026-12-15T00:00:00Z"),
                MutedWord(value = "future", expiresAt = "2026-12-17T00:00:00Z"),
                MutedWord(value = " "),
                MutedWord(value = "listOnly", actorTarget = "list"),
            )
        val active = MuteFilter.activeServerWords(words, now)
        val filter = MuteFilter(serverWords = active)
        assertTrue(filter.matches("active"))
        assertFalse(filter.matches("expired"))
        assertTrue(filter.matches("future"))
        assertFalse(filter.matches("listOnly"))
    }
}
