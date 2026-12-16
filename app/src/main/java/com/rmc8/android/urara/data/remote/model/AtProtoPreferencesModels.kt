package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class GetPreferencesResponse(
    val preferences: List<JsonObject> = emptyList(),
)

@Serializable
data class PutPreferencesRequest(
    val preferences: List<JsonObject>,
)

@Serializable
data class MutedWord(
    val id: String? = null,
    val value: String = "",
    val targets: List<String> = listOf("content", "tag"),
    val actorTarget: String? = "all",
    val expiresAt: String? = null,
)

@Serializable
data class GetMutesResponse(
    val mutes: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetBlocksResponse(
    val blocks: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

data class ContentModerationPrefs(
    val adultContentEnabled: Boolean = false,
    val labelVisibilities: Map<String, String> =
        mapOf(
            "porn" to "hide",
            "sexual" to "warn",
            "graphic-media" to "warn",
            "nudity" to "warn",
        ),
)

data class FeedViewPrefs(
    val hideReplies: Boolean = false,
    val hideReposts: Boolean = false,
    val hideQuotePosts: Boolean = false,
)

data class ThreadViewPrefs(
    val sort: String = "hotness",
    val prioritizeFollowedUsers: Boolean = true,
)

data class FeedAndThreadPrefs(
    val feedView: FeedViewPrefs = FeedViewPrefs(),
    val threadView: ThreadViewPrefs = ThreadViewPrefs(),
)

@Serializable
data class AppPasswordInfo(
    val name: String,
    val createdAt: String = "",
    val privileged: Boolean = false,
)

@Serializable
data class ListAppPasswordsResponse(
    val passwords: List<AppPasswordInfo> = emptyList(),
)

@Serializable
data class CreateAppPasswordRequest(
    val name: String,
    val privileged: Boolean = false,
)

@Serializable
data class CreateAppPasswordResponse(
    val name: String,
    val password: String,
    val createdAt: String = "",
    val privileged: Boolean = false,
)

@Serializable
data class RevokeAppPasswordRequest(
    val name: String,
)

@Serializable
data class FilterableNotificationPref(
    val include: String = "all",
    val list: Boolean = true,
    val push: Boolean = true,
)

@Serializable
data class NotificationPreferencesBody(
    val follow: FilterableNotificationPref = FilterableNotificationPref(),
    val like: FilterableNotificationPref = FilterableNotificationPref(),
    val mention: FilterableNotificationPref = FilterableNotificationPref(),
    val quote: FilterableNotificationPref = FilterableNotificationPref(),
    val reply: FilterableNotificationPref = FilterableNotificationPref(),
    val repost: FilterableNotificationPref = FilterableNotificationPref(),
)

@Serializable
data class GetNotificationPreferencesResponse(
    val preferences: NotificationPreferencesBody = NotificationPreferencesBody(),
)

@Serializable
data class PutNotificationPreferencesV2Request(
    val follow: FilterableNotificationPref? = null,
    val like: FilterableNotificationPref? = null,
    val mention: FilterableNotificationPref? = null,
    val quote: FilterableNotificationPref? = null,
    val reply: FilterableNotificationPref? = null,
    val repost: FilterableNotificationPref? = null,
)

@Serializable
data class LabelerViewInfo(
    val uri: String,
    val cid: String = "",
    val creator: AuthorProfile? = null,
    val likeCount: Int? = null,
)

@Serializable
data class GetLabelerServicesResponse(
    val views: List<LabelerViewInfo> = emptyList(),
)
