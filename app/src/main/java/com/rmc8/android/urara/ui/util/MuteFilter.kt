package com.rmc8.android.urara.ui.util

import com.rmc8.android.urara.data.local.LocalMuteRule
import com.rmc8.android.urara.data.local.LocalMuteStore
import com.rmc8.android.urara.data.remote.model.MutedWord
import java.time.Instant

/**
 * Shared post visibility filter for locally stored mute rules and server muted words.
 */
data class MuteFilter(
    val localRules: List<LocalMuteRule> = emptyList(),
    val serverWords: List<MutedWord> = emptyList(),
) {
    val isEmpty: Boolean
        get() = localRules.isEmpty() && serverWords.isEmpty()

    fun matches(text: String): Boolean {
        if (text.isEmpty() || isEmpty) return false
        if (LocalMuteStore.matches(text, localRules)) return true
        return serverWords.any { it.matches(text) }
    }

    companion object {
        fun activeServerWords(
            words: List<MutedWord>,
            now: Instant = Instant.now(),
        ): List<MutedWord> =
            words.filter { word ->
                val expires = word.expiresAt
                word.value.isNotBlank() &&
                    (
                        expires == null ||
                            runCatching { Instant.parse(expires).isAfter(now) }.getOrDefault(true)
                    )
            }
    }
}

private fun MutedWord.matches(text: String): Boolean {
    if (value.isBlank()) return false
    // List-scoped muted words are not evaluated by this client-side filter.
    if (actorTarget != null && actorTarget != "all") return false
    return text.contains(value, ignoreCase = true)
}
