package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class CreateRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String? = null,
    val record: JsonObject,
)

@Serializable
data class CreateRecordResponse(
    val uri: String,
    val cid: String,
)

@Serializable
data class GetRecordResponse(
    val uri: String,
    val cid: String? = null,
    val value: JsonObject,
)

@Serializable
data class PutRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String,
    val record: JsonObject,
    val swapRecord: String? = null,
)

@Serializable
data class DeleteRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String,
)

@Serializable
data class LikeRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.like",
    val subject: StrongRef,
    val createdAt: String,
)

@Serializable
data class RepostRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.repost",
    val subject: StrongRef,
    val createdAt: String,
)

@Serializable
data class FollowRecord(
    @SerialName($$"$type") val type: String = "app.bsky.graph.follow",
    val subject: String,
    val createdAt: String,
)

@Serializable
data class BlockRecord(
    @SerialName($$"$type") val type: String = "app.bsky.graph.block",
    val subject: String,
    val createdAt: String,
)

@Serializable
data class MuteActorRequest(
    val actor: String,
)

@Serializable
data class NewPostRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.post",
    val text: String,
    val createdAt: String,
    val facets: List<Facet>? = null,
    val reply: ReplyRef? = null,
    val embed: JsonObject? = null,
    val langs: List<String>? = null,
    val via: String = "Urara (Android)",
)

enum class ReplyRestriction {
    EVERYONE,
    FOLLOWING,
    FOLLOWERS,
    MENTIONED,
    NOBODY,
}

@Serializable
data class UploadBlobResponse(
    val blob: JsonObject,
)

data class LinkAssociatedRef(
    val uri: String,
    val cid: String,
)

data class PostEditLink(
    val startChar: Int,
    val endChar: Int,
    val uri: String,
)

data class PostEditTarget(
    val cid: String = "",
    val text: String = "",
    val langs: List<String> = emptyList(),
    val imageAlts: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val canLabel: Boolean = false,
    val links: List<PostEditLink> = emptyList(),
)

enum class PostEditFailure {
    CHANGED,
    NOT_CONFIRMED,
    EXPIRED,
    ACCOUNT_TOO_NEW,
    UNCHANGED,
}

class PostEditException(
    val failure: PostEditFailure,
    message: String,
) : Exception(message)

data class LinkPreview(
    val uri: String,
    val title: String,
    val description: String,
    val thumbUrl: String? = null,
    val standardSiteUris: List<String> = emptyList(),
    val associatedRefs: List<LinkAssociatedRef> = emptyList(),
)

@Serializable
data class CreateBookmarkRequest(
    val uri: String,
    val cid: String,
)

@Serializable
data class DeleteBookmarkRequest(
    val uri: String,
)

@Serializable
data class BookmarkViewItem(
    val createdAt: String? = null,
    val item: JsonObject? = null,
)

@Serializable
data class GetBookmarksResponse(
    val bookmarks: List<BookmarkViewItem> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class CreateReportRequest(
    val reasonType: String,
    val reason: String? = null,
    val subject: JsonObject,
)
