package com.rmc8.android.urara.data.remote

data class AtUri(
    val authority: String,
    val collection: String? = null,
    val rkey: String? = null,
) {
    companion object {
        fun parse(uri: String): AtUri? {
            if (!uri.startsWith("at://")) return null
            val parts = uri.removePrefix("at://").split('/')
            val authority = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: return null
            return AtUri(
                authority = authority,
                collection = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
                rkey = parts.getOrNull(2)?.takeIf { it.isNotBlank() },
            )
        }

        fun rkeyOf(uri: String): String? = parse(uri)?.rkey
    }
}
