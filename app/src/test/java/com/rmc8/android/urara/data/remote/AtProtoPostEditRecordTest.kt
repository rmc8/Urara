package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.PostEditLink
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtProtoPostEditRecordTest {
    private fun originalRecord(): kotlinx.serialization.json.JsonObject =
        buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.feed.post"))
            put("text", JsonPrimitive("Hello"))
            put("createdAt", JsonPrimitive("2026-01-01T00:00:00.000Z"))
            put("langs", buildJsonArray { add(JsonPrimitive("en")) })
            put(
                "embed",
                buildJsonObject {
                    put("\$type", JsonPrimitive("app.bsky.embed.images"))
                    put(
                        "images",
                        buildJsonArray {
                            add(
                                buildJsonObject {
                                    put("alt", JsonPrimitive("cat"))
                                    put("image", buildJsonObject {})
                                },
                            )
                            add(
                                buildJsonObject {
                                    put("image", buildJsonObject {})
                                },
                            )
                        },
                    )
                },
            )
        }

    @Test
    fun `extractPostEditTarget reads text, langs, alts, and labels`() {
        val record =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.feed.post"))
                put("text", JsonPrimitive("Hello"))
                put("langs", buildJsonArray { add(JsonPrimitive("ja")) })
                put(
                    "labels",
                    buildJsonObject {
                        put("\$type", JsonPrimitive("com.atproto.label.defs#selfLabels"))
                        put(
                            "values",
                            buildJsonArray {
                                add(buildJsonObject { put("val", JsonPrimitive("spam")) })
                            },
                        )
                    },
                )
                put(
                    "embed",
                    buildJsonObject {
                        put("\$type", JsonPrimitive("app.bsky.embed.images"))
                        put(
                            "images",
                            buildJsonArray {
                                add(
                                    buildJsonObject {
                                        put("alt", JsonPrimitive("cat"))
                                        put("image", buildJsonObject {})
                                    },
                                )
                                add(buildJsonObject { put("image", buildJsonObject {}) })
                            },
                        )
                    },
                )
            }
        val target = extractPostEditTarget(record, "bafy")
        assertEquals("bafy", target.cid)
        assertEquals("Hello", target.text)
        assertEquals(listOf("ja"), target.langs)
        assertEquals(listOf("cat", ""), target.imageAlts)
        assertEquals(listOf("spam"), target.labels)
        assertTrue(target.canLabel)
    }

    @Test
    fun `extractPostEditTarget reads custom link spans using utf8 byte offsets`() {
        val record =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.feed.post"))
                put("text", JsonPrimitive("詳細はこちら"))
                put(
                    "facets",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put(
                                    "index",
                                    buildJsonObject {
                                        put("byteStart", JsonPrimitive(9))
                                        put("byteEnd", JsonPrimitive(18))
                                    },
                                )
                                put(
                                    "features",
                                    buildJsonArray {
                                        add(
                                            buildJsonObject {
                                                put("\$type", JsonPrimitive("app.bsky.richtext.facet#link"))
                                                put("uri", JsonPrimitive("https://example.com"))
                                            },
                                        )
                                    },
                                )
                            },
                        )
                    },
                )
            }
        val target = extractPostEditTarget(record, "bafy")
        assertEquals(
            listOf(PostEditLink(startChar = 3, endChar = 6, uri = "https://example.com")),
            target.links,
        )
    }

    @Test
    fun `buildEditedPostRecord updates text, langs, alts and keeps existing labels`() {
        val record = originalRecord()
        val edited =
            buildEditedPostRecord(
                original = record,
                text = "Edited",
                facets = null,
                langs = emptyList(),
                alts = listOf("cat updated", ""),
                newLabels = listOf("spam"),
            )
        assertEquals("Edited", edited["text"]?.let { (it as JsonPrimitive).content })
        assertNull(edited["langs"])
        assertNull(edited["facets"])
        val labels = edited["labels"]?.jsonObject
        assertEquals("com.atproto.label.defs#selfLabels", labels?.get("\$type")?.let { (it as JsonPrimitive).content })
        val images = edited["embed"]?.jsonObject?.get("images") as JsonArray
        assertEquals("cat updated", images[0].jsonObject["alt"]?.let { (it as JsonPrimitive).content })
        assertEquals(false, images[1].jsonObject.containsKey("alt"))
    }

    @Test
    fun `buildEditedPostRecord never drops existing self labels`() {
        val record =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.feed.post"))
                put("text", JsonPrimitive("Hello"))
                put(
                    "labels",
                    buildJsonObject {
                        put("\$type", JsonPrimitive("com.atproto.label.defs#selfLabels"))
                        put(
                            "values",
                            buildJsonArray {
                                add(buildJsonObject { put("val", JsonPrimitive("nudity")) })
                            },
                        )
                    },
                )
            }
        val edited =
            buildEditedPostRecord(
                original = record,
                text = "Hello",
                facets = JsonArray(emptyList()),
                langs = listOf("en"),
                alts = null,
                newLabels = listOf("spam", "nudity"),
            )
        val values = edited["labels"]?.jsonObject?.get("values") as JsonArray
        val labels =
            values.map { (it.jsonObject["val"] as JsonPrimitive).content }
        assertEquals(listOf("nudity", "spam"), labels)
        assertFalse(edited.containsKey("facets"))
    }

    @Test
    fun `buildEditedPostRecord updates alt inside recordWithMedia`() {
        val record =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.feed.post"))
                put("text", JsonPrimitive("Hello"))
                put(
                    "embed",
                    buildJsonObject {
                        put("\$type", JsonPrimitive("app.bsky.embed.recordWithMedia"))
                        put(
                            "media",
                            buildJsonObject {
                                put("\$type", JsonPrimitive("app.bsky.embed.images"))
                                put(
                                    "images",
                                    buildJsonArray {
                                        add(
                                            buildJsonObject {
                                                put("alt", JsonPrimitive("old"))
                                                put("image", buildJsonObject {})
                                            },
                                        )
                                    },
                                )
                            },
                        )
                        put(
                            "record",
                            buildJsonObject {
                                put("\$type", JsonPrimitive("app.bsky.embed.record"))
                                put(
                                    "record",
                                    buildJsonObject {
                                        put("uri", JsonPrimitive("at://did:plc:x/app.bsky.feed.post/1"))
                                        put("cid", JsonPrimitive("bafy"))
                                    },
                                )
                            },
                        )
                    },
                )
            }
        val edited =
            buildEditedPostRecord(
                original = record,
                text = "Hello",
                facets = null,
                langs = listOf("en"),
                alts = listOf("new"),
                newLabels = emptyList(),
            )
        val media = edited["embed"]?.jsonObject?.get("media")?.jsonObject
        val images = media?.get("images") as JsonArray
        assertEquals("new", images[0].jsonObject["alt"]?.let { (it as JsonPrimitive).content })
        assertEquals(listOf("new"), extractPostEditTarget(edited, "cid").imageAlts)
    }
}
