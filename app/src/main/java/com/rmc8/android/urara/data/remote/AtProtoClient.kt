package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.AuthType
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthClient
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthCrypto
import com.rmc8.android.urara.data.remote.model.AppPasswordInfo
import com.rmc8.android.urara.data.remote.model.AtProtoErrorResponse
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.BlockRecord
import com.rmc8.android.urara.data.remote.model.ChatMessageInput
import com.rmc8.android.urara.data.remote.model.ContentModerationPrefs
import com.rmc8.android.urara.data.remote.model.CreateAppPasswordRequest
import com.rmc8.android.urara.data.remote.model.ConvoIdRequest
import com.rmc8.android.urara.data.remote.model.ConvoView
import com.rmc8.android.urara.data.remote.model.CreateAppPasswordResponse
import com.rmc8.android.urara.data.remote.model.FeedAndThreadPrefs
import com.rmc8.android.urara.data.remote.model.FeedViewPrefs
import com.rmc8.android.urara.data.remote.model.ThreadViewPrefs
import com.rmc8.android.urara.data.remote.model.CreateRecordRequest
import com.rmc8.android.urara.data.remote.model.CreateBookmarkRequest
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.CreateReportRequest
import com.rmc8.android.urara.data.remote.model.CreateSessionRequest
import com.rmc8.android.urara.data.remote.model.DeleteBookmarkRequest
import com.rmc8.android.urara.data.remote.model.DeleteMessageForSelfRequest
import com.rmc8.android.urara.data.remote.model.DeleteRecordRequest
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.FollowRecord
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.GetActorFeedsResponse
import com.rmc8.android.urara.data.remote.model.GetActorStarterPacksResponse
import com.rmc8.android.urara.data.remote.model.GetBlocksResponse
import com.rmc8.android.urara.data.remote.model.GetBookmarksResponse
import com.rmc8.android.urara.data.remote.model.GetConvoResponse
import com.rmc8.android.urara.data.remote.model.GetFeedGeneratorsResponse
import com.rmc8.android.urara.data.remote.model.GetFollowersResponse
import com.rmc8.android.urara.data.remote.model.GetFollowsResponse
import com.rmc8.android.urara.data.remote.model.GetListResponse
import com.rmc8.android.urara.data.remote.model.GetListsWithMembershipResponse
import com.rmc8.android.urara.data.remote.model.GetQuotesResponse
import com.rmc8.android.urara.data.remote.model.GetStarterPackResponse
import com.rmc8.android.urara.data.remote.model.MessageReactionRequest
import com.rmc8.android.urara.data.remote.model.ReactionActionResponse
import com.rmc8.android.urara.data.remote.model.StarterPackView
import com.rmc8.android.urara.data.remote.model.GetLabelerServicesResponse
import com.rmc8.android.urara.data.remote.model.GetLikesResponse
import com.rmc8.android.urara.data.remote.model.GetListsResponse
import com.rmc8.android.urara.data.remote.model.GetMessagesResponse
import com.rmc8.android.urara.data.remote.model.GetMutesResponse
import com.rmc8.android.urara.data.remote.model.GetNotificationPreferencesResponse
import com.rmc8.android.urara.data.remote.model.GetPopularFeedGeneratorsResponse
import com.rmc8.android.urara.data.remote.model.GetPreferencesResponse
import com.rmc8.android.urara.data.remote.model.GetRecordResponse
import com.rmc8.android.urara.data.remote.model.GetRepostedByResponse
import com.rmc8.android.urara.data.remote.model.LabelerViewInfo
import com.rmc8.android.urara.data.remote.model.LikeRecord
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.data.remote.model.ListAppPasswordsResponse
import com.rmc8.android.urara.data.remote.model.ListConvosResponse
import com.rmc8.android.urara.data.remote.model.MuteActorRequest
import com.rmc8.android.urara.data.remote.model.MutedWord
import com.rmc8.android.urara.data.remote.model.NewPostRecord
import com.rmc8.android.urara.data.remote.model.NotificationPreferencesBody
import com.rmc8.android.urara.data.remote.model.NotificationsResponse
import com.rmc8.android.urara.data.remote.model.PostThreadResponse
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ProfileLink
import com.rmc8.android.urara.data.remote.model.ProfileLinkUpdate
import com.rmc8.android.urara.data.remote.model.PutNotificationPreferencesV2Request
import com.rmc8.android.urara.data.remote.model.PutPreferencesRequest
import com.rmc8.android.urara.data.remote.model.PutRecordRequest
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.data.remote.model.RepostRecord
import com.rmc8.android.urara.data.remote.model.ResolveHandleResponse
import com.rmc8.android.urara.data.remote.model.RevokeAppPasswordRequest
import com.rmc8.android.urara.data.remote.model.SavedFeedPrefItem
import com.rmc8.android.urara.data.remote.model.SearchActorsResponse
import com.rmc8.android.urara.data.remote.model.SearchPostsResponse
import com.rmc8.android.urara.data.remote.model.SendMessageRequest
import com.rmc8.android.urara.data.remote.model.SessionResponse
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import com.rmc8.android.urara.data.remote.model.UnreadCountResponse
import com.rmc8.android.urara.data.remote.model.UpdateReadRequest
import com.rmc8.android.urara.data.remote.model.UpdateSeenRequest
import com.rmc8.android.urara.data.remote.model.UploadBlobResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

enum class AtProtoErrorReason {
    NO_SESSION,
    SESSION_EXPIRED,
    HTTP_ERROR,
}

class AtProtoException(
    message: String,
    val errorCode: String? = null,
    val statusCode: Int? = null,
    val reason: AtProtoErrorReason? = null,
) : Exception(message)

