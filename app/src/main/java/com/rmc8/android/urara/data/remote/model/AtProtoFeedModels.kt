package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class TimelineResponse(
    val feed: List<FeedViewPost> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class FeedViewPost(
    val post: PostView,
    val reason: JsonObject? = null,
)

@Serializable
data class PostView(
    val uri: String,
    val cid: String,
    val author: AuthorProfile,
    val record: PostRecord,
    val embed: JsonObject? = null,
    val replyCount: Int = 0,
    val repostCount: Int = 0,
    val likeCount: Int = 0,
    val quoteCount: Int = 0,
    val indexedAt: String = "",
    val editedAt: String? = null,
    val viewer: ViewerState? = null,
)

@Serializable
data class PostRecord(
    val text: String = "",
    val createdAt: String = "",
    val facets: List<Facet> = emptyList(),
    val reply: ReplyRef? = null,
    val via: String? = null,
    val langs: List<String>? = null,
    val embed: JsonObject? = null,
    val labels: JsonObject? = null,
)

@Serializable
data class GetPostVersionsResponse(
    val versions: List<PostView> = emptyList(),
)

@Serializable
data class GetPostsResponse(
    val posts: List<PostView> = emptyList(),
)

@Serializable
data class ReplyRef(
    val root: StrongRef,
    val parent: StrongRef,
)

@Serializable
data class PostThreadResponse(
    val thread: JsonObject,
)

@Serializable
data class Facet(
    val index: ByteSlice,
    val features: List<JsonObject> = emptyList(),
)

@Serializable
data class ByteSlice(
    val byteStart: Int,
    val byteEnd: Int,
)

@Serializable
data class ViewerState(
    val like: String? = null,
    val repost: String? = null,
)

@Serializable
data class StrongRef(
    val uri: String,
    val cid: String,
)

@Serializable
data class GeneratorView(
    val uri: String,
    val cid: String = "",
    val did: String = "",
    val creator: AuthorProfile? = null,
    val displayName: String = "",
    val description: String? = null,
    val avatar: String? = null,
    val likeCount: Int? = null,
)

@Serializable
data class GetFeedGeneratorsResponse(
    val feeds: List<GeneratorView> = emptyList(),
)

@Serializable
data class GetPopularFeedGeneratorsResponse(
    val feeds: List<GeneratorView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class SavedFeedPrefItem(
    val id: String,
    val type: String,
    val value: String,
    val pinned: Boolean = false,
)

@Serializable
data class SearchPostsResponse(
    val posts: List<PostView> = emptyList(),
    val cursor: String? = null,
)
