package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.GetNotificationPreferencesResponse
import com.rmc8.android.urara.data.remote.model.NotificationPreferencesBody
import com.rmc8.android.urara.data.remote.model.NotificationsResponse
import com.rmc8.android.urara.data.remote.model.PutNotificationPreferencesV2Request
import com.rmc8.android.urara.data.remote.model.UnreadCountResponse
import com.rmc8.android.urara.data.remote.model.UpdateSeenRequest
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import java.time.Instant

internal class AtProtoNotificationApi(
    private val t: AtProtoTransport,
) {
    suspend fun listNotifications(
        cursor: String? = null,
        limit: Int = 30,
        reasons: List<String> = emptyList(),
    ): NotificationsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.listNotifications") {
                applyAuth(t, session)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
                reasons.forEach { reason ->
                    parameter("reasons", reason)
                }
            }
        }

    suspend fun getUnreadNotificationCount(): Int {
        val response: UnreadCountResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.getUnreadCount") {
                    applyAuth(t, session)
                }
            }
        return response.count
    }

    suspend fun updateNotificationsSeen(seenAt: String = Instant.now().toString()) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.notification.updateSeen") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(UpdateSeenRequest(seenAt = seenAt))
            }
        }
    }

    suspend fun getNotificationPreferences(): NotificationPreferencesBody {
        val response: GetNotificationPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.getPreferences") {
                    applyAuth(t, session)
                }
            }
        return response.preferences
    }

    suspend fun updateNotificationPreferences(request: PutNotificationPreferencesV2Request): NotificationPreferencesBody {
        val response: GetNotificationPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.notification.putPreferencesV2") {
                    applyAuth(t, session)
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }
            }
        return response.preferences
    }
}
