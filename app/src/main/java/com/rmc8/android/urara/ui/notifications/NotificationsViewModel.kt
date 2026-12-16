package com.rmc8.android.urara.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.NotificationItem
import com.rmc8.android.urara.ui.timeline.formatRelativeTime
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class NotificationActorUi(
    val did: String,
    val displayName: String,
    val handle: String,
    val avatarUrl: String?,
)

data class NotificationUiModel(
    val uri: String,
    val authorDid: String,
    val authorDisplayName: String,
    val authorHandle: String,
    val authorAvatarUrl: String?,
    val reason: String,
    val targetPostUri: String?,
    val previewText: String?,
    val relativeTime: UiText,
    val isRead: Boolean,
)

data class GroupedNotificationUiModel(
    val id: String,
    val reason: String,
    val actors: List<NotificationActorUi>,
    val targetPostUri: String?,
    val previewText: String?,
    val relativeTime: UiText,
    val isRead: Boolean,
)

data class NotificationsUiState(
    val notifications: List<NotificationUiModel> = emptyList(),
    val groupedNotifications: List<GroupedNotificationUiModel> = emptyList(),
    val mentions: List<NotificationUiModel> = emptyList(),
    val unreadCount: Int = 0,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val cursor: String? = null,
    val isMentionsLoading: Boolean = false,
    val isMentionsLoadingMore: Boolean = false,
    val mentionsCursor: String? = null,
    val hasLoadedMentions: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class NotificationsViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(NotificationsUiState())
        val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

        init {
            refreshUnreadCount()
        }

        fun refreshUnreadCount() {
            viewModelScope.launch {
                // Count unread notifications from the same (mute/block-filtered) list the
                // notifications screen shows, so the tab badge matches the visible list.
                val count =
                    runCatching {
                        atProtoClient
                            .listNotifications(limit = 100)
                            .notifications
                            .count { !it.isRead }
                    }.getOrElse {
                        runCatching { atProtoClient.getUnreadNotificationCount() }
                            .getOrDefault(_uiState.value.unreadCount)
                    }
                _uiState.update { it.copy(unreadCount = count) }
            }
        }

        fun resetForAccountChange() {
            _uiState.value = NotificationsUiState()
            refreshUnreadCount()
        }

        fun loadInitial() {
            viewModelScope.launch {
                _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
                fetchNotifications(cursor = null, append = false, markSeen = true)
            }
        }

        fun refresh() {
            if (_uiState.value.isRefreshing) return
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
                fetchNotifications(cursor = null, append = false, markSeen = true)
                if (_uiState.value.hasLoadedMentions) {
                    fetchMentions(cursor = null, append = false)
                }
            }
        }

        fun loadMentionsIfNeeded() {
            val state = _uiState.value
            if (state.hasLoadedMentions || state.isMentionsLoading) return
            viewModelScope.launch {
                _uiState.update { it.copy(isMentionsLoading = true, errorMessage = null) }
                fetchMentions(cursor = null, append = false)
            }
        }

        fun loadMoreMentions() {
            val state = _uiState.value
            val nextCursor = state.mentionsCursor ?: return
            if (state.isMentionsLoadingMore || state.isMentionsLoading || state.isRefreshing) return

            viewModelScope.launch {
                _uiState.update { it.copy(isMentionsLoadingMore = true) }
                fetchMentions(cursor = nextCursor, append = true)
            }
        }

        fun loadMore() {
            val state = _uiState.value
            val nextCursor = state.cursor ?: return
            if (state.isLoadingMore || state.isInitialLoading || state.isRefreshing) return

            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                fetchNotifications(cursor = nextCursor, append = true, markSeen = false)
            }
        }

        private suspend fun fetchNotifications(
            cursor: String?,
            append: Boolean,
            markSeen: Boolean,
        ) {
            runCatching {
                atProtoClient.listNotifications(cursor = cursor)
            }.onSuccess { response ->
                val mapped = response.notifications.map { it.toUiModel() }
                _uiState.update { current ->
                    val existing =
                        current.notifications
                            .asSequence()
                            .map { it.uri }
                            .toHashSet()
                    val combined =
                        if (append) {
                            current.notifications + mapped.filter { it.uri !in existing }
                        } else {
                            mapped
                        }
                    current.copy(
                        notifications = combined,
                        groupedNotifications = groupNotifications(combined),
                        cursor = response.cursor,
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
                if (markSeen) {
                    runCatching { atProtoClient.updateNotificationsSeen() }
                        .onSuccess {
                            _uiState.update { it.copy(unreadCount = 0) }
                        }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_notifications_load),
                    )
                }
            }
        }

        private suspend fun fetchMentions(
            cursor: String?,
            append: Boolean,
        ) {
            runCatching {
                atProtoClient.listNotifications(
                    cursor = cursor,
                    reasons = listOf("mention", "reply", "quote"),
                )
            }.onSuccess { response ->
                val mapped = response.notifications.map { it.toUiModel() }
                _uiState.update { current ->
                    val existing =
                        current.mentions
                            .asSequence()
                            .map { it.uri }
                            .toHashSet()
                    val combined =
                        if (append) {
                            current.mentions + mapped.filter { it.uri !in existing }
                        } else {
                            mapped
                        }
                    current.copy(
                        mentions = combined,
                        mentionsCursor = response.cursor,
                        isMentionsLoading = false,
                        isMentionsLoadingMore = false,
                        hasLoadedMentions = true,
                        errorMessage = null,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isMentionsLoading = false,
                        isMentionsLoadingMore = false,
                        errorMessage = error.toUiText(R.string.error_notifications_load),
                    )
                }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }
    }

