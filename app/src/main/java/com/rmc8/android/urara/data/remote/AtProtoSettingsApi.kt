package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.AppPasswordInfo
import com.rmc8.android.urara.data.remote.model.BlockRecord
import com.rmc8.android.urara.data.remote.model.ContentModerationPrefs
import com.rmc8.android.urara.data.remote.model.CreateAppPasswordRequest
import com.rmc8.android.urara.data.remote.model.CreateAppPasswordResponse
import com.rmc8.android.urara.data.remote.model.CreateRecordRequest
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.FeedAndThreadPrefs
import com.rmc8.android.urara.data.remote.model.FeedViewPrefs
import com.rmc8.android.urara.data.remote.model.GetBlocksResponse
import com.rmc8.android.urara.data.remote.model.GetLabelerServicesResponse
import com.rmc8.android.urara.data.remote.model.GetMutesResponse
import com.rmc8.android.urara.data.remote.model.GetPreferencesResponse
import com.rmc8.android.urara.data.remote.model.LabelerViewInfo
import com.rmc8.android.urara.data.remote.model.ListAppPasswordsResponse
import com.rmc8.android.urara.data.remote.model.MuteActorRequest
import com.rmc8.android.urara.data.remote.model.MutedWord
import com.rmc8.android.urara.data.remote.model.PutPreferencesRequest
import com.rmc8.android.urara.data.remote.model.RevokeAppPasswordRequest
import com.rmc8.android.urara.data.remote.model.ThreadViewPrefs
import io.ktor.client.call.body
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
import java.time.Instant