@Singleton
class AtProtoClient @Inject constructor(
    private val httpClient: HttpClient,
    private val sessionStore: SessionStore,
    private val json: Json,
    private val oAuthClient: AtProtoOAuthClient,
) {
    constructor(
        httpClient: HttpClient,
        sessionStore: SessionStore,
        json: Json,
    ) : this(httpClient, sessionStore, json, AtProtoOAuthClient(httpClient, json))

    private val refreshMutex = Mutex()

    private fun getDPoPNonce(url: String): String? = oAuthClient.getNonceForUrl(url)

    private fun updateDPoPNonce(url: String, response: HttpResponse): String? =
        oAuthClient.updateNonceForUrl(url, response)

    private fun HttpRequestBuilder.applyAuth(session: UserSession) {
        if (session.authType == AuthType.OAUTH) {
            val key = session.oauthDpopKey
                ?: throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            val requestUrl = url.buildString()
            val nonce = getDPoPNonce(requestUrl)
            val proof = AtProtoOAuthCrypto.createDPoPProof(
                key = key,
                httpMethod = method.value,
                url = requestUrl,
                nonce = nonce,
                accessToken = session.accessJwt,
            )
            header(HttpHeaders.Authorization, "DPoP ${session.accessJwt}")
            header("DPoP", proof)
        } else {
            bearerAuth(session.accessJwt)
        }
    }

    suspend fun createSession(
        serviceUrl: String,
        identifier: String,
        appPassword: String,
    ): SessionResponse {
        val baseUrl = normalizeServiceUrl(serviceUrl)
        val response = httpClient.post("$baseUrl/xrpc/com.atproto.server.createSession") {
            contentType(ContentType.Application.Json)
            setBody(CreateSessionRequest(identifier = identifier.trim(), password = appPassword))
        }
        return decodeOrThrow(response)
    }

    suspend fun getProfile(actor: String): AuthorProfile {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getProfile") {
                applyAuth(session)
                parameter("actor", actor)
            }
        }
    }

    suspend fun getAuthorFeed(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
        filter: String? = null,
    ): TimelineResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getAuthorFeed") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (filter != null) {
                    parameter("filter", filter)
                }
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getLists(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetListsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getLists") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getActorFeeds(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetActorFeedsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getActorFeeds") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getActorStarterPacks(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetActorStarterPacksResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getActorStarterPacks") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getStarterPack(starterPackUri: String): StarterPackView {
        val response: GetStarterPackResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getStarterPack") {
                applyAuth(session)
                parameter("starterPack", starterPackUri)
            }
        }
        return response.starterPack
    }

    suspend fun getList(
        listUri: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetListResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getList") {
                applyAuth(session)
                parameter("list", listUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getListsWithMembership(
        actor: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetListsWithMembershipResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getListsWithMembership") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun listOwnListItemsForSubject(subjectDid: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        var cursor: String? = null
        repeat(5) {
            val response: JsonObject = executeAuthorized { session ->
                httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.listRecords") {
                    applyAuth(session)
                    parameter("repo", session.did)
                    parameter("collection", "app.bsky.graph.listitem")
                    parameter("limit", 100)
                    if (cursor != null) {
                        parameter("cursor", cursor)
                    }
                }
            }
            val records = response["records"]?.jsonArray ?: return result
            records.forEach { element ->
                val obj = element.jsonObject
                val uri = obj["uri"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                val value = obj["value"]?.jsonObject ?: return@forEach
                val subject = value["subject"]?.jsonPrimitive?.contentOrNull
                val listUri = value["list"]?.jsonPrimitive?.contentOrNull
                if (subject == subjectDid && !listUri.isNullOrBlank()) {
                    result[listUri] = uri
                }
            }
            cursor = response["cursor"]?.jsonPrimitive?.contentOrNull
            if (cursor.isNullOrBlank()) return result
        }
        return result
    }

    suspend fun addListItem(listUri: String, subjectDid: String): CreateRecordResponse {
        val record = buildJsonObject {
            put($$"$type", JsonPrimitive("app.bsky.graph.listitem"))
            put("subject", JsonPrimitive(subjectDid))
            put("list", JsonPrimitive(listUri))
            put("createdAt", JsonPrimitive(Instant.now().toString()))
        }
        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.graph.listitem",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun removeListItem(listItemUri: String) {
        deleteRecord(collection = "app.bsky.graph.listitem", recordUri = listItemUri)
    }

    suspend fun createList(
        name: String,
        purpose: String = "app.bsky.graph.defs#curatelist",
        description: String? = null,
    ): CreateRecordResponse {
        val record = buildJsonObject {
            put($$"$type", JsonPrimitive("app.bsky.graph.list"))
            put("purpose", JsonPrimitive(purpose))
            put("name", JsonPrimitive(name.trim()))
            if (!description.isNullOrBlank()) {
                put("description", JsonPrimitive(description.trim()))
            }
            put("createdAt", JsonPrimitive(Instant.now().toString()))
        }
        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.graph.list",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun updateList(
        listUri: String,
        name: String,
        purpose: String,
        description: String? = null,
    ): CreateRecordResponse {
        val rkey = listUri.substringAfterLast('/')
        val existing = getSelfRecordOrNull(collection = "app.bsky.graph.list", rkey = rkey)
        val recordMap = existing?.value?.toMutableMap() ?: mutableMapOf()
        recordMap[$$"$type"] = JsonPrimitive("app.bsky.graph.list")
        recordMap["purpose"] = JsonPrimitive(purpose)
        recordMap["name"] = JsonPrimitive(name.trim())
        if (description.isNullOrBlank()) {
            recordMap.remove("description")
        } else {
            recordMap["description"] = JsonPrimitive(description.trim())
        }
        if (!recordMap.containsKey("createdAt")) {
            recordMap["createdAt"] = JsonPrimitive(Instant.now().toString())
        }
        return putSelfRecord(
            collection = "app.bsky.graph.list",
            rkey = rkey,
            record = JsonObject(recordMap),
            swapRecord = existing?.cid,
        )
    }

    suspend fun deleteList(listUri: String) {
        deleteRecord(collection = "app.bsky.graph.list", recordUri = listUri)
    }

    suspend fun follow(subjectDid: String): CreateRecordResponse {
        val record = json.encodeToJsonElement(
            FollowRecord(
                subject = subjectDid,
                createdAt = Instant.now().toString(),
            ),
        ).jsonObject

        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.graph.follow",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unfollow(followUri: String) {
        deleteRecord(collection = "app.bsky.graph.follow", recordUri = followUri)
    }

    suspend fun muteActor(actor: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.muteActor") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(MuteActorRequest(actor = actor))
            }
        }
    }

    suspend fun unmuteActor(actor: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.unmuteActor") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(MuteActorRequest(actor = actor))
            }
        }
    }

    suspend fun muteThread(rootUri: String) {
        val body = buildJsonObject { put("root", JsonPrimitive(rootUri)) }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.muteThread") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun unmuteThread(rootUri: String) {
        val body = buildJsonObject { put("root", JsonPrimitive(rootUri)) }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.graph.unmuteThread") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    suspend fun getHiddenPosts(): Set<String> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        return extractHiddenPosts(response.preferences)
    }

    suspend fun hidePost(postUri: String): Set<String> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val updated = (extractHiddenPosts(response.preferences) + postUri).toList()
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#hiddenPostsPref"))
            put(
                "items",
                buildJsonArray {
                    updated.forEach { add(JsonPrimitive(it)) }
                },
            )
        }
        val withoutHidden = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#hiddenPostsPref"
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutHidden + newPref))
            }
        }
        return updated.toSet()
    }

    private fun extractHiddenPosts(preferences: List<JsonObject>): Set<String> {
        val pref = preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#hiddenPostsPref"
        } ?: return emptySet()
        return pref["items"]?.jsonArray.orEmpty().mapNotNull {
            it.jsonPrimitive.contentOrNull
        }.toSet()
    }

    suspend fun blockActor(subjectDid: String): CreateRecordResponse {
        val record = json.encodeToJsonElement(
            BlockRecord(
                subject = subjectDid,
                createdAt = Instant.now().toString(),
            ),
        ).jsonObject

        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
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
        deleteRecord(collection = "app.bsky.graph.block", recordUri = blockUri)
    }

    suspend fun getMutes(cursor: String? = null, limit: Int = 50): GetMutesResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getMutes") {
                applyAuth(session)
                parameter("limit", limit)
                if (!cursor.isNullOrBlank()) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getBlocks(cursor: String? = null, limit: Int = 50): GetBlocksResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getBlocks") {
                applyAuth(session)
                parameter("limit", limit)
                if (!cursor.isNullOrBlank()) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getMutedWords(): List<MutedWord> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        return extractMutedWords(response.preferences)
    }

    suspend fun addMutedWord(word: String): List<MutedWord> {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return getMutedWords()
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val existing = extractMutedWords(response.preferences)
        val newEntry = MutedWord(
            id = java.util.UUID.randomUUID().toString(),
            value = trimmed,
            targets = listOf("content", "tag"),
            actorTarget = "all",
        )
        val updatedWords = existing.filterNot { it.value.equals(trimmed, ignoreCase = true) } + newEntry
        putMutedWordsPreferences(response.preferences, updatedWords)
        return updatedWords
    }

    suspend fun removeMutedWord(idOrValue: String): List<MutedWord> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val existing = extractMutedWords(response.preferences)
        val updatedWords = existing.filterNot { it.id == idOrValue || it.value == idOrValue }
        putMutedWordsPreferences(response.preferences, updatedWords)
        return updatedWords
    }

    private fun extractMutedWords(preferences: List<JsonObject>): List<MutedWord> {
        val pref = preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#mutedWordsPref"
        } ?: return emptyList()
        return pref["items"]?.jsonArray.orEmpty().mapNotNull { element ->
            runCatching { json.decodeFromJsonElement(MutedWord.serializer(), element) }.getOrNull()
        }
    }

    private suspend fun putMutedWordsPreferences(
        existingPreferences: List<JsonObject>,
        mutedWords: List<MutedWord>,
    ) {
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#mutedWordsPref"))
            put(
                "items",
                buildJsonArray {
                    mutedWords.forEach { word ->
                        add(json.encodeToJsonElement(MutedWord.serializer(), word))
                    }
                },
            )
        }
        val withoutMutedWords = existingPreferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#mutedWordsPref"
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutMutedWords + newPref))
            }
        }
    }

    suspend fun getContentModerationPrefs(): ContentModerationPrefs {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val adultPref = response.preferences.firstOrNull {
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
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val withoutAdult = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#adultContentPref"
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#adultContentPref"))
            put("enabled", JsonPrimitive(enabled))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutAdult + newPref))
            }
        }
    }

    suspend fun setContentLabelVisibility(label: String, visibility: String) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val withoutTarget = response.preferences.filterNot { pref ->
            pref["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#contentLabelPref" &&
                    pref["labelerDid"]?.jsonPrimitive?.contentOrNull.isNullOrBlank() &&
                    pref["label"]?.jsonPrimitive?.contentOrNull == label
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#contentLabelPref"))
            put("label", JsonPrimitive(label))
            put("visibility", JsonPrimitive(visibility))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutTarget + newPref))
            }
        }
    }

    suspend fun getFeedAndThreadPrefs(): FeedAndThreadPrefs {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val feedPref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref" &&
                    it["feed"]?.jsonPrimitive?.contentOrNull == "home"
        } ?: response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref"
        }
        val threadPref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#threadViewPref"
        }
        return FeedAndThreadPrefs(
            feedView = FeedViewPrefs(
                hideReplies = feedPref?.get("hideReplies")?.jsonPrimitive?.booleanOrNull ?: false,
                hideReposts = feedPref?.get("hideReposts")?.jsonPrimitive?.booleanOrNull ?: false,
                hideQuotePosts = feedPref?.get("hideQuotePosts")?.jsonPrimitive?.booleanOrNull ?: false,
            ),
            threadView = ThreadViewPrefs(
                sort = threadPref?.get("sort")?.jsonPrimitive?.contentOrNull ?: "hotness",
                prioritizeFollowedUsers = threadPref?.get("prioritizeFollowedUsers")?.jsonPrimitive?.booleanOrNull
                    ?: true,
            ),
        )
    }

    suspend fun updateFeedViewPrefs(prefs: FeedViewPrefs) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val withoutHomeFeedPref = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#feedViewPref" &&
                    it["feed"]?.jsonPrimitive?.contentOrNull == "home"
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#feedViewPref"))
            put("feed", JsonPrimitive("home"))
            put("hideReplies", JsonPrimitive(prefs.hideReplies))
            put("hideReposts", JsonPrimitive(prefs.hideReposts))
            put("hideQuotePosts", JsonPrimitive(prefs.hideQuotePosts))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutHomeFeedPref + newPref))
            }
        }
    }

    suspend fun updateThreadViewPrefs(prefs: ThreadViewPrefs) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val withoutThreadPref = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#threadViewPref"
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#threadViewPref"))
            put("sort", JsonPrimitive(prefs.sort))
            put("prioritizeFollowedUsers", JsonPrimitive(prefs.prioritizeFollowedUsers))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutThreadPref + newPref))
            }
        }
    }

    suspend fun getChatDeclarationAllowIncoming(): String {
        val record = runCatching {
            executeAuthorized<GetRecordResponse> { session ->
                httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.getRecord") {
                    applyAuth(session)
                    parameter("repo", session.did)
                    parameter("collection", "chat.bsky.actor.declaration")
                    parameter("rkey", "self")
                }
            }
        }.getOrNull()
        return record?.value?.get("allowIncoming")?.jsonPrimitive?.contentOrNull ?: "following"
    }

    suspend fun setChatDeclarationAllowIncoming(allowIncoming: String) {
        val record = buildJsonObject {
            put("\$type", JsonPrimitive("chat.bsky.actor.declaration"))
            put("allowIncoming", JsonPrimitive(allowIncoming))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.putRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    PutRecordRequest(
                        repo = session.did,
                        collection = "chat.bsky.actor.declaration",
                        rkey = "self",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun listAppPasswords(): List<AppPasswordInfo> {
        val response: ListAppPasswordsResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/com.atproto.server.listAppPasswords") {
                applyAuth(session)
            }
        }
        return response.passwords
    }

    suspend fun createAppPassword(
        name: String,
        privileged: Boolean = false,
    ): CreateAppPasswordResponse {
        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.server.createAppPassword") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(CreateAppPasswordRequest(name = name, privileged = privileged))
            }
        }
    }

    suspend fun revokeAppPassword(name: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.server.revokeAppPassword") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(RevokeAppPasswordRequest(name = name))
            }
        }
    }

    suspend fun exportRepoCarBytes(): ByteArray {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/com.atproto.sync.getRepo") {
                applyAuth(session)
                parameter("did", session.did)
            }
        }
    }

    suspend fun getNotificationPreferences(): NotificationPreferencesBody {
        val response: GetNotificationPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.getPreferences") {
                applyAuth(session)
            }
        }
        return response.preferences
    }

    suspend fun updateNotificationPreferences(
        request: PutNotificationPreferencesV2Request,
    ): NotificationPreferencesBody {
        val response: GetNotificationPreferencesResponse = executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.notification.putPreferencesV2") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
        return response.preferences
    }

    suspend fun getInterests(): List<String> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val pref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#interestsPref"
        } ?: return emptyList()
        return pref["tags"]?.jsonArray.orEmpty()
            .mapNotNull { it.jsonPrimitive.contentOrNull }
            .filter { it.isNotBlank() }
    }

    suspend fun setInterests(tags: List<String>) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val withoutInterests = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#interestsPref"
        }
        val cleaned = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#interestsPref"))
            put(
                "tags",
                buildJsonArray {
                    cleaned.forEach { add(JsonPrimitive(it)) }
                },
            )
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutInterests + newPref))
            }
        }
    }

    suspend fun getSubscribedLabelers(): List<LabelerViewInfo> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val pref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
        }
        val dids = pref?.get("labelers")?.jsonArray.orEmpty()
            .mapNotNull { it.jsonObject["did"]?.jsonPrimitive?.contentOrNull }
            .distinct()
        if (dids.isEmpty()) return emptyList()
        val services: GetLabelerServicesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.labeler.getServices") {
                applyAuth(session)
                dids.forEach { did -> parameter("dids", did) }
                parameter("detailed", false)
            }
        }
        return services.views
    }

    suspend fun removeSubscribedLabeler(did: String) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val currentPref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
        } ?: return
        val updatedLabelers = currentPref["labelers"]?.jsonArray.orEmpty()
            .filterNot { it.jsonObject["did"]?.jsonPrimitive?.contentOrNull == did }
        val withoutLabelers = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#labelersPref"
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#labelersPref"))
            put(
                "labelers",
                buildJsonArray {
                    updatedLabelers.forEach { add(it) }
                },
            )
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutLabelers + newPref))
            }
        }
    }

    suspend fun getBookmarks(
        cursor: String? = null,
        limit: Int = 30,
    ): Pair<List<PostView>, String?> {
        val response: GetBookmarksResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.bookmark.getBookmarks") {
                applyAuth(session)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
        val posts = response.bookmarks.mapNotNull { bookmark ->
            val obj = bookmark.item ?: return@mapNotNull null
            if (obj["uri"] == null || obj["author"] == null) return@mapNotNull null
            runCatching { json.decodeFromJsonElement(PostView.serializer(), obj) }.getOrNull()
        }
        return posts to response.cursor
    }

    suspend fun createBookmark(uri: String, cid: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.bookmark.createBookmark") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(CreateBookmarkRequest(uri = uri, cid = cid))
            }
        }
    }

    suspend fun deleteBookmark(uri: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.bookmark.deleteBookmark") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(DeleteBookmarkRequest(uri = uri))
            }
        }
    }

    suspend fun createPostReport(
        uri: String,
        cid: String,
        reasonType: String,
        reason: String? = null,
    ) {
        val subject = buildJsonObject {
            put("\$type", JsonPrimitive("com.atproto.repo.strongRef"))
            put("uri", JsonPrimitive(uri))
            put("cid", JsonPrimitive(cid))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.moderation.createReport") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateReportRequest(
                        reasonType = reasonType,
                        reason = reason?.takeIf { it.isNotBlank() },
                        subject = subject,
                    ),
                )
            }
        }
    }

    suspend fun createAccountReport(
        did: String,
        reasonType: String,
        reason: String? = null,
    ) {
        val subject = buildJsonObject {
            put("\$type", JsonPrimitive("com.atproto.admin.defs#repoRef"))
            put("did", JsonPrimitive(did))
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.moderation.createReport") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateReportRequest(
                        reasonType = reasonType,
                        reason = reason?.takeIf { it.isNotBlank() },
                        subject = subject,
                    ),
                )
            }
        }
    }

    suspend fun listNotifications(
        cursor: String? = null,
        limit: Int = 30,
    ): NotificationsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.listNotifications") {
                applyAuth(session)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getUnreadNotificationCount(): Int {
        val response: UnreadCountResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.notification.getUnreadCount") {
                applyAuth(session)
            }
        }
        return response.count
    }

    suspend fun updateNotificationsSeen(seenAt: String = Instant.now().toString()) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.notification.updateSeen") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(UpdateSeenRequest(seenAt = seenAt))
            }
        }
    }

    suspend fun listConvos(
        cursor: String? = null,
        limit: Int = 30,
    ): ListConvosResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.listConvos") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getConvoForMembers(memberDid: String): ConvoView {
        val response: GetConvoResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getConvoForMembers") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("members", memberDid)
            }
        }
        return response.convo
    }

    suspend fun getConvoMessages(
        convoId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetMessagesResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getMessages") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("convoId", convoId)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun sendConvoMessage(
        convoId: String,
        text: String,
    ): JsonObject {
        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.sendMessage") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    SendMessageRequest(
                        convoId = convoId,
                        message = ChatMessageInput(text = text),
                    ),
                )
            }
        }
    }

    suspend fun markConvoRead(
        convoId: String,
        messageId: String? = null,
    ) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.updateRead") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(UpdateReadRequest(convoId = convoId, messageId = messageId))
            }
        }
    }

    suspend fun getConvo(convoId: String): ConvoView {
        val response: GetConvoResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/chat.bsky.convo.getConvo") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                parameter("convoId", convoId)
            }
        }
        return response.convo
    }

    suspend fun acceptConvo(convoId: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.acceptConvo") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
    }

    suspend fun muteConvo(convoId: String): ConvoView {
        val response: GetConvoResponse = executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.muteConvo") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
        return response.convo
    }

    suspend fun unmuteConvo(convoId: String): ConvoView {
        val response: GetConvoResponse = executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.unmuteConvo") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
        return response.convo
    }

    suspend fun leaveConvo(convoId: String) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.leaveConvo") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(ConvoIdRequest(convoId = convoId))
            }
        }
    }

    suspend fun addMessageReaction(
        convoId: String,
        messageId: String,
        value: String,
    ): JsonObject {
        val response: ReactionActionResponse = executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.addReaction") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    MessageReactionRequest(
                        convoId = convoId,
                        messageId = messageId,
                        value = value,
                    ),
                )
            }
        }
        return response.message
    }

    suspend fun removeMessageReaction(
        convoId: String,
        messageId: String,
        value: String,
    ): JsonObject {
        val response: ReactionActionResponse = executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.removeReaction") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    MessageReactionRequest(
                        convoId = convoId,
                        messageId = messageId,
                        value = value,
                    ),
                )
            }
        }
        return response.message
    }

    suspend fun deleteMessageForSelf(
        convoId: String,
        messageId: String,
    ) {
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/chat.bsky.convo.deleteMessageForSelf") {
                applyAuth(session)
                header("Atproto-Proxy", "did:web:api.bsky.chat#bsky_chat")
                contentType(ContentType.Application.Json)
                setBody(
                    DeleteMessageForSelfRequest(
                        convoId = convoId,
                        messageId = messageId,
                    ),
                )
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
    ): SearchPostsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.searchPosts") {
                applyAuth(session)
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
    }

    suspend fun searchActors(
        query: String,
        cursor: String? = null,
        limit: Int = 30,
    ): SearchActorsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.searchActors") {
                applyAuth(session)
                parameter("q", query)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun searchActorsTypeahead(
        query: String,
        limit: Int = 8,
    ): SearchActorsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.searchActorsTypeahead") {
                applyAuth(session)
                parameter("q", query)
                parameter("limit", limit)
            }
        }
    }

    suspend fun getListFeed(
        listUri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): TimelineResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getListFeed") {
                applyAuth(session)
                parameter("list", listUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getFollowers(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetFollowersResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getFollowers") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getFollows(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetFollowsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getFollows") {
                applyAuth(session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getLikes(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetLikesResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getLikes") {
                applyAuth(session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getRepostedBy(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetRepostedByResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getRepostedBy") {
                applyAuth(session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getQuotes(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetQuotesResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getQuotes") {
                applyAuth(session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getTimeline(cursor: String? = null, limit: Int = 30): TimelineResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getTimeline") {
                applyAuth(session)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getFeed(
        feedUri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): TimelineResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getFeed") {
                applyAuth(session)
                parameter("feed", feedUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getSavedFeedUris(pinnedOnly: Boolean = false): List<String> {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val pinned = mutableListOf<String>()
        val saved = mutableListOf<String>()

        val v2Pref = response.preferences.firstOrNull {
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
            val v1Pref = response.preferences.firstOrNull {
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
            val response: GetFeedGeneratorsResponse = executeAuthorized { session ->
                httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getFeedGenerators") {
                    applyAuth(session)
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
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val v2Pref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPrefV2"
        }
        if (v2Pref != null) {
            return v2Pref["items"]?.jsonArray.orEmpty().mapNotNull { element ->
                val obj = element.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull
                    ?: java.util.UUID.randomUUID().toString()
                val type = obj["type"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val value = obj["value"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val pinned = obj["pinned"]?.jsonPrimitive?.booleanOrNull == true
                SavedFeedPrefItem(id = id, type = type, value = value, pinned = pinned)
            }
        }
        val v1Pref = response.preferences.firstOrNull {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPref"
        } ?: return emptyList()
        val pinnedSet = v1Pref["pinned"]?.jsonArray.orEmpty()
            .mapNotNull { it.jsonPrimitive.contentOrNull }
            .toSet()
        val savedList = v1Pref["saved"]?.jsonArray.orEmpty()
            .mapNotNull { it.jsonPrimitive.contentOrNull }
        val combined = (pinnedSet.toList() + savedList).distinct()
        return combined.map { uri ->
            SavedFeedPrefItem(
                id = java.util.UUID.randomUUID().toString(),
                type = "feed",
                value = uri,
                pinned = uri in pinnedSet,
            )
        }
    }

    suspend fun overwriteSavedFeedItems(items: List<SavedFeedPrefItem>) {
        val response: GetPreferencesResponse = executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getPreferences") {
                applyAuth(session)
            }
        }
        val newPref = buildJsonObject {
            put("\$type", JsonPrimitive("app.bsky.actor.defs#savedFeedsPrefV2"))
            put(
                "items",
                buildJsonArray {
                    items.forEach { item ->
                        add(json.encodeToJsonElement(SavedFeedPrefItem.serializer(), item))
                    }
                },
            )
        }
        val withoutSavedFeedsV2 = response.preferences.filterNot {
            it["\$type"]?.jsonPrimitive?.contentOrNull == "app.bsky.actor.defs#savedFeedsPrefV2"
        }
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/app.bsky.actor.putPreferences") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(PutPreferencesRequest(preferences = withoutSavedFeedsV2 + newPref))
            }
        }
    }

    suspend fun getPopularFeedGenerators(
        query: String? = null,
        cursor: String? = null,
        limit: Int = 20,
    ): GetPopularFeedGeneratorsResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.unspecced.getPopularFeedGenerators") {
                applyAuth(session)
                parameter("limit", limit)
                if (!query.isNullOrBlank()) {
                    parameter("query", query.trim())
                }
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }
    }

    suspend fun getPostThread(
        uri: String,
        depth: Int = 6,
        parentHeight: Int = 10,
    ): PostThreadResponse {
        return executeAuthorized { session ->
            httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getPostThread") {
                applyAuth(session)
                parameter("uri", uri)
                parameter("depth", depth)
                parameter("parentHeight", parentHeight)
            }
        }
    }

    suspend fun resolveHandle(handle: String, accountDid: String? = null): String? {
        return runCatching {
            val response: ResolveHandleResponse = executeAuthorized(accountDid = accountDid) { session ->
                httpClient.get("${session.serviceUrl}/xrpc/com.atproto.identity.resolveHandle") {
                    applyAuth(session)
                    parameter("handle", handle)
                }
            }
            response.did
        }.getOrNull()
    }

    suspend fun uploadBlob(
        bytes: ByteArray,
        mimeType: String,
        accountDid: String? = null,
    ): JsonObject {
        val response: UploadBlobResponse = executeAuthorized(accountDid = accountDid) { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.uploadBlob") {
                applyAuth(session)
                contentType(ContentType.parse(mimeType))
                setBody(bytes)
            }
        }
        return response.blob
    }

    suspend fun uploadVideo(
        bytes: ByteArray,
        mimeType: String,
        fileName: String = "video.mp4",
        accountDid: String? = null,
    ): JsonObject {
        val targetSession = (if (accountDid != null) {
            sessionStore.getAccount(accountDid)
        } else {
            sessionStore.getSession()
        }) ?: throw AtProtoException(
            message = "No active login session found.",
            reason = AtProtoErrorReason.NO_SESSION,
        )
        val pdsHost = java.net.URI(targetSession.serviceUrl).host ?: "bsky.social"
        val exp = (System.currentTimeMillis() / 1000L) + 1800L
        val serviceAuth: JsonObject = executeAuthorized(accountDid = accountDid) { session ->
            httpClient.get("${session.serviceUrl}/xrpc/com.atproto.server.getServiceAuth") {
                applyAuth(session)
                parameter("aud", "did:web:$pdsHost")
                parameter("lxm", "com.atproto.repo.uploadBlob")
                parameter("exp", exp)
            }
        }
        val token = serviceAuth["token"]?.jsonPrimitive?.contentOrNull
            ?: throw AtProtoException("Failed to obtain video upload service token")

        val uploadResponse = httpClient.post("https://video.bsky.app/xrpc/app.bsky.video.uploadVideo") {
            bearerAuth(token)
            parameter("did", targetSession.did)
            parameter("name", fileName)
            contentType(ContentType.parse(mimeType))
            setBody(bytes)
        }
        if (!uploadResponse.status.isSuccess() && uploadResponse.status != HttpStatusCode.Conflict) {
            val err = runCatching { uploadResponse.bodyAsText() }.getOrNull().orEmpty()
            throw buildAtProtoException(uploadResponse.status.value, err)
        }
        var jobStatus: JsonObject = uploadResponse.body()
        var blob = jobStatus["blob"]?.takeIf { it is JsonObject }?.jsonObject
        val jobId = jobStatus["jobId"]?.jsonPrimitive?.contentOrNull
        if (blob != null) return blob
        if (jobId.isNullOrBlank()) {
            throw AtProtoException("Video upload did not return a job ID")
        }

        repeat(45) {
            delay(1_500)
            val statusResponse = httpClient.get("https://video.bsky.app/xrpc/app.bsky.video.getJobStatus") {
                parameter("jobId", jobId)
            }
            if (statusResponse.status.isSuccess()) {
                jobStatus = statusResponse.body()
                val state = jobStatus["state"]?.jsonPrimitive?.contentOrNull
                blob = jobStatus["blob"]?.takeIf { it is JsonObject }?.jsonObject
                if (state == "JOB_STATE_COMPLETED" && blob != null) {
                    return blob
                }
                if (state == "JOB_STATE_FAILED") {
                    val errorMsg = jobStatus["error"]?.jsonPrimitive?.contentOrNull ?: "Video processing failed"
                    throw AtProtoException(errorMsg)
                }
            }
        }
        throw AtProtoException("Video processing timed out")
    }

    suspend fun fetchLinkPreview(url: String): LinkPreview? {
        return runCatching {
            val response = httpClient.get(url)
            if (!response.status.isSuccess()) return@runCatching null
            val html = response.bodyAsText().take(200_000)
            LinkMetadataParser.parse(url, html)
        }.getOrNull()
    }

    suspend fun downloadBytes(url: String, maxBytes: Int = 950_000): Pair<ByteArray, String>? {
        return runCatching {
            val response = httpClient.get(url)
            if (!response.status.isSuccess()) return@runCatching null
            val contentType = response.contentType()?.withoutParameters()?.toString() ?: return@runCatching null
            if (!contentType.startsWith("image/")) return@runCatching null
            val bytes = response.bodyAsBytes()
            if (bytes.isEmpty() || bytes.size > maxBytes) return@runCatching null
            bytes to contentType
        }.getOrNull()
    }

    suspend fun createPost(
        text: String,
        facets: List<Facet> = emptyList(),
        reply: ReplyRef? = null,
        embed: JsonObject? = null,
        langs: List<String> = emptyList(),
        accountDid: String? = null,
    ): CreateRecordResponse {
        val record = json.encodeToJsonElement(
            NewPostRecord(
                text = text,
                createdAt = Instant.now().toString(),
                facets = facets.takeIf { it.isNotEmpty() },
                reply = reply,
                embed = embed,
                langs = langs.takeIf { it.isNotEmpty() },
            ),
        ).jsonObject

        return executeAuthorized(accountDid = accountDid) { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.feed.post",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun createThreadgate(
        postUri: String,
        restriction: ReplyRestriction,
        accountDid: String? = null,
    ) {
        if (restriction == ReplyRestriction.EVERYONE) return
        val allowRules = buildJsonArray {
            when (restriction) {
                ReplyRestriction.FOLLOWING -> add(buildJsonObject {
                    put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#followingRule"))
                })

                ReplyRestriction.FOLLOWERS -> add(buildJsonObject {
                    put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#followerRule"))
                })

                ReplyRestriction.MENTIONED -> add(buildJsonObject {
                    put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#mentionRule"))
                })

                ReplyRestriction.NOBODY, ReplyRestriction.EVERYONE -> Unit
            }
        }
        val record = buildJsonObject {
            put($$"$type", JsonPrimitive("app.bsky.feed.threadgate"))
            put("post", JsonPrimitive(postUri))
            put("allow", allowRules)
            put("createdAt", JsonPrimitive(Instant.now().toString()))
        }
        val rkey = postUri.substringAfterLast('/')
        executeAuthorized<CreateRecordResponse>(accountDid = accountDid) { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.feed.threadgate",
                        rkey = rkey,
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun createPostgateDisableQuotes(
        postUri: String,
        accountDid: String? = null,
    ) {
        val record = buildJsonObject {
            put($$"$type", JsonPrimitive("app.bsky.feed.postgate"))
            put("post", JsonPrimitive(postUri))
            put(
                "embeddingRules",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put($$"$type", JsonPrimitive("app.bsky.feed.postgate#disableRule"))
                        },
                    )
                },
            )
            put("createdAt", JsonPrimitive(Instant.now().toString()))
        }
        val rkey = postUri.substringAfterLast('/')
        executeAuthorized<CreateRecordResponse>(accountDid = accountDid) { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.feed.postgate",
                        rkey = rkey,
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun deletePost(postUri: String) {
        deleteRecord(collection = "app.bsky.feed.post", recordUri = postUri)
    }

    suspend fun likePost(uri: String, cid: String): CreateRecordResponse {
        val record = json.encodeToJsonElement(
            LikeRecord(
                subject = StrongRef(uri = uri, cid = cid),
                createdAt = Instant.now().toString(),
            ),
        ).jsonObject

        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.feed.like",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unlikePost(likeUri: String) {
        deleteRecord(collection = "app.bsky.feed.like", recordUri = likeUri)
    }

    suspend fun repost(uri: String, cid: String): CreateRecordResponse {
        val record = json.encodeToJsonElement(
            RepostRecord(
                subject = StrongRef(uri = uri, cid = cid),
                createdAt = Instant.now().toString(),
            ),
        ).jsonObject

        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.feed.repost",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unrepost(repostUri: String) {
        deleteRecord(collection = "app.bsky.feed.repost", recordUri = repostUri)
    }

    suspend fun updateProfile(
        displayName: String,
        description: String,
        pronouns: String,
        newAvatarBlob: JsonObject? = null,
        removeAvatar: Boolean = false,
        newBannerBlob: JsonObject? = null,
        removeBanner: Boolean = false,
        linkRefs: List<StrongRef>? = null,
    ): CreateRecordResponse {
        val existing = getSelfRecordOrNull(collection = "app.bsky.actor.profile", rkey = "self")
        val recordMap = existing?.value?.toMutableMap() ?: mutableMapOf()
        recordMap[$$"$type"] = JsonPrimitive("app.bsky.actor.profile")

        if (displayName.isBlank()) {
            recordMap.remove("displayName")
        } else {
            recordMap["displayName"] = JsonPrimitive(displayName.trim())
        }

        if (description.isBlank()) {
            recordMap.remove("description")
        } else {
            recordMap["description"] = JsonPrimitive(description.trimEnd())
        }

        if (pronouns.isBlank()) {
            recordMap.remove("pronouns")
        } else {
            recordMap["pronouns"] = JsonPrimitive(pronouns.trim())
        }

        when {
            newAvatarBlob != null -> recordMap["avatar"] = newAvatarBlob
            removeAvatar -> recordMap.remove("avatar")
        }

        when {
            newBannerBlob != null -> recordMap["banner"] = newBannerBlob
            removeBanner -> recordMap.remove("banner")
        }

        if (linkRefs != null) {
            if (linkRefs.isEmpty()) {
                recordMap.remove("links")
            } else {
                recordMap["links"] = buildJsonArray {
                    linkRefs.forEach { ref ->
                        add(json.encodeToJsonElement(ref))
                    }
                }
            }
        }

        return putSelfRecord(
            collection = "app.bsky.actor.profile",
            rkey = "self",
            record = JsonObject(recordMap),
            swapRecord = existing?.cid,
        )
    }

    suspend fun setPinnedPost(postRef: StrongRef?): CreateRecordResponse {
        val existing = getSelfRecordOrNull(collection = "app.bsky.actor.profile", rkey = "self")
        val recordMap = existing?.value?.toMutableMap() ?: mutableMapOf()
        recordMap[$$"$type"] = JsonPrimitive("app.bsky.actor.profile")
        if (postRef == null) {
            recordMap.remove("pinnedPost")
        } else {
            recordMap["pinnedPost"] = json.encodeToJsonElement(postRef)
        }
        return putSelfRecord(
            collection = "app.bsky.actor.profile",
            rkey = "self",
            record = JsonObject(recordMap),
            swapRecord = existing?.cid,
        )
    }

    suspend fun upsertProfileLinks(
        originalLinks: List<ProfileLink>,
        updatedLinks: List<ProfileLinkUpdate>,
    ): Pair<List<StrongRef>, List<String>> {
        val originalByUri = originalLinks.associateBy { it.uri }
        val refs = mutableListOf<StrongRef>()

        updatedLinks.forEach { item ->
            val normalizedUrl = item.url.trim()
            if (normalizedUrl.isBlank()) return@forEach
            val normalizedTitle = item.title.trim()

            val existingUri = item.existingUri
            if (existingUri == null) {
                val record = buildJsonObject {
                    put($$"$type", JsonPrimitive("app.bsky.actor.link"))
                    put("url", JsonPrimitive(normalizedUrl))
                    if (normalizedTitle.isNotEmpty()) {
                        put("title", JsonPrimitive(normalizedTitle))
                    }
                    put("createdAt", JsonPrimitive(Instant.now().toString()))
                }
                val created = executeAuthorized<CreateRecordResponse> { session ->
                    httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                        applyAuth(session)
                        contentType(ContentType.Application.Json)
                        setBody(
                            CreateRecordRequest(
                                repo = session.did,
                                collection = "app.bsky.actor.link",
                                record = record,
                            ),
                        )
                    }
                }
                refs += StrongRef(uri = created.uri, cid = created.cid)
            } else {
                val original = originalByUri[existingUri]
                val changed = original == null ||
                        original.url != normalizedUrl ||
                        original.title != normalizedTitle
                if (!changed && original.cid.isNotBlank()) {
                    refs += StrongRef(uri = existingUri, cid = original.cid)
                    return@forEach
                }

                val rkey = existingUri.substringAfterLast('/')
                val existingRecord = getSelfRecordOrNull("app.bsky.actor.link", rkey)
                if (!changed && existingRecord?.cid != null) {
                    refs += StrongRef(uri = existingUri, cid = existingRecord.cid)
                    return@forEach
                }

                val recordMap = existingRecord?.value?.toMutableMap() ?: mutableMapOf()
                recordMap[$$"$type"] = JsonPrimitive("app.bsky.actor.link")
                recordMap["url"] = JsonPrimitive(normalizedUrl)
                if (normalizedTitle.isEmpty()) {
                    recordMap.remove("title")
                } else {
                    recordMap["title"] = JsonPrimitive(normalizedTitle)
                }
                if (!recordMap.containsKey("createdAt")) {
                    recordMap["createdAt"] = JsonPrimitive(Instant.now().toString())
                }
                val updated = putSelfRecord(
                    collection = "app.bsky.actor.link",
                    rkey = rkey,
                    record = JsonObject(recordMap),
                    swapRecord = existingRecord?.cid,
                )
                refs += StrongRef(uri = updated.uri, cid = updated.cid)
            }
        }

        val keptUris = refs.map { it.uri }.toSet()
        val removedUris = originalLinks
            .map { it.uri }
            .filter { it.isNotBlank() && it !in keptUris }

        return refs to removedUris
    }

    suspend fun deleteRemovedProfileLinks(removedUris: List<String>) {
        removedUris.forEach { uri ->
            runCatching {
                deleteRecord(collection = "app.bsky.actor.link", recordUri = uri)
            }
        }
    }

    private suspend fun getSelfRecordOrNull(collection: String, rkey: String): GetRecordResponse? {
        return try {
            executeAuthorized<GetRecordResponse> { session ->
                httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.getRecord") {
                    applyAuth(session)
                    parameter("repo", session.did)
                    parameter("collection", collection)
                    parameter("rkey", rkey)
                }
            }
        } catch (e: AtProtoException) {
            if (e.reason == AtProtoErrorReason.HTTP_ERROR || e.statusCode == 400 || e.statusCode == 404) {
                null
            } else {
                throw e
            }
        }
    }

    private suspend fun putSelfRecord(
        collection: String,
        rkey: String,
        record: JsonObject,
        swapRecord: String? = null,
    ): CreateRecordResponse {
        return executeAuthorized { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.putRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    PutRecordRequest(
                        repo = session.did,
                        collection = collection,
                        rkey = rkey,
                        record = record,
                        swapRecord = swapRecord,
                    ),
                )
            }
        }
    }

    private suspend fun deleteRecord(collection: String, recordUri: String) {
        val rkey = recordUri.substringAfterLast('/')
        executeAuthorized<Unit> { session ->
            httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.deleteRecord") {
                applyAuth(session)
                contentType(ContentType.Application.Json)
                setBody(
                    DeleteRecordRequest(
                        repo = session.did,
                        collection = collection,
                        rkey = rkey,
                    ),
                )
            }
        }
    }

    private suspend inline fun <reified T> executeAuthorized(
        accountDid: String? = null,
        crossinline block: suspend (UserSession) -> HttpResponse,
    ): T {
        val current = if (accountDid != null) {
            sessionStore.getAccount(accountDid)
        } else {
            sessionStore.getSession()
        } ?: throw AtProtoException(
            message = "No active login session found.",
            reason = AtProtoErrorReason.NO_SESSION,
        )
        if (current.isSessionExpired || current.accessJwt.isBlank()) {
            throw AtProtoException(
                message = "Your session has expired. Please sign in again.",
                reason = AtProtoErrorReason.SESSION_EXPIRED,
            )
        }

        var response = block(current)
        if (current.authType == AuthType.OAUTH) {
            val requestUrl = runCatching { response.call.request.url.toString() }.getOrDefault(current.serviceUrl)
            val returnedNonce = updateDPoPNonce(requestUrl, response)
            if (!response.status.isSuccess() && returnedNonce != null) {
                val nonceCheckBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
                if (nonceCheckBody.contains("use_dpop_nonce", ignoreCase = true)) {
                    response = block(current)
                    updateDPoPNonce(requestUrl, response)
                }
            }
        }
        if (response.status.isSuccess()) {
            return decodeSuccess(response)
        }
        val errorBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
        if (shouldRefreshToken(response.status, errorBody)) {
            val refreshed = refreshSession(current.did, current.accessJwt)
            val retried = block(refreshed)
            if (refreshed.authType == AuthType.OAUTH) {
                val retryUrl = runCatching { retried.call.request.url.toString() }.getOrDefault(refreshed.serviceUrl)
                updateDPoPNonce(retryUrl, retried)
            }
            return decodeOrThrow(retried)
        }
        throw buildAtProtoException(response.status.value, errorBody)
    }

    @PublishedApi
    internal fun shouldRefreshToken(status: HttpStatusCode, rawBody: String): Boolean {
        if (status == HttpStatusCode.Unauthorized) return true
        if (status != HttpStatusCode.BadRequest) return false
        val apiError = runCatching {
            json.decodeFromString<AtProtoErrorResponse>(rawBody)
        }.getOrNull()
        return apiError?.error.equals("ExpiredToken", ignoreCase = true) ||
                apiError?.message?.contains("expired", ignoreCase = true) == true
    }

    private suspend fun refreshSession(
        accountDid: String,
        expiredAccessJwt: String,
    ): UserSession {
        return refreshMutex.withLock {
            val latest = sessionStore.getAccount(accountDid)
                ?: throw AtProtoException(
                    message = "No active login session found.",
                    reason = AtProtoErrorReason.NO_SESSION,
                )

            // 別コルーチンがすでにリフレッシュ済みなら再発行しない
            if (latest.accessJwt != expiredAccessJwt && !latest.isSessionExpired && latest.accessJwt.isNotBlank()) {
                return@withLock latest
            }
            if (latest.isSessionExpired || latest.refreshJwt.isBlank()) {
                sessionStore.markSessionExpired(accountDid)
                throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }

            if (latest.authType == AuthType.OAUTH) {
                val updated = runCatching { oAuthClient.refreshOAuthSession(latest) }
                    .getOrElse { error ->
                        sessionStore.markSessionExpired(accountDid)
                        throw (error as? AtProtoException) ?: AtProtoException(
                            message = "Your session has expired. Please sign in again.",
                            reason = AtProtoErrorReason.SESSION_EXPIRED,
                        )
                    }
                sessionStore.updateAccount(updated)
                return@withLock updated
            }

            val response = httpClient.post("${latest.serviceUrl}/xrpc/com.atproto.server.refreshSession") {
                bearerAuth(latest.refreshJwt)
            }
            if (!response.status.isSuccess()) {
                sessionStore.markSessionExpired(accountDid)
                throw AtProtoException(
                    message = "Your session has expired. Please sign in again.",
                    statusCode = response.status.value,
                    reason = AtProtoErrorReason.SESSION_EXPIRED,
                )
            }
            val refreshed: SessionResponse = response.body()
            val updated = latest.copy(
                did = refreshed.did,
                handle = refreshed.handle,
                accessJwt = refreshed.accessJwt,
                refreshJwt = refreshed.refreshJwt,
                serviceUrl = refreshed.didDoc?.extractPdsUrl() ?: latest.serviceUrl,
                isSessionExpired = false,
            )
            sessionStore.updateAccount(updated)
            updated
        }
    }

    private suspend inline fun <reified T> decodeSuccess(response: HttpResponse): T {
        return if (T::class == Unit::class) {
            Unit as T
        } else {
            response.body()
        }
    }

    private suspend inline fun <reified T> decodeOrThrow(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return decodeSuccess(response)
        }
        val rawBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
        throw buildAtProtoException(response.status.value, rawBody)
    }

    @PublishedApi
    internal fun buildAtProtoException(statusCode: Int, rawBody: String): AtProtoException {
        val apiError = runCatching {
            json.decodeFromString<AtProtoErrorResponse>(rawBody)
        }.getOrNull()
        val apiMessage = apiError?.message ?: apiError?.error
        return AtProtoException(
            message = apiMessage ?: "Network error ($statusCode)",
            errorCode = apiError?.error,
            statusCode = statusCode,
            reason = if (apiMessage == null) AtProtoErrorReason.HTTP_ERROR else null,
        )
    }

    companion object {
        fun normalizeServiceUrl(url: String): String {
            val trimmed = url.trim().removeSuffix("/")
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