private fun NotificationItem.toUiModel(): NotificationUiModel {
    val normalizedReason =
        when (reason) {
            "like-via-repost" -> "like"
            "repost-via-repost" -> "repost"
            else -> reason
        }
    val targetPostUri =
        when (normalizedReason) {
            "reply", "mention", "quote" -> uri
            "like", "repost" -> reasonSubject
            else -> null
        }
    val preview =
        record
            ?.get("text")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() }
    return NotificationUiModel(
        uri = uri,
        authorDid = author.did,
        authorDisplayName = author.displayName?.takeIf { it.isNotBlank() } ?: author.handle,
        authorHandle = author.handle,
        authorAvatarUrl = author.avatar,
        reason = normalizedReason,
        targetPostUri = targetPostUri,
        previewText = preview,
        relativeTime = formatRelativeTime(indexedAt),
        isRead = isRead,
    )
}

internal fun groupNotifications(items: List<NotificationUiModel>): List<GroupedNotificationUiModel> {
    if (items.isEmpty()) return emptyList()
    val groups = LinkedHashMap<String, MutableList<NotificationUiModel>>()
    items.forEach { item ->
        val key =
            when (item.reason) {
                "like", "repost" -> {
                    if (!item.targetPostUri.isNullOrBlank()) {
                        "${item.reason}|${item.targetPostUri}"
                    } else {
                        "item|${item.uri}"
                    }
                }

                "follow" -> {
                    "follow"
                }

                else -> {
                    "item|${item.uri}"
                }
            }
        groups.getOrPut(key) { mutableListOf() }.add(item)
    }
    return groups.entries.map { (key, entries) ->
        val first = entries.first()
        val distinctActors =
            entries
                .distinctBy { it.authorDid }
                .map {
                    NotificationActorUi(
                        did = it.authorDid,
                        displayName = it.authorDisplayName,
                        handle = it.authorHandle,
                        avatarUrl = it.authorAvatarUrl,
                    )
                }
        GroupedNotificationUiModel(
            id = key,
            reason = first.reason,
            actors = distinctActors,
            targetPostUri = first.targetPostUri,
            previewText = first.previewText,
            relativeTime = first.relativeTime,
            isRead = entries.all { it.isRead },
        )
    }
}