internal class AtProtoSettingsApi(
    private val t: AtProtoTransport,
) {
    suspend fun muteActor(actor: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.muteActor") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(MuteActorRequest(actor = actor))
            }
        }
    }

    suspend fun unmuteActor(actor: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.unmuteActor") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(MuteActorRequest(actor = actor))
            }
        }
    }

    suspend fun muteThread(rootUri: String) {
        val body = buildJsonObject { put("root", JsonPrimitive(rootUri)) }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.muteThread") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun unmuteThread(rootUri: String) {
        val body = buildJsonObject { put("root", JsonPrimitive(rootUri)) }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.unmuteThread") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun getHiddenPosts(): Set<String> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        return extractHiddenPosts(response.preferences)
    }

    suspend fun hidePost(postUri: String): Set<String> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val updated = (extractHiddenPosts(response.preferences) + postUri).toList()
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#hiddenPostsPref"))
                put(
                    "items",
                    buildJsonArray {
                        updated.forEach { add(JsonPrimitive(it)) }
                    },
                )
            }
        val withoutHidden =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#hiddenPostsPref"
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutHidden + newPref))
            }
        }
        return updated.toSet()
    }

    suspend fun blockActor(subjectDid: String): CreateRecordResponse {
        val record =
            t.json
                .encodeToJsonElement(
                    BlockRecord(
                        subject = subjectDid,
                        createdAt = Instant.now().toString(),
                    ),
                ).jsonObject

        return t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.graph.block",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unblockActor(blockUri: String) {
        t.deleteRecord(collection = "app.bsky.graph.block", recordUri = blockUri)
    }

    suspend fun getMutes(
        cursor: String? = null,
        limit: Int = 50,
    ): GetMutesResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getMutes") {
                applyAuth(t, session)
                parameter("limit", limit)
                if (!cursor.isNullOrBlank()) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getBlocks(
        cursor: String? = null,
        limit: Int = 50,
    ): GetBlocksResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getBlocks") {
                applyAuth(t, session)
                parameter("limit", limit)
                if (!cursor.isNullOrBlank()) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getMutedWords(): List<MutedWord> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        return extractMutedWords(response.preferences)
    }

    suspend fun addMutedWord(word: String): List<MutedWord> {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return getMutedWords()
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val existing = extractMutedWords(response.preferences)
        val newEntry =
            MutedWord(
                id =
                    java.util.UUID
                        .randomUUID()
                        .toString(),
                value = trimmed,
                targets = listOf("content", "tag"),
                actorTarget = "all",
            )
        val updatedWords = existing.filterNot { it.value.equals(trimmed, ignoreCase = true) } + newEntry
        putMutedWordsPreferences(response.preferences, updatedWords)
        return updatedWords
    }

    suspend fun removeMutedWord(idOrValue: String): List<MutedWord> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val existing = extractMutedWords(response.preferences)
        val updatedWords = existing.filterNot { it.id == idOrValue || it.value == idOrValue }
        putMutedWordsPreferences(response.preferences, updatedWords)
        return updatedWords
    }

    suspend fun getContentModerationPrefs(): ContentModerationPrefs {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val adultPref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#adultContentPref"
            }
        val adultEnabled = adultPref?.get("enabled")?.jsonPrimitive?.booleanOrNull ?: false
        val labels = LinkedHashMap(ContentModerationPrefs().labelVisibilities)
        response.preferences.forEach { pref ->
            if (pref["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#contentLabelPref" &&
                pref["labelerDid"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            ) {
                val label = pref["label"]?.jsonPrimitive?.contentOrNull
                val visibility = pref["visibility"]?.jsonPrimitive?.contentOrNull
                if (!label.isNullOrBlank() && !visibility.isNullOrBlank()) {
                    labels[label] = visibility
                }
            }
        }
        return ContentModerationPrefs(
            adultContentEnabled = adultEnabled,
            labelVisibilities = labels,
        )
    }

    suspend fun setAdultContentEnabled(enabled: Boolean) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val withoutAdult =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#adultContentPref"
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#adultContentPref"))
                put("enabled", JsonPrimitive(enabled))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutAdult + newPref))
            }
        }
    }

    suspend fun setContentLabelVisibility(
        label: String,
        visibility: String,
    ) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val withoutTarget =
            response.preferences.filterNot { pref ->
                pref["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#contentLabelPref" &&
                    pref["labelerDid"]?.jsonPrimitive?.contentOrNull.isNullOrBlank() &&
                    pref["label"]?.jsonPrimitive?.contentOrNull == label
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#contentLabelPref"))
                put("label", JsonPrimitive(label))
                put("visibility", JsonPrimitive(visibility))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutTarget + newPref))
            }
        }
    }

    suspend fun getFeedAndThreadPrefs(): FeedAndThreadPrefs {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val feedPref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref" &&
                    it["feed"]?.jsonPrimitive?.contentOrNull == "home"
            } ?: response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref"
            }
        val threadPref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#threadViewPref"
            }
        return FeedAndThreadPrefs(
            feedView =
                FeedViewPrefs(
                    hideReplies = feedPref?.get("hideReplies")?.jsonPrimitive?.booleanOrNull ?: false,
                    hideReposts = feedPref?.get("hideReposts")?.jsonPrimitive?.booleanOrNull ?: false,
                    hideQuotePosts = feedPref?.get("hideQuotePosts")?.jsonPrimitive?.booleanOrNull ?: false,
                ),
            threadView =
                ThreadViewPrefs(
                    sort = threadPref?.get("sort")?.jsonPrimitive?.contentOrNull ?: "hotness",
                    prioritizeFollowedUsers =
                        threadPref?.get("prioritizeFollowedUsers")?.jsonPrimitive?.booleanOrNull
                            ?: true,
                ),
        )
    }

    suspend fun updateFeedViewPrefs(prefs: FeedViewPrefs) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val withoutHomeFeedPref =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref" &&
                    it["feed"]?.jsonPrimitive?.contentOrNull == "home"
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#feedViewPref"))
                put("feed", JsonPrimitive("home"))
                put("hideReplies", JsonPrimitive(prefs.hideReplies))
                put("hideReposts", JsonPrimitive(prefs.hideReposts))
                put("hideQuotePosts", JsonPrimitive(prefs.hideQuotePosts))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutHomeFeedPref + newPref))
            }
        }
    }

    suspend fun updateThreadViewPrefs(prefs: ThreadViewPrefs) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val withoutThreadPref =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#threadViewPref"
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#threadViewPref"))
                put("sort", JsonPrimitive(prefs.sort))
                put("prioritizeFollowedUsers", JsonPrimitive(prefs.prioritizeFollowedUsers))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutThreadPref + newPref))
            }
        }
    }

    suspend fun listAppPasswords(): List<AppPasswordInfo> {
        val response: ListAppPasswordsResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.server.listAppPasswords") {
                    applyAuth(t, session)
                }
            }
        return response.passwords
    }

    suspend fun createAppPassword(
        name: String,
        privileged: Boolean = false,
    ): CreateAppPasswordResponse =
        t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.server.createAppPassword") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(CreateAppPasswordRequest(name = name, privileged = privileged))
            }
        }

    suspend fun revokeAppPassword(name: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.server.revokeAppPassword") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(RevokeAppPasswordRequest(name = name))
            }
        }
    }

    suspend fun exportRepoCarBytes(): ByteArray =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.sync.getRepo") {
                applyAuth(t, session)
                parameter("did", session.did)
            }
        }

    suspend fun getInterests(): List<String> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val pref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#interestsPref"
            } ?: return emptyList()
        return pref["tags"]
            ?.jsonArray
            .orEmpty()
            .mapNotNull { it.jsonPrimitive.contentOrNull }
            .filter { it.isNotBlank() }
    }

    suspend fun setInterests(tags: List<String>) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val withoutInterests =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#interestsPref"
            }
        val cleaned = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#interestsPref"))
                put(
                    "tags",
                    buildJsonArray {
                        cleaned.forEach { add(JsonPrimitive(it)) }
                    },
                )
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutInterests + newPref))
            }
        }
    }

    suspend fun getSubscribedLabelers(): List<LabelerViewInfo> {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val pref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
            }
        val dids =
            pref
                ?.get("labelers")
                ?.jsonArray
                .orEmpty()
                .mapNotNull { it.jsonObject["did"]?.jsonPrimitive?.contentOrNull }
                .distinct()
        if (dids.isEmpty()) return emptyList()
        val services: GetLabelerServicesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.labeler.getServices") {
                    applyAuth(t, session)
                    dids.forEach { did -> parameter("dids", did) }
                    parameter("detailed", false)
                }
            }
        return services.views
    }

    suspend fun removeSubscribedLabeler(did: String) {
        val response: GetPreferencesResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                    applyAuth(t, session)
                }
            }
        val currentPref =
            response.preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
            } ?: return
        val updatedLabelers =
            currentPref["labelers"]
                ?.jsonArray
                .orEmpty()
                .filterNot { it.jsonObject["did"]?.jsonPrimitive?.contentOrNull == did }
        val withoutLabelers =
            response.preferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
            }
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#labelersPref"))
                put(
                    "labelers",
                    buildJsonArray {
                        updatedLabelers.forEach { add(it) }
                    },
                )
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutLabelers + newPref))
            }
        }
    }

    private fun extractHiddenPosts(preferences: List<JsonObject>): Set<String> {
        val pref =
            preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#hiddenPostsPref"
            } ?: return emptySet()
        return pref["items"]
            ?.jsonArray
            .orEmpty()
            .mapNotNull {
                it.jsonPrimitive.contentOrNull
            }.toSet()
    }

    private fun extractMutedWords(preferences: List<JsonObject>): List<MutedWord> {
        val pref =
            preferences.firstOrNull {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#mutedWordsPref"
            } ?: return emptyList()
        return pref["items"]?.jsonArray.orEmpty().mapNotNull { element ->
            runCatching { t.json.decodeFromJsonElement(MutedWord.serializer(), element) }.getOrNull()
        }
    }

    private suspend fun putMutedWordsPreferences(
        existingPreferences: List<JsonObject>,
        mutedWords: List<MutedWord>,
    ) {
        val newPref =
            buildJsonObject {
                put("\$type", JsonPrimitive("app.bsky.actor.defs#mutedWordsPref"))
                put(
                    "items",
                    buildJsonArray {
                        mutedWords.forEach { word ->
                            add(t.json.encodeToJsonElement(MutedWord.serializer(), word))
                        }
                    },
                )
            }
        val withoutMutedWords =
            existingPreferences.filterNot {
                it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#mutedWordsPref"
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutMutedWords + newPref))
            }
        }
    }

    suspend fun getAccountEmailInfo(): Pair<String?, Boolean> {
        val sessionJson =
            t.executeAuthorized<JsonObject> { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.server.getSession") {
                    applyAuth(t, session)
                }
            }
        val email = sessionJson["email"]?.jsonPrimitive?.contentOrNull
        val emailAuthFactor = sessionJson["emailAuthFactor"]?.jsonPrimitive?.booleanOrNull ?: false
        return email to emailAuthFactor
    }

    suspend fun updateEmailAuthFactor(
        email: String,
        enabled: Boolean,
    ) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.server.updateEmail") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(
                    buildJsonObject {
                        put("email", JsonPrimitive(email))
                        put("emailAuthFactor", JsonPrimitive(enabled))
                    },
                )
            }
        }
    }
}
