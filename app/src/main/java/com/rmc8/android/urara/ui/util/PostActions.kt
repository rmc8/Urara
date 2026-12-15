package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.ui.timeline.PostUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Shared optimistic like/repost/delete behavior for ViewModels that display
 * posts. Callers supply how their state stores the post and how failures are
 * surfaced, while this object owns the network calls and rollback semantics.
 */
internal object PostActions {
    fun toggleLike(
        post: PostUiModel,
        client: AtProtoClient,
        scope: CoroutineScope,
        updatePost: (String, (PostUiModel) -> PostUiModel) -> Unit,
        onError: (Throwable) -> Unit = {},
    ) {
        val currentLikeUri = post.viewerLikeUri
        val liked = currentLikeUri != null
        updatePost(post.uri) { target ->
            target.copy(
                viewerLikeUri = if (liked) null else "pending",
                likeCount = (target.likeCount + if (liked) -1 else 1).coerceAtLeast(0),
            )
        }
        scope.launch {
            runCatching {
                if (currentLikeUri != null) {
                    client.unlikePost(currentLikeUri)
                    null
                } else {
                    client.likePost(post.uri, post.cid).uri
                }
            }.onSuccess { newLikeUri ->
                updatePost(post.uri) { it.copy(viewerLikeUri = newLikeUri) }
            }.onFailure { error ->
                updatePost(post.uri) {
                    it.copy(viewerLikeUri = currentLikeUri, likeCount = post.likeCount)
                }
                onError(error)
            }
        }
    }

    fun toggleRepost(
        post: PostUiModel,
        client: AtProtoClient,
        scope: CoroutineScope,
        updatePost: (String, (PostUiModel) -> PostUiModel) -> Unit,
        onError: (Throwable) -> Unit = {},
    ) {
        val currentRepostUri = post.viewerRepostUri
        val reposted = currentRepostUri != null
        updatePost(post.uri) { target ->
            target.copy(
                viewerRepostUri = if (reposted) null else "pending",
                repostCount = (target.repostCount + if (reposted) -1 else 1).coerceAtLeast(0),
            )
        }
        scope.launch {
            runCatching {
                if (currentRepostUri != null) {
                    client.unrepost(currentRepostUri)
                    null
                } else {
                    client.repost(post.uri, post.cid).uri
                }
            }.onSuccess { newRepostUri ->
                updatePost(post.uri) { it.copy(viewerRepostUri = newRepostUri) }
            }.onFailure { error ->
                updatePost(post.uri) {
                    it.copy(viewerRepostUri = currentRepostUri, repostCount = post.repostCount)
                }
                onError(error)
            }
        }
    }

    fun deletePost(
        postUri: String,
        client: AtProtoClient,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        scope.launch {
            runCatching {
                client.deletePost(postUri)
            }.onSuccess {
                onSuccess()
            }.onFailure { error ->
                onError(error)
            }
        }
    }
}

internal fun List<PostUiModel>.replacePost(
    uri: String,
    transform: (PostUiModel) -> PostUiModel,
): List<PostUiModel> = map { if (it.uri == uri) transform(it) else it }
