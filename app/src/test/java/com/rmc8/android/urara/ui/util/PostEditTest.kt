package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.ui.timeline.PostUiModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostEditTest {
    private val now = 1_800_000_000_000L

    private fun post(
        createdAtIso: String = "2027-01-15T08:00:00Z",
        editedAt: String? = null,
    ) = PostUiModel(
        uri = "at://did:plc:me/app.bsky.feed.post/3k",
        cid = "cid",
        authorDid = "did:plc:me",
        authorDisplayName = "Me",
        authorHandle = "me.bsky.social",
        authorAvatarUrl = null,
        text = "hello",
        facets = emptyList(),
        images = emptyList(),
        relativeTime = UiText.Dynamic("now"),
        createdAtIso = createdAtIso,
        editedAt = editedAt,
        repostedBy = null,
        replyCount = 0,
        repostCount = 0,
        likeCount = 0,
        viewerLikeUri = null,
        viewerRepostUri = null,
    )

    @Test
    fun `canEditPost allows own unedited post inside the window`() {
        val created = "2027-01-15T08:00:00Z"
        val createdAt =
            java.time.Instant
                .parse(created)
                .toEpochMilli()
        assertTrue(canEditPost(post(created), isOwnPost = true, now = createdAt + 60_000L))
    }

    @Test
    fun `canEditPost rejects edited posts and posts outside the window`() {
        val created = "2027-01-15T08:00:00Z"
        val createdAt =
            java.time.Instant
                .parse(created)
                .toEpochMilli()
        assertFalse(
            canEditPost(post(created, editedAt = "2027-01-15T08:01:00Z"), isOwnPost = true, now = createdAt),
        )
        assertFalse(canEditPost(post(created), isOwnPost = true, now = createdAt + POST_EDIT_WINDOW_MS + 1))
    }

    @Test
    fun `canEditPost rejects other accounts posts and invalid dates`() {
        assertFalse(canEditPost(post(), isOwnPost = false, now = now))
        assertFalse(canEditPost(post(createdAtIso = "not-a-date"), isOwnPost = true, now = now))
    }
}
