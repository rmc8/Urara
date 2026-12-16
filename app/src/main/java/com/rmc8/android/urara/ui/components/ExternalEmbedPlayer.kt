package com.rmc8.android.urara.ui.components

import java.net.URI
import java.net.URLEncoder

internal data class ExternalEmbedPlayer(
    val embedUrl: String,
    val aspectRatio: Float = 16f / 9f,
)

internal fun extractExternalEmbedPlayer(url: String): ExternalEmbedPlayer? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val host =
        uri.host
            ?.lowercase()
            ?.removePrefix("www.")
            ?.removePrefix("m.") ?: return null
    val pathSegments =
        uri.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()

    extractYouTubeVideoId(uri, host, pathSegments)?.let { id ->
        return ExternalEmbedPlayer("https://www.youtube-nocookie.com/embed/$id?autoplay=1&playsinline=1")
    }

    return when (host) {
        "vimeo.com" -> {
            val id = pathSegments.firstOrNull()?.takeIf { it.all(Char::isDigit) } ?: return null
            ExternalEmbedPlayer("https://player.vimeo.com/video/$id?autoplay=1")
        }

        "twitch.tv" -> {
            when {
                pathSegments.firstOrNull() == "videos" && pathSegments.getOrNull(1)?.all(Char::isDigit) == true -> {
                    ExternalEmbedPlayer("https://player.twitch.tv/?video=${pathSegments[1]}&parent=urara.rmc-8.com&autoplay=true")
                }

                pathSegments.size == 1 -> {
                    ExternalEmbedPlayer("https://player.twitch.tv/?channel=${pathSegments[0]}&parent=urara.rmc-8.com&autoplay=true")
                }

                else -> {
                    null
                }
            }
        }

        "open.spotify.com" -> {
            val type = pathSegments.firstOrNull()?.takeIf { it in setOf("track", "album", "playlist", "episode") } ?: return null
            val id = pathSegments.getOrNull(1) ?: return null
            ExternalEmbedPlayer("https://open.spotify.com/embed/$type/$id", aspectRatio = 16f / 9f)
        }

        "music.apple.com" -> {
            if (pathSegments.size >= 3) {
                ExternalEmbedPlayer("https://embed.music.apple.com${uri.path}", aspectRatio = 16f / 9f)
            } else {
                null
            }
        }

        "soundcloud.com" -> {
            if (pathSegments.size >= 2) {
                val encoded = URLEncoder.encode(url, "UTF-8")
                ExternalEmbedPlayer("https://w.soundcloud.com/player/?url=$encoded&auto_play=true", aspectRatio = 16f / 9f)
            } else {
                null
            }
        }

        else -> {
            null
        }
    }
}

internal fun extractYouTubeVideoId(
    uri: URI,
    host: String,
    pathSegments: List<String>,
): String? {
    val rawId =
        when (host) {
            "youtu.be" -> {
                pathSegments.firstOrNull()
            }

            "youtube.com", "music.youtube.com" -> {
                when {
                    pathSegments.firstOrNull() == "watch" -> {
                        uri.query
                            ?.split('&')
                            ?.firstNotNullOfOrNull { param ->
                                val eq = param.indexOf('=')
                                if (eq > 0 && param.substring(0, eq) == "v") param.substring(eq + 1) else null
                            }
                    }

                    pathSegments.firstOrNull() in setOf("shorts", "live", "embed") -> {
                        pathSegments.getOrNull(1)
                    }

                    else -> {
                        null
                    }
                }
            }

            else -> {
                null
            }
        }
    return rawId?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{11}$")) }
}
