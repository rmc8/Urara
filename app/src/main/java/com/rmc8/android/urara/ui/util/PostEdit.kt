package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.ui.timeline.PostUiModel
import java.time.Instant

/**
 * How long after posting the edit window stays open in the UI. The AppView
 * accepts edits for a few seconds longer to allow for clock skew.
 */
internal const val POST_EDIT_WINDOW_MS = 5 * 60_000L

/**
 * Whether the active account can edit the post: own post, never edited before,
 * and still inside the edit window.
 */
internal fun canEditPost(
    post: PostUiModel,
    isOwnPost: Boolean,
    now: Long = System.currentTimeMillis(),
): Boolean {
    if (!isOwnPost) return false
    if (!post.editedAt.isNullOrBlank()) return false
    val createdAt = runCatching { Instant.parse(post.createdAtIso).toEpochMilli() }.getOrNull() ?: return false
    return createdAt + POST_EDIT_WINDOW_MS - now > 0
}
