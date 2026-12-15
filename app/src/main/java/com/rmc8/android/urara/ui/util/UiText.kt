package com.rmc8.android.urara.ui.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.AtProtoErrorReason
import com.rmc8.android.urara.data.remote.AtProtoException

@Immutable
sealed interface UiText {
    @Immutable
    data class Dynamic(val value: String) : UiText

    @Immutable
    data class Resource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> if (args.isEmpty()) {
        stringResource(resId)
    } else {
        stringResource(resId, *args.toTypedArray())
    }
}

fun UiText.asString(context: Context): String = when (this) {
    is UiText.Dynamic -> value
    is UiText.Resource -> if (args.isEmpty()) {
        context.getString(resId)
    } else {
        context.getString(resId, *args.toTypedArray())
    }
}

fun Throwable.toUiText(@StringRes fallbackResId: Int): UiText = when (this) {
    is AtProtoException -> when (reason) {
        AtProtoErrorReason.NO_SESSION -> UiText.Resource(R.string.error_no_session)
        AtProtoErrorReason.SESSION_EXPIRED -> UiText.Resource(R.string.error_session_expired)
        AtProtoErrorReason.HTTP_ERROR -> statusCode?.let {
            UiText.Resource(R.string.error_http_status, it)
        } ?: UiText.Resource(fallbackResId)
        null -> message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
            ?: UiText.Resource(fallbackResId)
    }
    else -> message?.takeIf { it.isNotBlank() }?.let { UiText.Dynamic(it) }
        ?: UiText.Resource(fallbackResId)
}
