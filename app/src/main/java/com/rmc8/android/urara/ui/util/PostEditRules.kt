package com.rmc8.android.urara.ui.util

import java.time.Instant

/**
 * Client-side rules for editing posts: a five-minute window counted from the
 * AppView indexed time, and accounts at least seven days old.
 */
internal object PostEditRules {
    const val EDIT_WINDOW_MS: Long = 5 * 60 * 1000L
    const val MIN_ACCOUNT_AGE_MS: Long = 7 * 24 * 60 * 60 * 1000L
    private const val DAY_MS: Long = 24 * 60 * 60 * 1000L

    fun editReferenceTime(
        indexedAt: String,
        createdAt: String,
    ): String = indexedAt.ifBlank { createdAt }

    fun editTimeRemaining(
        indexedAt: String,
        createdAt: String,
        now: Long = System.currentTimeMillis(),
    ): Long {
        val postedAt = parseEpochMs(editReferenceTime(indexedAt, createdAt)) ?: return 0L
        return (postedAt + EDIT_WINDOW_MS - now).coerceAtLeast(0L)
    }

    fun formatRemaining(ms: Long): String {
        val totalSeconds = ((ms.coerceAtLeast(0L) + 999L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "$minutes:${seconds.toString().padStart(2, '0')}"
    }

    fun accountEditWaitDays(
        accountCreatedAt: String?,
        now: Long = System.currentTimeMillis(),
    ): Int {
        val createdAt = parseEpochMs(accountCreatedAt) ?: return 0
        val remaining = createdAt + MIN_ACCOUNT_AGE_MS - now
        return if (remaining > 0L) ((remaining + DAY_MS - 1L) / DAY_MS).toInt() else 0
    }

    fun canEditPost(
        isOwnPost: Boolean,
        editedAt: String?,
        indexedAt: String,
        createdAt: String,
        now: Long = System.currentTimeMillis(),
    ): Boolean {
        if (!isOwnPost || !editedAt.isNullOrBlank()) return false
        val reference = editReferenceTime(indexedAt, createdAt)
        if (parseEpochMs(reference) == null) return true
        return editTimeRemaining(indexedAt, createdAt, now) > 0L
    }

    private fun parseEpochMs(value: String?): Long? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
    }
}
