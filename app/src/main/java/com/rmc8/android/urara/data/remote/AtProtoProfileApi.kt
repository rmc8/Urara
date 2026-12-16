package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.CreateRecordRequest
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.FollowRecord
import com.rmc8.android.urara.data.remote.model.GetActorFeedsResponse
import com.rmc8.android.urara.data.remote.model.GetActorStarterPacksResponse
import com.rmc8.android.urara.data.remote.model.GetFollowersResponse
import com.rmc8.android.urara.data.remote.model.GetFollowsResponse
import com.rmc8.android.urara.data.remote.model.GetLikesResponse
import com.rmc8.android.urara.data.remote.model.GetListResponse
import com.rmc8.android.urara.data.remote.model.GetListsResponse
import com.rmc8.android.urara.data.remote.model.GetListsWithMembershipResponse
import com.rmc8.android.urara.data.remote.model.GetQuotesResponse
import com.rmc8.android.urara.data.remote.model.GetRepostedByResponse
import com.rmc8.android.urara.data.remote.model.GetStarterPackResponse
import com.rmc8.android.urara.data.remote.model.ProfileLink
import com.rmc8.android.urara.data.remote.model.ProfileLinkUpdate
import com.rmc8.android.urara.data.remote.model.StarterPackView
import com.rmc8.android.urara.data.remote.model.StrongRef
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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant

internal class AtProtoProfileApi(
    private val t: AtProtoTransport,
) {
    suspend fun getProfile(actor: String): AuthorProfile =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.actor.getProfile") {
                applyAuth(t, session)
                parameter("actor", actor)
            }
        }

    suspend fun getAuthorFeed(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
        filter: String? = null,
    ): TimelineResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getAuthorFeed") {
                applyAuth(t, session)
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

    suspend fun getLists(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetListsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getLists") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getActorFeeds(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetActorFeedsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getActorFeeds") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getActorStarterPacks(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetActorStarterPacksResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getActorStarterPacks") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getStarterPack(starterPackUri: String): StarterPackView {
        val response: GetStarterPackResponse =
            t.executeAuthorized { session ->
                t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getStarterPack") {
                    applyAuth(t, session)
                    parameter("starterPack", starterPackUri)
                }
            }
        return response.starterPack
    }

    suspend fun getList(
        listUri: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetListResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getList") {
                applyAuth(t, session)
                parameter("list", listUri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getListsWithMembership(
        actor: String,
        cursor: String? = null,
        limit: Int = 50,
    ): GetListsWithMembershipResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getListsWithMembership") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun listOwnListItemsForSubject(subjectDid: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        var cursor: String? = null
        repeat(5) {
            val response: JsonObject =
                t.executeAuthorized { session ->
                    t.httpClient.get("${session.serviceUrl}/xrpc/com.atproto.repo.listRecords") {
                        applyAuth(t, session)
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

    suspend fun addListItem(
        listUri: String,
        subjectDid: String,
    ): CreateRecordResponse {
        val record =
            buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.graph.listitem"))
                put("subject", JsonPrimitive(subjectDid))
                put("list", JsonPrimitive(listUri))
                put("createdAt", JsonPrimitive(Instant.now().toString()))
            }
        return t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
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
        t.deleteRecord(collection = "app.bsky.graph.listitem", recordUri = listItemUri)
    }

    suspend fun createList(
        name: String,
        purpose: String = "app.bsky.graph.defs#curatelist",
        description: String? = null,
    ): CreateRecordResponse {
        val record =
            buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.graph.list"))
                put("purpose", JsonPrimitive(purpose))
                put("name", JsonPrimitive(name.trim()))
                if (!description.isNullOrBlank()) {
                    put("description", JsonPrimitive(description.trim()))
                }
                put("createdAt", JsonPrimitive(Instant.now().toString()))
            }
        return t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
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
        val rkey = AtUri.rkeyOf(listUri) ?: error("Invalid list URI: $listUri")
        val existing = t.getSelfRecordOrNull(collection = "app.bsky.graph.list", rkey = rkey)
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
        return t.putSelfRecord(
            collection = "app.bsky.graph.list",
            rkey = rkey,
            record = JsonObject(recordMap),
            swapRecord = existing?.cid,
        )
    }

    suspend fun deleteList(listUri: String) {
        t.deleteRecord(collection = "app.bsky.graph.list", recordUri = listUri)
    }

    suspend fun createStarterPack(
        name: String,
        description: String?,
    ): CreateRecordResponse {
        val listResponse =
            createList(
                name = name,
                purpose = "app.bsky.graph.defs#referencelist",
                description = description,
            )
        val record =
            buildJsonObject {
                put($$"$type", JsonPrimitive("app.bsky.graph.starterpack"))
                put("name", JsonPrimitive(name.trim()))
                put("list", JsonPrimitive(listResponse.uri))
                if (!description.isNullOrBlank()) {
                    put("description", JsonPrimitive(description.trim()))
                }
                put("createdAt", JsonPrimitive(Instant.now().toString()))
            }
        return t.executeAuthorized { session ->
            t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                applyAuth(t, session)
                contentType(ContentType.Application.Json)
                setBody(
                    CreateRecordRequest(
                        repo = session.did,
                        collection = "app.bsky.graph.starterpack",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun follow(subjectDid: String): CreateRecordResponse {
        val record =
            t.json
                .encodeToJsonElement(
                    FollowRecord(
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
                        collection = "app.bsky.graph.follow",
                        record = record,
                    ),
                )
            }
        }
    }

    suspend fun unfollow(followUri: String) {
        t.deleteRecord(collection = "app.bsky.graph.follow", recordUri = followUri)
    }

    suspend fun getFollowers(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetFollowersResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getFollowers") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getFollows(
        actor: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetFollowsResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.graph.getFollows") {
                applyAuth(t, session)
                parameter("actor", actor)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getLikes(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetLikesResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getLikes") {
                applyAuth(t, session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getRepostedBy(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetRepostedByResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getRepostedBy") {
                applyAuth(t, session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
        }

    suspend fun getQuotes(
        uri: String,
        cursor: String? = null,
        limit: Int = 30,
    ): GetQuotesResponse =
        t.executeAuthorized { session ->
            t.httpClient.get("${session.serviceUrl}/xrpc/app.bsky.feed.getQuotes") {
                applyAuth(t, session)
                parameter("uri", uri)
                parameter("limit", limit)
                if (cursor != null) {
                    parameter("cursor", cursor)
                }
            }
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
        val existing = t.getSelfRecordOrNull(collection = "app.bsky.actor.profile", rkey = "self")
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
                recordMap["links"] =
                    buildJsonArray {
                        linkRefs.forEach { ref ->
                            add(t.json.encodeToJsonElement(ref))
                        }
                    }
            }
        }

        return t.putSelfRecord(
            collection = "app.bsky.actor.profile",
            rkey = "self",
            record = JsonObject(recordMap),
            swapRecord = existing?.cid,
        )
    }

    suspend fun setPinnedPost(postRef: StrongRef?): CreateRecordResponse {
        val existing = t.getSelfRecordOrNull(collection = "app.bsky.actor.profile", rkey = "self")
        val recordMap = existing?.value?.toMutableMap() ?: mutableMapOf()
        recordMap[$$"$type"] = JsonPrimitive("app.bsky.actor.profile")
        if (postRef == null) {
            recordMap.remove("pinnedPost")
        } else {
            recordMap["pinnedPost"] = t.json.encodeToJsonElement(postRef)
        }
        return t.putSelfRecord(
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
                val record =
                    buildJsonObject {
                        put($$"$type", JsonPrimitive("app.bsky.actor.link"))
                        put("url", JsonPrimitive(normalizedUrl))
                        if (normalizedTitle.isNotEmpty()) {
                            put("title", JsonPrimitive(normalizedTitle))
                        }
                        put("createdAt", JsonPrimitive(Instant.now().toString()))
                    }
                val created =
                    t.executeAuthorized<CreateRecordResponse> { session ->
                        t.httpClient.post("${session.serviceUrl}/xrpc/com.atproto.repo.createRecord") {
                            applyAuth(t, session)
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
                val changed =
                    original == null ||
                        original.url != normalizedUrl ||
                        original.title != normalizedTitle
                if (!changed && original.cid.isNotBlank()) {
                    refs += StrongRef(uri = existingUri, cid = original.cid)
                    return@forEach
                }

                val rkey = AtUri.rkeyOf(existingUri) ?: return@forEach
                val existingRecord = t.getSelfRecordOrNull("app.bsky.actor.link", rkey)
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
                val updated =
                    t.putSelfRecord(
                        collection = "app.bsky.actor.link",
                        rkey = rkey,
                        record = JsonObject(recordMap),
                        swapRecord = existingRecord?.cid,
                    )
                refs += StrongRef(uri = updated.uri, cid = updated.cid)
            }
        }

        val keptUris = refs.map { it.uri }.toSet()
        val removedUris =
            originalLinks
                .map { it.uri }
                .filter { it.isNotBlank() && it !in keptUris }

        return refs to removedUris
    }

    suspend fun deleteRemovedProfileLinks(removedUris: List<String>) {
        removedUris.forEach { uri ->
            runCatching {
                t.deleteRecord(collection = "app.bsky.actor.link", recordUri = uri)
            }
        }
    }
}
