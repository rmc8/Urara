package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class NotificationsResponse(
    val notifications: List<NotificationItem> = emptyList(),
    val cursor: String? = null,
    val seenAt: String? = null,
)

@Serializable
data class NotificationItem(
    val uri: String,
    val cid: String = "",
    val author: AuthorProfile,
    val reason: String = "",
    val reasonSubject: String? = null,
    val record: JsonObject? = null,
    val isRead: Boolean = false,
    val indexedAt: String = "",
)

@Serializable
data class UnreadCountResponse(
    val count: Int = 0,
)

@Serializable
data class UpdateSeenRequest(
    val seenAt: String,
)
