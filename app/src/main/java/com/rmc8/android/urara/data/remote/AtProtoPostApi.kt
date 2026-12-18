package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.BuildConfig
import com.rmc8.android.urara.data.remote.model.CreateBookmarkRequest
import com.rmc8.android.urara.data.remote.model.CreateRecordRequest
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.CreateReportRequest
import com.rmc8.android.urara.data.remote.model.DeleteBookmarkRequest
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.GetBookmarksResponse
import com.rmc8.android.urara.data.remote.model.LikeRecord
import com.rmc8.android.urara.data.remote.model.LinkAssociatedRef
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.data.remote.model.NewPostRecord
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.data.remote.model.RepostRecord
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.data.remote.model.UploadBlobResponse
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant

private val URARA_USER_AGENT = "Urara/${BuildConfig.VERSION_NAME} (Android; +https://urara.rmc-8.com)"

internal class AtProtoPostApi(
    private val t: AtProtoTransport,
) {
    suspend fun getBookmarks(
        cursor: String? = null,
        limit: Int = 30,
    ): Pair<List<PostView>, String?> {
        val response: GetBookmarksResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.bookmark.getBookmarks") {
                    applyAuth(t, session)
                    parameter("limit", limit)
                    if (cursor != null) {
                        parameter("cursor", cursor)
                    }
                }
            }
        val posts =
            response.bookmarks.mapNotNull { bookmark ->
                val obj = bookmark.item ?: return@mapNotNull null
                if (obj["uri"] == null || obj["author"] == null) return@mapNotNull null
                runCatching { t.json.decodeFromJsonElement(PostView.serializer(), obj) }.getOrNull()
            }
        return posts to response.cursor
    }

    suspend fun createBookmark(
        uri: String,
        cid: String,
    ) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.bookmark.createBookmark") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(CreateBookmarkRequest(uri = uri, cid = cid))
            }
        }
    }

    suspend fun deleteBookmark(uri: String) {
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/app.bsky.bookmark.deleteBookmark") {
                applyAuth(t, session)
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
        val subject =
            buildJsonObject {
                put("\$type", JsonPrimitive("com.atproto.repo.strongRef"))
                put("uri", JsonPrimitive(uri))
                put("cid", JsonPrimitive(cid))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.moderation.createReport") {
                applyAuth(t, session)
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
        val subject =
            buildJsonObject {
                put("\$type", JsonPrimitive("com.atproto.admin.defs#repoRef"))
                put("did", JsonPrimitive(did))
            }
        t.executeAuthorized<Unit> { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.moderation.createReport") {
                applyAuth(t, session)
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

    suspend fun uploadBlob(
        bytes: ByteArray,
        mimeType: String,
        accountDid: String? = null,
    ): JsonObject {
        val response: UploadBlobResponse =
            t.executeAuthorized(accountDid = accountDid) { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.uploadBlob") {
                    applyAuth(t, session)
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
        val targetSession =
            (
                if (accountDid != null) {
                    t.sessionStore.getAccount(accountDid)
                } else {
                    t.sessionStore.getSession()
                }
            ) ?: throw AtProtoException(
                message = "No active login session found.",
                reason = AtProtoErrorReason.NO_SESSION,
            )
        val pdsHost = java.net.URI(targetSession.serviceUrl).host ?: "bsky.social"
        val exp = (System.currentTimeMillis() / 1000L) + 1800L
        val serviceAuth: JsonObject =
            t.executeAuthorized(accountDid = accountDid) { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.server.getServiceAuth") {
                    applyAuth(t, session)
                    parameter("aud", "did:web:$pdsHost")
                    parameter("lxm", "com.atproto.repo.uploadBlob")
                    parameter("exp", exp)
                }
            }
        val token =
            serviceAuth["token"]?.jsonPrimitive?.contentOrNull
                ?: throw AtProtoException("Failed to obtain video upload service token")

        val uploadResponse =
            t.httpClient.post("https://video.bsky.app/xrpc/app.bsky.video.uploadVideo") {
                bearerAuth(token)
                parameter("did", targetSession.did)
                parameter("name", fileName)
                contentType(ContentType.parse(mimeType))
                setBody(bytes)
            }
        if (!uploadResponse.status.isSuccess() && uploadResponse.status != HttpStatusCode.Conflict) {
            val err = runCatching { uploadResponse.bodyAsText() }.getOrNull().orEmpty()
            throw t.buildAtProtoException(uploadResponse.status.value, err)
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
            val statusResponse =
                t.httpClient.get("https://video.bsky.app/xrpc/app.bsky.video.getJobStatus") {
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
            val response =
                t.httpClient.get(url) {
                    header(HttpHeaders.UserAgent, URARA_USER_AGENT)
                }
            if (!response.status.isSuccess()) return@runCatching null
            val html = response.bodyAsText().take(200_000)
            val parsed = LinkMetadataParser.parse(url, html)
            val refs =
                if (parsed.standardSiteUris.isEmpty()) {
                    emptyList()
                } else {
                    resolveStandardSiteRefs(url)
                }
            parsed.copy(associatedRefs = refs)
        }.getOrNull()
    }

    // Standard.site enhanced embeds need strongRefs (uri + cid) in the embed's
    // associatedRefs. The HTML only carries the AT-URI, so ask cardyb (the same
    // resolver the Bluesky app uses for link cards) for the CIDs.
    private suspend fun resolveStandardSiteRefs(url: String): List<LinkAssociatedRef> {
        return runCatching {
            val response =
                t.httpClient.get("https://cardyb.bsky.app/v1/extract") {
                    header(HttpHeaders.UserAgent, URARA_USER_AGENT)
                    parameter("url", url)
                }
            if (!response.status.isSuccess()) return@runCatching emptyList()
            val root = Json.parseToJsonElement(response.bodyAsText()).jsonObject
            val refs =
                root["view"]
                    ?.jsonObject
                    ?.get("external")
                    ?.jsonObject
                    ?.get("associatedRefs")
                    ?.jsonArray
                    ?: root["associated_refs"]?.jsonArray
                    ?: return@runCatching emptyList()
            refs.mapNotNull { element ->
                val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
                val uri = obj["uri"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val cid = obj["cid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                if (uri.startsWith("at://")) LinkAssociatedRef(uri, cid) else null
            }
        }.getOrDefault(emptyList())
    }

    suspend fun downloadBytes(
        url: String,
        maxBytes: Int = 950_000,
    ): Pair<ByteArray, String>? {
        return runCatching {
            val response = t.httpClient.get(url)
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
        val record =
            t.json
                .encodeToJsonElement(
                    NewPostRecord(
                        text = text,
                        createdAt = Instant.now().toString(),
                        facets = facets.takeIf { it.isNotEmpty() },
                        reply = reply,
                        embed = embed,
                        langs = langs.takeIf { it.isNotEmpty() },
                    ),
                ).jsonObject

        return t.executeAuthorized(accountDid = accountDid) { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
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
        val allowRules =
            buildJsonArray {
                when (restriction) {
                    ReplyRestriction.FOLLOWING -> {
                        add(
                            buildJsonObject {
                                put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#followingRule"))
                            },
                        )
                    }

                    ReplyRestriction.FOLLOWERS -> {
                        add(
                            buildJsonObject {
                                put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#followerRule"))
                            },
                        )
                    }

                    ReplyRestriction.MENTIONED -> {
                        add(
                            buildJsonObject {
                                put($$"$type", JsonPrimitive("app.bsky.feed.threadgate#mentionRule"))
                            },
                        )
                    }

                    ReplyRestriction.NOBODY, ReplyRestriction.EVERYONE -> {
                        Unit
                    }
                }
            }
        val record =
            buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.feed.threadgate"))
                put("post", JsonPrimitive(postUri))
                put("allow", allowRules)
                put("createdAt", JsonPrimitive(Instant.now().toString()))
            }
        val rkey = AtUri.rkeyOf(postUri) ?: return
        t.executeAuthorized<CreateRecordResponse>(accountDid = accountDid) { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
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
        val record =
            buildJsonObject {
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
        val rkey = AtUri.rkeyOf(postUri) ?: return
        t.executeAuthorized<CreateRecordResponse>(accountDid = accountDid) { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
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

    suspend fun editPost(
        postUri: String,
        text: String,
        facets: List<Facet> = emptyList(),
    ): CreateRecordResponse {
        val parsed = AtUri.parse(postUri)
        val rkey = parsed?.rkey
        if (parsed == null || rkey == null || parsed.collection != "app.bsky.feed.post") {
            throw AtProtoException(
                message = "Invalid post URI.",
                reason = AtProtoErrorReason.HTTP_ERROR,
            )
        }
        val session =
            t.sessionStore.getSession()
                ?: throw AtProtoException(
                    message = "No active login session found.",
                    reason = AtProtoErrorReason.NO_SESSION,
                )
        if (parsed.authority != session.did) {
            throw AtProtoException(
                message = "Cannot edit another account's post.",
                reason = AtProtoErrorReason.HTTP_ERROR,
            )
        }
        val current =
            t.getSelfRecordOrNull(collection = "app.bsky.feed.post", rkey = rkey)
                ?: throw AtProtoException(
                    message = "Post record not found.",
                    reason = AtProtoErrorReason.HTTP_ERROR,
                )
        val updated = buildEditedPostRecord(current.value, text, facets, t.json)
        return t.putSelfRecord(
            collection = "app.bsky.feed.post",
            rkey = rkey,
            record = updated,
            swapRecord = current.cid,
        )
    }

    suspend fun deletePost(postUri: String) {
        t.deleteRecord(collection = "app.bsky.feed.post", recordUri = postUri)
    }

    suspend fun likePost(
        uri: String,
        cid: String,
    ): CreateRecordResponse {
        val record =
            t.json
                .encodeToJsonElement(
                    LikeRecord(
                        subject = StrongRef(uri = uri, cid = cid),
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
                        collection = "app.bsky.feed.like",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unlikePost(likeUri: String) {
        t.deleteRecord(collection = "app.bsky.feed.like", recordUri = likeUri)
    }

    suspend fun repost(
        uri: String,
        cid: String,
    ): CreateRecordResponse {
        val record =
            t.json
                .encodeToJsonElement(
                    RepostRecord(
                        subject = StrongRef(uri = uri, cid = cid),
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
                        collection = "app.bsky.feed.repost",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unrepost(repostUri: String) {
        t.deleteRecord(collection = "app.bsky.feed.repost", recordUri = repostUri)
    }

    suspend fun toggleStandardSiteReaction(
        subjectUri: String,
        isPublication: Boolean,
        currentReactionUri: String?,
    ): String? {
        val collection =
            if (isPublication) {
                "site.standard.graph.subscription"
            } else {
                "site.standard.graph.recommend"
            }
        if (currentReactionUri != null) {
            t.deleteRecord(collection = collection, recordUri = currentReactionUri)
            return null
        }
        val subjectKey = if (isPublication) "publication" else "document"
        val createdAt = Instant.now().toString()
        val response: CreateRecordResponse =
            t.executeAuthorized { session ->
                t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                    applyAuth(t, session)
                    contentType(ContentType.Application.Json)
                    setBody(
                        buildJsonObject {
                            put("repo", kotlinx.serialization.json.JsonPrimitive(session.did))
                            put("collection", kotlinx.serialization.json.JsonPrimitive(collection))
                            put(
                                "record",
                                buildJsonObject {
                                    put("\$type", kotlinx.serialization.json.JsonPrimitive(collection))
                                    put(subjectKey, kotlinx.serialization.json.JsonPrimitive(subjectUri))
                                    put("createdAt", kotlinx.serialization.json.JsonPrimitive(createdAt))
                                },
                            )
                        },
                    )
                }
            }
        return response.uri
    }
}
