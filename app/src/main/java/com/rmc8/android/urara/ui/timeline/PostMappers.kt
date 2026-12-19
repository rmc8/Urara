package com.rmc8.android.urara.ui.timeline

import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtUri
import com.rmc8.android.urara.data.remote.model.FeedViewPost
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.ui.util.UiText
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.time.Duration
import java.time.Instant

internal fun FeedViewPost.toUiModel(): PostUiModel {
    val reasonType = reason?.get("\$type")?.jsonPrimitive?.contentOrNull
    val repostedBy =
        if (reasonType == "app.bsky.feed.defs#reasonRepost") {
            val by = reason["by"]?.jsonObject
            by
                ?.get("displayName")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: by
                    ?.get("handle")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    val isPinned = reasonType == "app.bsky.feed.defs#reasonPin"
    return post.toUiModel(repostedBy = repostedBy, isPinned = isPinned)
}

internal fun PostView.toUiModel(
    repostedBy: String? = null,
    isPinned: Boolean = false,
): PostUiModel {
    val videoInfo = extractVideoInfo(embed)
    val quoteInfo = extractQuotedEmbed(embed)
    val replyParentUri = record.reply?.parent?.uri
    val replyParentAuthorDid = replyParentUri?.let { AtUri.parse(it)?.authority }
    return PostUiModel(
        uri = uri,
        cid = cid,
        authorDid = author.did,
        authorDisplayName = author.displayName?.takeIf { it.isNotBlank() } ?: author.handle,
        authorHandle = author.handle,
        authorAvatarUrl = author.avatar,
        text = record.text,
        facets = record.facets,
        images = extractImages(embed),
        hasVideo = videoInfo.hasVideo,
        videoThumbUrl = videoInfo.thumbUrl,
        videoPlaylistUrl = videoInfo.playlistUrl,
        videoAspectRatio = videoInfo.aspectRatio,
        externalLink = extractExternalLink(embed),
        quotedPost = quoteInfo.post,
        quotedUnavailableReason = quoteInfo.unavailableReason,
        quotedCollection = quoteInfo.collection,
        relativeTime = formatRelativeTime(record.createdAt.ifBlank { indexedAt }),
        createdAtIso = record.createdAt.ifBlank { indexedAt },
        indexedAtIso = indexedAt,
        editedAt = editedAt?.trim()?.takeIf { it.isNotBlank() },
        langs = record.langs.orEmpty(),
        quotedRecordCid = extractQuotedRecordCid(record.embed),
        via = record.via?.trim()?.takeIf { it.isNotBlank() },
        repostedBy = repostedBy,
        isPinned = isPinned,
        replyRootRef = record.reply?.root,
        replyParentAuthorDid = replyParentAuthorDid,
        replyCount = replyCount,
        repostCount = repostCount,
        likeCount = likeCount,
        quoteCount = quoteCount,
        viewerLikeUri = viewer?.like,
        viewerRepostUri = viewer?.repost,
    )
}

private fun extractImages(embed: JsonObject?): List<PostImageUiModel> {
    if (embed == null) return emptyList()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return emptyList()
    val imagesArray =
        when (type) {
            "app.bsky.embed.images#view" -> {
                embed["images"]?.jsonArray
            }

            "app.bsky.embed.recordWithMedia#view" -> {
                val media = embed["media"]?.jsonObject
                if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.images#view") {
                    media["images"]?.jsonArray
                } else {
                    null
                }
            }

            else -> {
                null
            }
        } ?: return emptyList()

    return imagesArray.mapNotNull { element ->
        val obj = element.jsonObject
        val thumb = obj["thumb"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val fullsize = obj["fullsize"]?.jsonPrimitive?.contentOrNull ?: thumb
        val alt = obj["alt"]?.jsonPrimitive?.contentOrNull.orEmpty()
        PostImageUiModel(thumbUrl = thumb, fullsizeUrl = fullsize, alt = alt)
    }
}

private data class VideoEmbedInfo(
    val hasVideo: Boolean = false,
    val thumbUrl: String? = null,
    val playlistUrl: String? = null,
    val aspectRatio: Float? = null,
)

private fun extractVideoInfo(embed: JsonObject?): VideoEmbedInfo {
    if (embed == null) return VideoEmbedInfo()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return VideoEmbedInfo()
    val videoObj =
        when (type) {
            "app.bsky.embed.video#view" -> {
                embed
            }

            "app.bsky.embed.recordWithMedia#view" -> {
                val media = embed["media"]?.jsonObject
                if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.video#view") {
                    media
                } else {
                    null
                }
            }

            else -> {
                null
            }
        } ?: return VideoEmbedInfo()
    val thumb = videoObj["thumbnail"]?.jsonPrimitive?.contentOrNull
    val playlist = videoObj["playlist"]?.jsonPrimitive?.contentOrNull
    val ratioObj = videoObj["aspectRatio"]?.jsonObject
    val w =
        ratioObj
            ?.get("width")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.toFloatOrNull()
    val h =
        ratioObj
            ?.get("height")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.toFloatOrNull()
    val aspectRatio =
        if (w != null && h != null && w > 0f && h > 0f) {
            (w / h).coerceIn(0.5f, 2.2f)
        } else {
            null
        }
    return VideoEmbedInfo(
        hasVideo = true,
        thumbUrl = thumb,
        playlistUrl = playlist,
        aspectRatio = aspectRatio,
    )
}

