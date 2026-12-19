package com.rmc8.android.urara.ui.timeline

import com.rmc8.android.urara.ui.util.UiText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineReplyFilterTest {
    private val viewerDid = "did:plc:viewer"

    @Test
    fun `shows non-reply posts`() {
        assertTrue(shouldShowFollowingTimelinePost(post(), viewerDid) { null })
    }

    @Test
    fun `hides replies to people the viewer does not follow`() {
        assertFalse(
            shouldShowFollowingTimelinePost(
                post(replyParentAuthorDid = "did:plc:stranger"),
                viewerDid,
            ) { false },
        )
    }

    @Test
    fun `shows replies to followed people`() {
        assertTrue(
            shouldShowFollowingTimelinePost(
                post(replyParentAuthorDid = "did:plc:friend"),
                viewerDid,
            ) { true },
        )
    }

    @Test
    fun `shows replies to the viewer and self-threads`() {
        assertTrue(
            shouldShowFollowingTimelinePost(
                post(replyParentAuthorDid = viewerDid),
                viewerDid,
            ) { false },
        )
        assertTrue(
            shouldShowFollowingTimelinePost(
                post(authorDid = "did:plc:alice", replyParentAuthorDid = "did:plc:alice"),
                viewerDid,
            ) { false },
        )
    }

    @Test
    fun `keeps replies when follow status could not be resolved`() {
        assertTrue(
            shouldShowFollowingTimelinePost(
                post(replyParentAuthorDid = "did:plc:error"),
                viewerDid,
            ) { null },
        )
    }

    private fun post(
        authorDid: String = "did:plc:alice",
        replyParentAuthorDid: String? = null,
    ): PostUiModel =
        PostUiModel(
            uri = "at://$authorDid/app.bsky.feed.post/1",
            cid = "cid1",
            authorDid = authorDid,
            authorDisplayName = "Alice",
            authorHandle = "alice.bsky.social",
            authorAvatarUrl = null,
            text = "hello",
            facets = emptyList(),
            images = emptyList(),
            relativeTime = UiText.Dynamic("now"),
            repostedBy = null,
            replyParentAuthorDid = replyParentAuthorDid,
            replyCount = 0,
            repostCount = 0,
            likeCount = 0,
            viewerLikeUri = null,
            viewerRepostUri = null,
        )
}
