package com.rmc8.android.urara.ui.thread

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.toUiModel
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class PostThreadUiState(
    val parents: List<PostUiModel> = emptyList(),
    val focusPost: PostUiModel? = null,
    val replies: List<PostUiModel> = emptyList(),
    val currentUserDid: String? = null,
    val isLoading: Boolean = true,
    val isSendingReply: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class PostThreadViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val atProtoClient: AtProtoClient,
    private val sessionStore: SessionStore,
    private val json: Json,
) : ViewModel() {

    private val postUri: String = checkNotNull(savedStateHandle.get<String>("postUri"))

    private val _uiState = MutableStateFlow(PostThreadUiState())
    val uiState: StateFlow<PostThreadUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val session = sessionStore.getSession()
            _uiState.update { it.copy(currentUserDid = session?.did) }
        }
        loadThread()
    }

    fun loadThread() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                atProtoClient.getPostThread(postUri)
            }.onSuccess { response ->
                val parsed = parseThread(response.thread, json)
                if (parsed == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = UiText.Resource(R.string.error_thread_unavailable),
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            parents = parsed.parents,
                            focusPost = parsed.focusPost,
                            replies = parsed.replies,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.toUiText(R.string.error_thread_load),
                    )
                }
            }
        }
    }

    fun sendReply(text: String, onSuccess: () -> Unit) {
        val focus = _uiState.value.focusPost ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val replyRef = ReplyRef(
            root = focus.replyRootRef ?: StrongRef(uri = focus.uri, cid = focus.cid),
            parent = StrongRef(uri = focus.uri, cid = focus.cid),
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingReply = true, errorMessage = null) }
            runCatching {
                val facets = RichTextFacetBuilder.buildFacets(trimmed) { handle ->
                    atProtoClient.resolveHandle(handle)
                }
                atProtoClient.createPost(text = trimmed, facets = facets, reply = replyRef)
            }.onSuccess {
                _uiState.update { it.copy(isSendingReply = false) }
                onSuccess()
                loadThread()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSendingReply = false,
                        errorMessage = error.toUiText(R.string.error_reply_send),
                    )
                }
            }
        }
    }

    fun toggleLike(post: PostUiModel) {
        val currentLikeUri = post.viewerLikeUri
        val isCurrentlyLiked = currentLikeUri != null

        updatePost(post.uri) { target ->
            target.copy(
                viewerLikeUri = if (isCurrentlyLiked) null else "pending",
                likeCount = (target.likeCount + if (isCurrentlyLiked) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyLiked) {
                    atProtoClient.unlikePost(currentLikeUri)
                    null
                } else {
                    atProtoClient.likePost(post.uri, post.cid).uri
                }
            }.onSuccess { newLikeUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newLikeUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = currentLikeUri, likeCount = post.likeCount)
                }
            }
        }
    }

    fun toggleRepost(post: PostUiModel) {
        val currentRepostUri = post.viewerRepostUri
        val isCurrentlyReposted = currentRepostUri != null

        updatePost(post.uri) { target ->
            target.copy(
                viewerRepostUri = if (isCurrentlyReposted) null else "pending",
                repostCount = (target.repostCount + if (isCurrentlyReposted) -1 else 1).coerceAtLeast(0),
            )
        }

        viewModelScope.launch {
            runCatching {
                if (isCurrentlyReposted) {
                    atProtoClient.unrepost(currentRepostUri)
                    null
                } else {
                    atProtoClient.repost(post.uri, post.cid).uri
                }
            }.onSuccess { newRepostUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newRepostUri) }
            }.onFailure {
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = currentRepostUri, repostCount = post.repostCount)
                }
            }
        }
    }

    fun deletePost(targetUri: String, onFocusDeleted: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                atProtoClient.deletePost(targetUri)
            }.onSuccess {
                if (_uiState.value.focusPost?.uri == targetUri) {
                    onFocusDeleted()
                } else {
                    _uiState.update { state ->
                        state.copy(
                            parents = state.parents.filterNot { it.uri == targetUri },
                            replies = state.replies.filterNot { it.uri == targetUri },
                        )
                    }
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.toUiText(R.string.error_post_delete))
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun updatePost(uri: String, transform: (PostUiModel) -> PostUiModel) {
        _uiState.update { state ->
            state.copy(
                parents = state.parents.map { if (it.uri == uri) transform(it) else it },
                focusPost = state.focusPost?.let { if (it.uri == uri) transform(it) else it },
                replies = state.replies.map { if (it.uri == uri) transform(it) else it },
            )
        }
    }
}

internal data class ParsedThread(
    val parents: List<PostUiModel>,
    val focusPost: PostUiModel,
    val replies: List<PostUiModel>,
)

internal fun parseThread(thread: JsonObject, json: Json): ParsedThread? {
    if (thread["\$type"]?.jsonPrimitive?.contentOrNull != "app.bsky.feed.defs#threadViewPost") {
        return null
    }
    val focusPostObj = thread["post"]?.jsonObject ?: return null
    val focusPost = json.decodeFromJsonElement<PostView>(focusPostObj).toUiModel()

    val parentsList = mutableListOf<PostUiModel>()
    var parentObj = thread["parent"]?.jsonObject
    while (parentObj != null) {
        if (parentObj["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.feed.defs#threadViewPost") {
            val postObj = parentObj["post"]?.jsonObject
            if (postObj != null) {
                parentsList.add(json.decodeFromJsonElement<PostView>(postObj).toUiModel())
            }
            parentObj = parentObj["parent"]?.jsonObject
        } else {
            parentObj = null
        }
    }

    val repliesList = thread["replies"]?.jsonArray
        ?.mapNotNull { elem ->
            val obj = elem.jsonObject
            if (obj["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.feed.defs#threadViewPost") {
                obj["post"]?.jsonObject?.let { postObj ->
                    json.decodeFromJsonElement<PostView>(postObj).toUiModel()
                }
            } else {
                null
            }
        }
        .orEmpty()

    return ParsedThread(
        parents = parentsList.asReversed(),
        focusPost = focusPost,
        replies = repliesList,
    )
}
