package com.rmc8.android.urara.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class PostEditRulesTest {
    private val postedAt = "2026-01-01T00:00:00.000Z"
    private val now =
        Instant
            .parse("2026-01-01T00:01:00Z")
            .toEpochMilli()

    @Test
    fun `allows own fresh unedited posts`() {
        assertTrue(PostEditRules.canEditPost(true, null, postedAt, postedAt, now))
    }

    @Test
    fun `rejects other authors, edited posts, and expired windows`() {
        assertFalse(PostEditRules.canEditPost(false, null, postedAt, postedAt, now))
        assertFalse(
            PostEditRules.canEditPost(
                true,
                "2026-01-01T00:00:30.000Z",
                postedAt,
                postedAt,
                now,
            ),
        )
        assertFalse(
            PostEditRules.canEditPost(
                true,
                null,
                postedAt,
                postedAt,
                now + PostEditRules.EDIT_WINDOW_MS,
            ),
        )
    }

    @Test
    fun `counts the window from indexedAt when present`() {
        val staleCreatedAt = "2025-12-01T00:00:00.000Z"
        assertTrue(
            PostEditRules.canEditPost(
                true,
                null,
                indexedAt = postedAt,
                createdAt = staleCreatedAt,
                now = now,
            ),
        )
        assertEquals(
            4 * 60 * 1000L,
            PostEditRules.editTimeRemaining(postedAt, staleCreatedAt, now),
        )
    }

    @Test
    fun `formats remaining edit window`() {
        assertEquals("5:00", PostEditRules.formatRemaining(5 * 60 * 1000L))
        assertEquals("1:00", PostEditRules.formatRemaining(59_001L))
        assertEquals("0:00", PostEditRules.formatRemaining(-1L))
    }

    @Test
    fun `reports days until account is old enough to edit`() {
        val created = "2026-01-01T00:00:00.000Z"
        val createdMs =
            Instant
                .parse(created)
                .toEpochMilli()
        assertEquals(7, PostEditRules.accountEditWaitDays(created, createdMs))
        assertEquals(
            0,
            PostEditRules.accountEditWaitDays(
                created,
                createdMs + PostEditRules.MIN_ACCOUNT_AGE_MS,
            ),
        )
        assertEquals(0, PostEditRules.accountEditWaitDays(null, createdMs))
    }
}
