package com.rmc8.android.urara.ui.util

import java.net.URI

sealed interface BskyDeepLink {
    data class Profile(
        val actor: String,
    ) : BskyDeepLink

    data class Post(
        val actor: String,
        val rkey: String,
    ) : BskyDeepLink

    data class Feed(
        val actor: String,
        val rkey: String,
    ) : BskyDeepLink

    data class GraphList(
        val actor: String,
        val rkey: String,
    ) : BskyDeepLink

    data class StarterPack(
        val actor: String,
        val rkey: String,
    ) : BskyDeepLink
}

object BskyDeepLinkParser {
    private val RKEY_REGEX = Regex("^[A-Za-z0-9._:~-]{1,512}$")

    fun parse(rawUrl: String?): BskyDeepLink? {
        if (rawUrl.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host != "bsky.app" && host != "www.bsky.app") return null
        val segments =
            uri.path
                ?.trim('/')
                ?.split('/')
                ?.filter { it.isNotBlank() }
                .orEmpty()
        if (segments.isEmpty()) return null

        val link =
            when {
                segments[0] == "profile" && segments.size == 2 -> {
                    BskyDeepLink.Profile(actor = segments[1])
                }

                segments[0] == "profile" && segments.size >= 4 && segments[2] == "post" -> {
                    BskyDeepLink.Post(actor = segments[1], rkey = segments[3])
                }

                segments[0] == "profile" && segments.size >= 4 && segments[2] == "feed" -> {
                    BskyDeepLink.Feed(actor = segments[1], rkey = segments[3])
                }

                segments[0] == "profile" && segments.size >= 4 && segments[2] == "lists" -> {
                    BskyDeepLink.GraphList(actor = segments[1], rkey = segments[3])
                }

                segments[0] == "profile" && segments.size >= 4 && segments[2] == "starter-pack" -> {
                    BskyDeepLink.StarterPack(actor = segments[1], rkey = segments[3])
                }

                segments[0] == "starter-pack" && segments.size >= 3 -> {
                    BskyDeepLink.StarterPack(actor = segments[1], rkey = segments[2])
                }

                else -> {
                    null
                }
            } ?: return null

        return link.takeIf(::isValid)
    }

    private fun isValid(link: BskyDeepLink): Boolean =
        when (link) {
            is BskyDeepLink.Profile -> isValidActor(link.actor)
            is BskyDeepLink.Post -> isValidActor(link.actor) && isValidRkey(link.rkey)
            is BskyDeepLink.Feed -> isValidActor(link.actor) && isValidRkey(link.rkey)
            is BskyDeepLink.GraphList -> isValidActor(link.actor) && isValidRkey(link.rkey)
            is BskyDeepLink.StarterPack -> isValidActor(link.actor) && isValidRkey(link.rkey)
        }

    private fun isValidActor(actor: String): Boolean = actor.length in 1..253 && actor.none { it.isWhitespace() || it == '/' || it == '?' || it == '#' }

    private fun isValidRkey(rkey: String): Boolean = RKEY_REGEX.matches(rkey)
}