private fun extractExternalLink(embed: JsonObject?): ExternalLinkUiModel? {
    if (embed == null) return null
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return null
    val externalObj =
        when (type) {
            "app.bsky.embed.external#view" -> {
                embed["external"]?.jsonObject
            }

            "app.bsky.embed.recordWithMedia#view" -> {
                val media = embed["media"]?.jsonObject
                if (media?.get("\$type")?.jsonPrimitive?.contentOrNull == "app.bsky.embed.external#view") {
                    media["external"]?.jsonObject
                } else {
                    null
                }
            }

            else -> {
                null
            }
        } ?: return null

    val uri =
        externalObj["uri"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: return null
    val title = externalObj["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val description = externalObj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val thumbUrl = externalObj["thumb"]?.jsonPrimitive?.contentOrNull
    val domain = runCatching { URI(uri).host?.removePrefix("www.") }.getOrNull().orEmpty().ifBlank { uri }
    val associatedRefs = externalObj["associatedRefs"]?.jsonArray
    val standardSiteKind = extractStandardSiteKind(associatedRefs)
    val standardSiteSubjectUri = extractStandardSiteSubjectUri(associatedRefs, standardSiteKind)
    val viewerObj = externalObj["viewer"]?.jsonObject
    val standardSiteLikeUri =
        when (standardSiteKind) {
            StandardSiteKind.PUBLICATION -> viewerObj?.get("subscription")?.jsonPrimitive?.contentOrNull
            StandardSiteKind.DOCUMENT -> viewerObj?.get("like")?.jsonPrimitive?.contentOrNull
            null -> null
        }
    val standardSiteLikeCount =
        when (standardSiteKind) {
            StandardSiteKind.PUBLICATION -> externalObj["subscriptionCount"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
            StandardSiteKind.DOCUMENT -> externalObj["likeCount"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
            null -> 0
        }

    return ExternalLinkUiModel(
        uri = uri,
        title = title.ifBlank { domain },
        description = description,
        thumbUrl = thumbUrl,
        domain = domain,
        standardSiteKind = standardSiteKind,
        standardSiteSubjectUri = standardSiteSubjectUri,
        standardSiteLikeUri = standardSiteLikeUri,
        standardSiteLikeCount = standardSiteLikeCount,
    )
}

internal fun extractStandardSiteKind(associatedRefs: kotlinx.serialization.json.JsonArray?): StandardSiteKind? {
    if (associatedRefs == null || associatedRefs.isEmpty()) return null
    val collections =
        associatedRefs.mapNotNull { element ->
            val refUri =
                runCatching { element.jsonObject["uri"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                    ?: return@mapNotNull null
            AtUri.parse(refUri)?.collection
        }
    if (collections.none { it.startsWith("site.standard.") }) return null
    val isPublicationOnly =
        collections.any { it == "site.standard.publication" } &&
            collections.none { it == "site.standard.document" }
    return if (isPublicationOnly) StandardSiteKind.PUBLICATION else StandardSiteKind.DOCUMENT
}

internal fun extractStandardSiteSubjectUri(
    associatedRefs: kotlinx.serialization.json.JsonArray?,
    kind: StandardSiteKind?,
): String? {
    if (associatedRefs == null || kind == null) return null
    val targetCollection =
        if (kind == StandardSiteKind.PUBLICATION) {
            "site.standard.publication"
        } else {
            "site.standard.document"
        }
    return associatedRefs.firstNotNullOfOrNull { element ->
        val refUri =
            runCatching { element.jsonObject["uri"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                ?: return@firstNotNullOfOrNull null
        if (AtUri.parse(refUri)?.collection == targetCollection) {
            refUri
        } else {
            null
        }
    }
}

private fun extractQuotedRecordCid(embed: JsonObject?): String? {
    if (embed == null) return null
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return null
    val recordRef =
        when (type) {
            "app.bsky.embed.record" -> {
                embed["record"]?.jsonObject
            }

            "app.bsky.embed.recordWithMedia" -> {
                val recordObj = embed["record"]?.jsonObject
                recordObj?.get("record")?.jsonObject ?: recordObj
            }

            else -> {
                null
            }
        } ?: return null
    return recordRef["cid"]
        ?.jsonPrimitive
        ?.contentOrNull
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
}

private data class QuotedEmbedResult(
    val post: QuotedPostUiModel? = null,
    val unavailableReason: QuotedUnavailableReason? = null,
    val collection: QuotedCollectionUiModel? = null,
)

private fun extractQuotedEmbed(embed: JsonObject?): QuotedEmbedResult {
    if (embed == null) return QuotedEmbedResult()
    val type = embed["\$type"]?.jsonPrimitive?.contentOrNull ?: return QuotedEmbedResult()
    val viewRecord =
        when (type) {
            "app.bsky.embed.record#view" -> embed["record"]?.jsonObject
            "app.bsky.embed.recordWithMedia#view" -> embed["record"]?.jsonObject?.get("record")?.jsonObject
            else -> null
        } ?: return QuotedEmbedResult()

    val recordType = viewRecord["\$type"]?.jsonPrimitive?.contentOrNull
    return when (recordType) {
        "app.bsky.embed.record#viewRecord" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull ?: return QuotedEmbedResult()
            val author = viewRecord["author"]?.jsonObject ?: return QuotedEmbedResult()
            val handle = author["handle"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val displayName = author["displayName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: handle
            val avatarUrl = author["avatar"]?.jsonPrimitive?.contentOrNull
            val valueText =
                viewRecord["value"]
                    ?.jsonObject
                    ?.get("text")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            val quotedImages =
                viewRecord["embeds"]
                    ?.jsonArray
                    ?.flatMap { extractImages(it.jsonObject) }
                    .orEmpty()
            QuotedEmbedResult(
                post =
                    QuotedPostUiModel(
                        uri = uri,
                        cid = viewRecord["cid"]?.jsonPrimitive?.contentOrNull,
                        authorDisplayName = displayName,
                        authorHandle = handle,
                        authorAvatarUrl = avatarUrl,
                        text = valueText,
                        editedAt = viewRecord["editedAt"]?.jsonPrimitive?.contentOrNull,
                        images = quotedImages,
                    ),
            )
        }

        "app.bsky.embed.record#viewNotFound" -> {
            QuotedEmbedResult(
                unavailableReason = QuotedUnavailableReason.NOT_FOUND,
            )
        }

        "app.bsky.embed.record#viewBlocked" -> {
            QuotedEmbedResult(
                unavailableReason = QuotedUnavailableReason.BLOCKED,
            )
        }

        "app.bsky.embed.record#viewDetached" -> {
            QuotedEmbedResult(
                unavailableReason = QuotedUnavailableReason.DETACHED,
            )
        }

        "app.bsky.feed.defs#generatorView" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val title = viewRecord["displayName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val creatorHandle =
                viewRecord["creator"]
                    ?.jsonObject
                    ?.get("handle")
                    ?.jsonPrimitive
                    ?.contentOrNull
            val description = viewRecord["description"]?.jsonPrimitive?.contentOrNull
            val avatar = viewRecord["avatar"]?.jsonPrimitive?.contentOrNull
            QuotedEmbedResult(
                collection =
                    QuotedCollectionUiModel(
                        uri = uri,
                        title = title,
                        subtitle = creatorHandle?.let { "@$it" },
                        description = description,
                        avatarUrl = avatar,
                        type = QuotedCollectionType.FEED,
                    ),
            )
        }

        "app.bsky.graph.defs#listView" -> {
            val uri = viewRecord["uri"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val title = viewRecord["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val creatorHandle =
                viewRecord["creator"]
                    ?.jsonObject
                    ?.get("handle")
                    ?.jsonPrimitive
                    ?.contentOrNull
            val description = viewRecord["description"]?.jsonPrimitive?.contentOrNull
            val avatar = viewRecord["avatar"]?.jsonPrimitive?.contentOrNull
            QuotedEmbedResult(
                collection =
                    QuotedCollectionUiModel(
                        uri = uri,
                        title = title,
                        subtitle = creatorHandle?.let { "@$it" },
                        description = description,
                        avatarUrl = avatar,
                        type = QuotedCollectionType.LIST,
                    ),
            )
        }

        "app.bsky.graph.defs#starterPackViewBasic" -> {
            val recordObj = viewRecord["record"]?.jsonObject
            val title =
                recordObj
                    ?.get("name")
                    ?.jsonPrimitive
                    ?.contentOrNull
                    .orEmpty()
            val description = recordObj?.get("description")?.jsonPrimitive?.contentOrNull
            val creatorHandle =
                viewRecord["creator"]
                    ?.jsonObject
                    ?.get("handle")
                    ?.jsonPrimitive
                    ?.contentOrNull
            QuotedEmbedResult(
                collection =
                    QuotedCollectionUiModel(
                        title = title,
                        subtitle = creatorHandle?.let { "@$it" },
                        description = description,
                        avatarUrl = null,
                        type = QuotedCollectionType.STARTER_PACK,
                    ),
            )
        }

        else -> {
            QuotedEmbedResult()
        }
    }
}

internal fun formatRelativeTime(isoTimestamp: String): UiText {
    if (isoTimestamp.isBlank()) return UiText.Dynamic("")
    return runCatching {
        val created = Instant.parse(isoTimestamp)
        val duration = Duration.between(created, Instant.now())
        val minutes = duration.toMinutes()
        when {
            minutes < 1 -> UiText.Resource(R.string.time_now)
            minutes < 60 -> UiText.Resource(R.string.time_minutes, minutes)
            minutes < 60 * 24 -> UiText.Resource(R.string.time_hours, duration.toHours())
            else -> UiText.Resource(R.string.time_days, duration.toDays())
        }
    }.getOrDefault(UiText.Dynamic(""))
}
