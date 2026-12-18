package com.rmc8.android.urara.ui

import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.PostEditTarget
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.util.UiText

enum class PostEditBlocked {
    EXPIRED,
    ACCOUNT_TOO_NEW,
    CHANGED,
}

data class PostEditUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val post: PostUiModel? = null,
    val target: PostEditTarget? = null,
    val blocked: PostEditBlocked? = null,
    val waitDays: Int = 0,
    val error: UiText? = null,
)

data class PostEditHistoryUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val postUri: String? = null,
    val versions: List<PostUiModel> = emptyList(),
    val error: UiText? = null,
)

data class PostEditOverlay(
    val text: String,
    val cid: String,
    val editedAt: String,
    val langs: List<String>,
    val imageAlts: List<String>? = null,
    val facets: List<Facet>? = null,
)

internal fun PostUiModel.applyEditOverlay(overlay: PostEditOverlay): PostUiModel {
    val updatedImages =
        if (overlay.imageAlts != null && overlay.imageAlts.size == images.size) {
            images.mapIndexed { index, image -> image.copy(alt = overlay.imageAlts[index]) }
        } else {
            images
        }
    return copy(
        text = overlay.text,
        cid = overlay.cid,
        editedAt = overlay.editedAt,
        langs = overlay.langs,
        images = updatedImages,
        facets = overlay.facets ?: facets,
    )
}
