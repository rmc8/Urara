package com.rmc8.android.urara.ui.timeline

import com.rmc8.android.urara.data.remote.model.FeedViewPost
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TimelineMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `toUiModel extracts reply parent author did`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/reply",
                "cid": "cidReply",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": {
                  "text": "reply",
                  "createdAt": "2026-12-15T00:00:00Z",
                  "reply": {
                    "root": {
                      "uri": "at://did:plc:2/app.bsky.feed.post/root",
                      "cid": "cidRoot"
                    },
                    "parent": {
                      "uri": "at://did:plc:3/app.bsky.feed.post/parent",
                      "cid": "cidParent"
                    }
                  }
                }
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()

        assertEquals("did:plc:3", model.replyParentAuthorDid)
        assertEquals("at://did:plc:2/app.bsky.feed.post/root", model.replyRootRef?.uri)
    }

    @Test
    fun `toUiModel maps editedAt from post view`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/edited",
                "cid": "cidEdited",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "edited", "createdAt": "2026-12-15T00:00:00Z" },
                "editedAt": "2026-12-15T00:02:00Z"
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()

        assertEquals("2026-12-15T00:02:00Z", model.editedAt)
    }

    @Test
    fun `toUiModel extracts external link card`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/1",
                "cid": "cid1",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social", "displayName": "Alice" },
                "record": { "text": "記事を読みました", "createdAt": "2026-12-15T00:00:00Z" },
                "embed": {
                  "${"$"}type": "app.bsky.embed.external#view",
                  "external": {
                    "uri": "https://www.example.com/article",
                    "title": "Sample Article",
                    "description": "Article summary",
                    "thumb": "https://cdn.example.com/thumb.jpg"
                  }
                }
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()

        val link = model.externalLink
        assertNotNull(link)
        assertEquals("https://www.example.com/article", link?.uri)
        assertEquals("Sample Article", link?.title)
        assertEquals("Article summary", link?.description)
        assertEquals("example.com", link?.domain)
        assertEquals("external", model.contentType)
    }

    @Test
    fun `toUiModel extracts quote post and images from recordWithMedia`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/2",
                "cid": "cid2",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "引用コメント", "createdAt": "2026-12-15T00:00:00Z" },
                "embed": {
                  "${"$"}type": "app.bsky.embed.recordWithMedia#view",
                  "media": {
                    "${"$"}type": "app.bsky.embed.images#view",
                    "images": [
                      { "thumb": "https://cdn.example.com/t1.jpg", "fullsize": "https://cdn.example.com/f1.jpg", "alt": "photo" }
                    ]
                  },
                  "record": {
                    "record": {
                      "${"$"}type": "app.bsky.embed.record#viewRecord",
                      "uri": "at://did:plc:2/app.bsky.feed.post/9",
                      "author": { "did": "did:plc:2", "handle": "bob.bsky.social", "displayName": "Bob" },
                      "value": { "text": "元の投稿" }
                    }
                  }
                }
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()

        assertEquals(1, model.images.size)
        assertNotNull(model.quotedPost)
        assertEquals("Bob", model.quotedPost?.authorDisplayName)
        assertEquals("元の投稿", model.quotedPost?.text)
        assertEquals("images_quote", model.contentType)
    }

    @Test
    fun `toUiModel ignores non-viewRecord quote records safely`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/3",
                "cid": "cid3",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "deleted quote", "createdAt": "2026-12-15T00:00:00Z" },
                "embed": {
                  "${"$"}type": "app.bsky.embed.record#view",
                  "record": {
                    "${"$"}type": "app.bsky.embed.record#viewNotFound",
                    "uri": "at://did:plc:2/app.bsky.feed.post/missing"
                  }
                }
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()
        assertNull(model.quotedPost)
    }

    @Test
    fun `toUiModel falls back to handle when repost reason displayName is blank`() {
        val raw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/4",
                "cid": "cid4",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "hello", "createdAt": "2026-12-15T00:00:00Z" }
              },
              "reason": {
                "${"$"}type": "app.bsky.feed.defs#reasonRepost",
                "by": {
                  "did": "did:plc:2",
                  "handle": "reposter.bsky.social",
                  "displayName": ""
                }
              }
            }
            """.trimIndent()

        val model = json.decodeFromString<FeedViewPost>(raw).toUiModel()
        assertEquals("reposter.bsky.social", model.repostedBy)
    }

    @Test
    fun `toUiModel detects Standard site document and publication embeds`() {
        val docRaw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/5",
                "cid": "cid5",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "post", "createdAt": "2026-12-15T00:00:00Z" },
                "embed": {
                  "${"$"}type": "app.bsky.embed.external#view",
                  "external": {
                    "uri": "https://blog.example.com/entry",
                    "title": "Longform Entry",
                    "description": "Details",
                    "associatedRefs": [
                      { "uri": "at://did:plc:abc/site.standard.publication/main" },
                      { "uri": "at://did:plc:abc/site.standard.document/entry1" }
                    ]
                  }
                }
              }
            }
            """.trimIndent()

        val pubRaw =
            """
            {
              "post": {
                "uri": "at://did:plc:1/app.bsky.feed.post/6",
                "cid": "cid6",
                "author": { "did": "did:plc:1", "handle": "alice.bsky.social" },
                "record": { "text": "pub", "createdAt": "2026-12-15T00:00:00Z" },
                "embed": {
                  "${"$"}type": "app.bsky.embed.external#view",
                  "external": {
                    "uri": "https://pub.example.com/",
                    "title": "My Publication",
                    "description": "Weekly essays",
                    "associatedRefs": [
                      { "uri": "at://did:plc:abc/site.standard.publication/main" }
                    ]
                  }
                }
              }
            }
            """.trimIndent()

        val docModel = json.decodeFromString<FeedViewPost>(docRaw).toUiModel()
        val pubModel = json.decodeFromString<FeedViewPost>(pubRaw).toUiModel()

        assertEquals(StandardSiteKind.DOCUMENT, docModel.externalLink?.standardSiteKind)
        assertEquals(StandardSiteKind.PUBLICATION, pubModel.externalLink?.standardSiteKind)
    }
}
