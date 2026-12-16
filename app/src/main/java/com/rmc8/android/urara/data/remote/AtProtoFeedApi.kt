package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.GetFeedGeneratorsResponse
import com.rmc8.android.urara.data.remote.model.GetPopularFeedGeneratorsResponse
import com.rmc8.android.urara.data.remote.model.GetPreferencesResponse
import com.rmc8.android.urara.data.remote.model.GetRecordResponse
import com.rmc8.android.urara.data.remote.model.PostThreadResponse
import com.rmc8.android.urara.data.remote.model.PutPreferencesRequest
import com.rmc8.android.urara.data.remote.model.SavedFeedPrefItem
import com.rmc8.android.urara.data.remote.model.SearchActorsResponse
import com.rmc8.android.urara.data.remote.model.SearchPostsResponse
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal class AtProtoFeedApi(
    private val t: AtProtoTransport,
) {
    suspend fun getListFeed(
        listUri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): TimelineResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getListFeed") {
                applyAuth(t, session)
                parameter("list", listUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun searchPosts(
        query: String,
        cursor: String? = null,
        limit: Int = 30,
        sort: String = "top",
        lang: String? = null,
        author: String? = null,
        domain: String? = null,
        since: String? = null,
        until: String? = null,
    ): SearchPostsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.searchPosts") {
                applyAuth(t, session)
                parameter("q", query)
                parameter("limit", limit)
                parameter("sort", sort)
                if (!lang.isNullOrBlank()) {
                    parameter("lang", lang.trim())
                }
                if (!author.isNullOrBlank()) {
                    parameter("author", author.trim().removePrefix("@"))
                }
                if (!domain.isNullOrBlank()) {
                    parameter("domain", domain.trim())
                }
                if (!since.isNullOrBlank()) {
                    parameter("since", since.trim())
                }
                if (!until.isNullOrBlank()) {
                    parameter("until", until.trim())
                }
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun searchActors(
        query: String,
        cursor: String? = null,
        limit: Int = 30,
    ): SearchActorsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.searchActors") {
                applyAuth(t, session)
                parameter("q", query)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun searchActorsTypeahead(
        query: String,
        limit: Int = 8,
    ): SearchActorsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.searchActorsTypeahead") {
                applyAuth(t, session)
                parameter("q", query)
                parameter("limit", limit)
            }
        }

    suspend fun getTimeline(
        cursor: String? = null,
        limit: Int = 30,
    ): TimelineResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getTimeline") {
                applyAuth(t, session)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getFeed(
        feedUri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): TimelineResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getFeed") {
                applyAuth(t, session)
                parameter("feed", feedUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getSavedFeedUris(pinnedOnly: Boolean = false): List<String> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val pinned = mutableListOf<String>()
        val saved = mutableListOf<String>()

        val v2Pref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPrefV2"
            }
        if (v2Pref != null) {
            val items = v2Pref["items"]?.jsonArray.orEmpty()
            items.forEach { element ->
                val obj = element.jsonObject
                val itemType = obj["type"]?.jsonPrimitive?.contentOrNull
                val value = obj["value"]?.jsonPrimitive?.contentOrNull
                val isPinned = obj["pinned"]?.jsonPrimitive?.booleanOrNull == true
                if (itemType == "feed" && !value.isNullOrBlank()) {
                    if (isPinned) pinned += value else saved += value
                }
            }
        } else {
            val v1Pref =
                response.preferences.firstOrNull {
                    it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPref"
                }
            if (v1Pref != null) {
                v1Pref["pinned"]?.jsonArray.orEmpty().forEach { element ->
                    val uri = element.jsonPrimitive.contentOrNull
                    if (!uri.isNullOrBlank()) pinned += uri
                }
                v1Pref["saved"]?.jsonArray.orEmpty().forEach { element ->
                    val uri = element.jsonPrimitive.contentOrNull
                    if (!uri.isNullOrBlank()) saved += uri
                }
            }
        }
        return if (pinnedOnly) {
            pinned.distinct()
        } else {
            (pinned + saved).distinct()
        }
    }

    suspend fun getFeedGenerators(feedUris: List<String>): List<GeneratorView> {
        if (feedUris.isEmpty()) return emptyList()
        val generatorsByUri = LinkedHashMap<String, GeneratorView>()
        feedUris.chunked(25).forEach { chunk ->
            val response: GetFeedGeneratorsResponse =
                t.executeAuthorized { session ->
                    t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getFeedGenerators") {
                        applyAuth(t, session)
                        chunk.forEach { uri ->
                            parameter("feeds", uri)
                        }
                    }
                }
            response.feeds.forEach { feed ->
                generatorsByUri[feed.uri] = feed
            }
        }
        return feedUris.mapNotNull { generatorsByUri[it] }
    }

    suspend fun getSavedFeedItems(): List<SavedFeedPrefItem> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val v2Pref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPrefV2"
            }
        if (v2Pref != null) {
            return v2Pref["items"]?.jsonArray.orEmpty().mapNotNull { element ->
                val obj = element.jsonObject
                val id =
                    obj["id"]?.jsonPrimitive?.contentOrNull
                        ?: java.util.UUID
                            .randomUUID()
                            .toString()
                val type = obj["type"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val value = obj["value"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val pinned = obj["pinned"]?.jsonPrimitive?.booleanOrNull == true
                SavedFeedPrefItem(id = id, type = type, value = value, pinned = pinned)
            }
        }
        val v1Pref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPref"
            } ?: return emptyList()
        val pinnedSet =
            v1Pref["pinned"]
                ?.jsonArray
                .orEmpty()
                .mapNotNull { it.jsonPrimitive.contentOrNull }
                .toSet()
        val savedList =
            v1Pref["saved"]
                ?.jsonArray
                .orEmpty()
                .mapNotNull { it.jsonPrimitive.contentOrNull }
        val combined = (pinnedSet.toList() + savedList).distinct()
        return combined.map { uri ->
            SavedFeedPrefItem(
                id =
                    java.util.UUID
                        .randomUUID()
                        .toString(),
                type = "feed",
                value = uri,
                pinned = uri in pinnedSet,
            )
        }
    }

    suspend fun overwriteSavedFeedItems(items: List<SavedFeedPrefItem>) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#savedFeedsPrefV2"))
                put(
                    "items",
                    buildJsonArray {
                        items.forEach { item ->
                            add(t.json.encodeToJsonElement(SavedFeedPrefItem.serializer(), item))
                        }
                    },
                )
            }
        val withoutSavedFeedsV2 =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPrefV2"
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutSavedFeedsV2 + newPref))
            }
        }
    }

    suspend fun getPopularFeedGenerators(
        query: String? = null,
        cursor: String? = null,
        limit: Int = 20,
    ): GetPopularFeedGeneratorsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.unspecced.getPopularFeedGenerators") {
                applyAuth(t, session)
                parameter("limit", limit)
                if (!query.isNullOrBlank()) {
                    parameter("query", query.trim())
                }
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getPostThread(
        uri: String,
        depth: Int = 6,
        parentHeight: Int = 10,
    ): PostThreadResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getPostThread") {
                applyAuth(t, session)
                parameter("uri", uri)
                parameter("depth", depth)
                parameter("parentHeight", parentHeight)
            }
        }

    suspend fun getThreadgateRecord(postUri: String): JsonObject? {
        val parts = postUri.removePrefix("at://").split("/")
        if (parts.size < 3) return null
        val repo = parts[0]
        val rkey = parts.last()
        return runCatching {
            t
                .executeAuthorized<GetRecordResponse> { session ->
                    t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.getRecord") {
                        applyAuth(t, session)
                        parameter("repo", repo)
                        parameter("collection", "app.bsky.feed.threadgate")
                        parameter("rkey", rkey)
                    }
                }.value
        }.getOrNull()
    }
}
