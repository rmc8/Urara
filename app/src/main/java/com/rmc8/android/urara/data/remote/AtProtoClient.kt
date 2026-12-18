package com.rmc8.android.urara.data.remote

import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.model.AppPasswordInfo
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.ContentModerationPrefs
import com.rmc8.android.urara.data.remote.model.ConvoView
import com.rmc8.android.urara.data.remote.model.CreateAppPasswordResponse
import com.rmc8.android.urara.data.remote.model.CreateRecordResponse
import com.rmc8.android.urara.data.remote.model.Facet
import com.rmc8.android.urara.data.remote.model.FeedAndThreadPrefs
import com.rmc8.android.urara.data.remote.model.FeedViewPrefs
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.GetActorFeedsResponse
import com.rmc8.android.urara.data.remote.model.GetActorStarterPacksResponse
import com.rmc8.android.urara.data.remote.model.GetBlocksResponse
import com.rmc8.android.urara.data.remote.model.GetFollowersResponse
import com.rmc8.android.urara.data.remote.model.GetFollowsResponse
import com.rmc8.android.urara.data.remote.model.GetLikesResponse
import com.rmc8.android.urara.data.remote.model.GetListResponse
import com.rmc8.android.urara.data.remote.model.GetListsResponse
import com.rmc8.android.urara.data.remote.model.GetListsWithMembershipResponse
import com.rmc8.android.urara.data.remote.model.GetMessagesResponse
import com.rmc8.android.urara.data.remote.model.GetMutesResponse
import com.rmc8.android.urara.data.remote.model.GetPopularFeedGeneratorsResponse
import com.rmc8.android.urara.data.remote.model.GetQuotesResponse
import com.rmc8.android.urara.data.remote.model.GetRepostedByResponse
import com.rmc8.android.urara.data.remote.model.LabelerViewInfo
import com.rmc8.android.urara.data.remote.model.LinkPreview
import com.rmc8.android.urara.data.remote.model.ListConvosResponse
import com.rmc8.android.urara.data.remote.model.MutedWord
import com.rmc8.android.urara.data.remote.model.NotificationPreferencesBody
import com.rmc8.android.urara.data.remote.model.NotificationsResponse
import com.rmc8.android.urara.data.remote.model.PostEditTarget
import com.rmc8.android.urara.data.remote.model.PostThreadResponse
import com.rmc8.android.urara.data.remote.model.PostView
import com.rmc8.android.urara.data.remote.model.ProfileLink
import com.rmc8.android.urara.data.remote.model.ProfileLinkUpdate
import com.rmc8.android.urara.data.remote.model.PutNotificationPreferencesV2Request
import com.rmc8.android.urara.data.remote.model.ReplyRef
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.data.remote.model.SavedFeedPrefItem
import com.rmc8.android.urara.data.remote.model.SearchActorsResponse
import com.rmc8.android.urara.data.remote.model.SearchPostsResponse
import com.rmc8.android.urara.data.remote.model.SessionResponse
import com.rmc8.android.urara.data.remote.model.StarterPackView
import com.rmc8.android.urara.data.remote.model.StrongRef
import com.rmc8.android.urara.data.remote.model.ThreadViewPrefs
import com.rmc8.android.urara.data.remote.model.TimelineResponse
import com.rmc8.android.urara.data.remote.oauth.AtProtoOAuthClient
import io.ktor.client.HttpClient
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.time.Instant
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
class AtProtoClient
    @Inject
    constructor(
        httpClient: HttpClient,
        sessionStore: SessionStore,
        json: Json,
        oAuthClient: AtProtoOAuthClient,
    ) {
        constructor(
            httpClient: HttpClient,
            sessionStore: SessionStore,
            json: Json,
        ) : this(httpClient, sessionStore, json, AtProtoOAuthClient(httpClient, json))

        private val transport = AtProtoTransport(httpClient, sessionStore, json, oAuthClient)
        private val sessionApi = AtProtoSessionApi(transport)
        private val profileApi = AtProtoProfileApi(transport)
        private val feedApi = AtProtoFeedApi(transport)
        private val postApi = AtProtoPostApi(transport)
        private val chatApi = AtProtoChatApi(transport)
        private val notificationApi = AtProtoNotificationApi(transport)
        private val settingsApi = AtProtoSettingsApi(transport)

        internal fun shouldRefreshToken(
            status: HttpStatusCode,
            rawBody: String,
        ): Boolean = transport.shouldRefreshToken(status, rawBody)

        @PublishedApi
        internal fun buildAtProtoException(
            statusCode: Int,
            rawBody: String,
        ): AtProtoException = transport.buildAtProtoException(statusCode, rawBody)

        suspend fun createSession(
            serviceUrl: String,
            identifier: String,
            appPassword: String,
        ): SessionResponse = sessionApi.createSession(serviceUrl, identifier, appPassword)

        suspend fun getProfile(actor: String): AuthorProfile = profileApi.getProfile(actor)

        suspend fun getAuthorFeed(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
            filter: String? = null,
        ): TimelineResponse = profileApi.getAuthorFeed(actor, cursor, limit, filter)

        suspend fun getLists(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetListsResponse = profileApi.getLists(actor, cursor, limit)

        suspend fun getActorFeeds(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetActorFeedsResponse = profileApi.getActorFeeds(actor, cursor, limit)

        suspend fun getActorStarterPacks(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetActorStarterPacksResponse = profileApi.getActorStarterPacks(actor, cursor, limit)

        suspend fun getStarterPack(starterPackUri: String): StarterPackView = profileApi.getStarterPack(starterPackUri)

        suspend fun getList(
            listUri: String,
            cursor: String? = null,
            limit: Int = 50,
        ): GetListResponse = profileApi.getList(listUri, cursor, limit)

        suspend fun getListsWithMembership(
            actor: String,
            cursor: String? = null,
            limit: Int = 50,
        ): GetListsWithMembershipResponse = profileApi.getListsWithMembership(actor, cursor, limit)

        suspend fun listOwnListItemsForSubject(subjectDid: String): Map<String, String> = profileApi.listOwnListItemsForSubject(subjectDid)

        suspend fun addListItem(
            listUri: String,
            subjectDid: String,
        ): CreateRecordResponse = profileApi.addListItem(listUri, subjectDid)

        suspend fun removeListItem(listItemUri: String) = profileApi.removeListItem(listItemUri)

        suspend fun createList(
            name: String,
            purpose: String = "app.bsky.graph.defs#curatelist",
            description: String? = null,
        ): CreateRecordResponse = profileApi.createList(name, purpose, description)

        suspend fun createStarterPack(
            name: String,
            description: String? = null,
        ): CreateRecordResponse = profileApi.createStarterPack(name, description)

        suspend fun updateList(
            listUri: String,
            name: String,
            purpose: String,
            description: String? = null,
        ): CreateRecordResponse = profileApi.updateList(listUri, name, purpose, description)

        suspend fun deleteList(listUri: String) = profileApi.deleteList(listUri)

        suspend fun follow(subjectDid: String): CreateRecordResponse = profileApi.follow(subjectDid)

        suspend fun unfollow(followUri: String) = profileApi.unfollow(followUri)

        suspend fun muteActor(actor: String) = settingsApi.muteActor(actor)

        suspend fun unmuteActor(actor: String) = settingsApi.unmuteActor(actor)

        suspend fun muteThread(rootUri: String) = settingsApi.muteThread(rootUri)

        suspend fun unmuteThread(rootUri: String) = settingsApi.unmuteThread(rootUri)

        suspend fun getHiddenPosts(): Set<String> = settingsApi.getHiddenPosts()

        suspend fun hidePost(postUri: String): Set<String> = settingsApi.hidePost(postUri)

        suspend fun blockActor(subjectDid: String): CreateRecordResponse = settingsApi.blockActor(subjectDid)

        suspend fun unblockActor(blockUri: String) = settingsApi.unblockActor(blockUri)

        suspend fun getMutes(
            cursor: String? = null,
            limit: Int = 50,
        ): GetMutesResponse = settingsApi.getMutes(cursor, limit)

        suspend fun getBlocks(
            cursor: String? = null,
            limit: Int = 50,
        ): GetBlocksResponse = settingsApi.getBlocks(cursor, limit)

        suspend fun getMutedWords(): List<MutedWord> = settingsApi.getMutedWords()

        suspend fun addMutedWord(word: String): List<MutedWord> = settingsApi.addMutedWord(word)

        suspend fun removeMutedWord(idOrValue: String): List<MutedWord> = settingsApi.removeMutedWord(idOrValue)

        suspend fun getContentModerationPrefs(): ContentModerationPrefs = settingsApi.getContentModerationPrefs()

        suspend fun setAdultContentEnabled(enabled: Boolean) = settingsApi.setAdultContentEnabled(enabled)

        suspend fun setContentLabelVisibility(
            label: String,
            visibility: String,
        ) = settingsApi.setContentLabelVisibility(label, visibility)

        suspend fun getFeedAndThreadPrefs(): FeedAndThreadPrefs = settingsApi.getFeedAndThreadPrefs()

        suspend fun updateFeedViewPrefs(prefs: FeedViewPrefs) = settingsApi.updateFeedViewPrefs(prefs)

        suspend fun updateThreadViewPrefs(prefs: ThreadViewPrefs) = settingsApi.updateThreadViewPrefs(prefs)

        suspend fun getChatDeclarationAllowIncoming(): String = chatApi.getChatDeclarationAllowIncoming()

        suspend fun setChatDeclarationAllowIncoming(allowIncoming: String) = chatApi.setChatDeclarationAllowIncoming(allowIncoming)

        suspend fun listAppPasswords(): List<AppPasswordInfo> = settingsApi.listAppPasswords()

        suspend fun createAppPassword(
            name: String,
            privileged: Boolean = false,
        ): CreateAppPasswordResponse = settingsApi.createAppPassword(name, privileged)

        suspend fun revokeAppPassword(name: String) = settingsApi.revokeAppPassword(name)

        suspend fun exportRepoCarBytes(): ByteArray = settingsApi.exportRepoCarBytes()

        suspend fun getNotificationPreferences(): NotificationPreferencesBody = notificationApi.getNotificationPreferences()

        suspend fun updateNotificationPreferences(request: PutNotificationPreferencesV2Request): NotificationPreferencesBody =
            notificationApi.updateNotificationPreferences(request)

        suspend fun getInterests(): List<String> = settingsApi.getInterests()

        suspend fun setInterests(tags: List<String>) = settingsApi.setInterests(tags)

        suspend fun getSubscribedLabelers(): List<LabelerViewInfo> = settingsApi.getSubscribedLabelers()

        suspend fun removeSubscribedLabeler(did: String) = settingsApi.removeSubscribedLabeler(did)

        suspend fun getBookmarks(
            cursor: String? = null,
            limit: Int = 30,
        ): Pair<List<PostView>, String?> = postApi.getBookmarks(cursor, limit)

        suspend fun createBookmark(
            uri: String,
            cid: String,
        ) = postApi.createBookmark(uri, cid)

        suspend fun deleteBookmark(uri: String) = postApi.deleteBookmark(uri)

        suspend fun createPostReport(
            uri: String,
            cid: String,
            reasonType: String,
            reason: String? = null,
        ) = postApi.createPostReport(uri, cid, reasonType, reason)

        suspend fun createAccountReport(
            did: String,
            reasonType: String,
            reason: String? = null,
        ) = postApi.createAccountReport(did, reasonType, reason)

        suspend fun toggleStandardSiteReaction(
            subjectUri: String,
            isPublication: Boolean,
            currentReactionUri: String?,
        ): String? = postApi.toggleStandardSiteReaction(subjectUri, isPublication, currentReactionUri)

        suspend fun listNotifications(
            cursor: String? = null,
            limit: Int = 30,
            reasons: List<String> = emptyList(),
        ): NotificationsResponse = notificationApi.listNotifications(cursor, limit, reasons)

        suspend fun getUnreadNotificationCount(): Int = notificationApi.getUnreadNotificationCount()

        suspend fun updateNotificationsSeen(seenAt: String = Instant.now().toString()) = notificationApi.updateNotificationsSeen(seenAt)

        suspend fun listConvos(
            cursor: String? = null,
            limit: Int = 30,
        ): ListConvosResponse = chatApi.listConvos(cursor, limit)

        suspend fun getConvoForMembers(memberDid: String): ConvoView = chatApi.getConvoForMembers(memberDid)

        suspend fun getConvoMessages(
            convoId: String,
            cursor: String? = null,
            limit: Int = 50,
        ): GetMessagesResponse = chatApi.getConvoMessages(convoId, cursor, limit)

        suspend fun sendConvoMessage(
            convoId: String,
            text: String,
        ): JsonObject = chatApi.sendConvoMessage(convoId, text)

        suspend fun markConvoRead(
            convoId: String,
            messageId: String? = null,
        ) = chatApi.markConvoRead(convoId, messageId)

        suspend fun getConvo(convoId: String): ConvoView = chatApi.getConvo(convoId)

        suspend fun acceptConvo(convoId: String) = chatApi.acceptConvo(convoId)

        suspend fun muteConvo(convoId: String): ConvoView = chatApi.muteConvo(convoId)

        suspend fun unmuteConvo(convoId: String): ConvoView = chatApi.unmuteConvo(convoId)

        suspend fun leaveConvo(convoId: String) = chatApi.leaveConvo(convoId)

        suspend fun addMessageReaction(
            convoId: String,
            messageId: String,
            value: String,
        ): JsonObject = chatApi.addMessageReaction(convoId, messageId, value)

        suspend fun removeMessageReaction(
            convoId: String,
            messageId: String,
            value: String,
        ): JsonObject = chatApi.removeMessageReaction(convoId, messageId, value)

        suspend fun deleteMessageForSelf(
            convoId: String,
            messageId: String,
        ) = chatApi.deleteMessageForSelf(convoId, messageId)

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
        ): SearchPostsResponse = feedApi.searchPosts(query, cursor, limit, sort, lang, author, domain, since, until)

        suspend fun searchActors(
            query: String,
            cursor: String? = null,
            limit: Int = 30,
        ): SearchActorsResponse = feedApi.searchActors(query, cursor, limit)

        suspend fun searchActorsTypeahead(
            query: String,
            limit: Int = 8,
        ): SearchActorsResponse = feedApi.searchActorsTypeahead(query, limit)

        suspend fun getListFeed(
            listUri: String,
            cursor: String? = null,
            limit: Int = 30,
        ): TimelineResponse = feedApi.getListFeed(listUri, cursor, limit)

        suspend fun getFollowers(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetFollowersResponse = profileApi.getFollowers(actor, cursor, limit)

        suspend fun getFollows(
            actor: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetFollowsResponse = profileApi.getFollows(actor, cursor, limit)

        suspend fun getLikes(
            uri: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetLikesResponse = profileApi.getLikes(uri, cursor, limit)

        suspend fun getRepostedBy(
            uri: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetRepostedByResponse = profileApi.getRepostedBy(uri, cursor, limit)

        suspend fun getQuotes(
            uri: String,
            cursor: String? = null,
            limit: Int = 30,
        ): GetQuotesResponse = profileApi.getQuotes(uri, cursor, limit)

        suspend fun getTimeline(
            cursor: String? = null,
            limit: Int = 30,
        ): TimelineResponse = feedApi.getTimeline(cursor, limit)

        suspend fun getFeed(
            feedUri: String,
            cursor: String? = null,
            limit: Int = 30,
        ): TimelineResponse = feedApi.getFeed(feedUri, cursor, limit)

        suspend fun getSavedFeedUris(pinnedOnly: Boolean = false): List<String> = feedApi.getSavedFeedUris(pinnedOnly)

        suspend fun getFeedGenerators(feedUris: List<String>): List<GeneratorView> = feedApi.getFeedGenerators(feedUris)

        suspend fun getSavedFeedItems(): List<SavedFeedPrefItem> = feedApi.getSavedFeedItems()

        suspend fun overwriteSavedFeedItems(items: List<SavedFeedPrefItem>) = feedApi.overwriteSavedFeedItems(items)

        suspend fun getPopularFeedGenerators(
            query: String? = null,
            cursor: String? = null,
            limit: Int = 20,
        ): GetPopularFeedGeneratorsResponse = feedApi.getPopularFeedGenerators(query, cursor, limit)

        suspend fun getPostThread(
            uri: String,
            depth: Int = 6,
            parentHeight: Int = 10,
        ): PostThreadResponse = feedApi.getPostThread(uri, depth, parentHeight)

        suspend fun getThreadgateRecord(postUri: String): JsonObject? = feedApi.getThreadgateRecord(postUri)

        suspend fun resolveHandle(
            handle: String,
            accountDid: String? = null,
        ): String? = sessionApi.resolveHandle(handle, accountDid)

        suspend fun uploadBlob(
            bytes: ByteArray,
            mimeType: String,
            accountDid: String? = null,
        ): JsonObject = postApi.uploadBlob(bytes, mimeType, accountDid)

        suspend fun uploadVideo(
            bytes: ByteArray,
            mimeType: String,
            fileName: String = "video.mp4",
            accountDid: String? = null,
        ): JsonObject = postApi.uploadVideo(bytes, mimeType, fileName, accountDid)

        suspend fun fetchLinkPreview(url: String): LinkPreview? = postApi.fetchLinkPreview(url)

        suspend fun downloadBytes(
            url: String,
            maxBytes: Int = 950_000,
        ): Pair<ByteArray, String>? = postApi.downloadBytes(url, maxBytes)

        suspend fun createPost(
            text: String,
            facets: List<Facet> = emptyList(),
            reply: ReplyRef? = null,
            embed: JsonObject? = null,
            langs: List<String> = emptyList(),
            accountDid: String? = null,
        ): CreateRecordResponse = postApi.createPost(text, facets, reply, embed, langs, accountDid)

        suspend fun createThreadgate(
            postUri: String,
            restriction: ReplyRestriction,
            accountDid: String? = null,
        ) = postApi.createThreadgate(postUri, restriction, accountDid)

        suspend fun createPostgateDisableQuotes(
            postUri: String,
            accountDid: String? = null,
        ) = postApi.createPostgateDisableQuotes(postUri, accountDid)

        suspend fun editPost(
            postUri: String,
            text: String,
            facets: List<Facet> = emptyList(),
        ): CreateRecordResponse = postApi.editPost(postUri, text, facets)

        suspend fun deletePost(postUri: String) = postApi.deletePost(postUri)

        suspend fun getPostEditTarget(postUri: String): PostEditTarget = postApi.getPostEditTarget(postUri)

        suspend fun updatePostEdit(
            postUri: String,
            expectedCid: String,
            text: String,
            facets: List<Facet>,
            langs: List<String>,
            alts: List<String>? = null,
            newLabels: List<String> = emptyList(),
        ): CreateRecordResponse =
            postApi.updatePostEdit(
                postUri = postUri,
                expectedCid = expectedCid,
                text = text,
                facets = facets,
                langs = langs,
                alts = alts,
                newLabels = newLabels,
            )

        suspend fun getPostVersions(postUri: String): List<PostView> = postApi.getPostVersions(postUri)

        suspend fun likePost(
            uri: String,
            cid: String,
        ): CreateRecordResponse = postApi.likePost(uri, cid)

        suspend fun unlikePost(likeUri: String) = postApi.unlikePost(likeUri)

        suspend fun repost(
            uri: String,
            cid: String,
        ): CreateRecordResponse = postApi.repost(uri, cid)

        suspend fun unrepost(repostUri: String) = postApi.unrepost(repostUri)

        suspend fun updateProfile(
            displayName: String,
            description: String,
            pronouns: String,
            newAvatarBlob: JsonObject? = null,
            removeAvatar: Boolean = false,
            newBannerBlob: JsonObject? = null,
            removeBanner: Boolean = false,
            linkRefs: List<StrongRef>? = null,
        ): CreateRecordResponse =
            profileApi.updateProfile(
                displayName,
                description,
                pronouns,
                newAvatarBlob,
                removeAvatar,
                newBannerBlob,
                removeBanner,
                linkRefs,
            )

        suspend fun setPinnedPost(postRef: StrongRef?): CreateRecordResponse = profileApi.setPinnedPost(postRef)

        suspend fun upsertProfileLinks(
            originalLinks: List<ProfileLink>,
            updatedLinks: List<ProfileLinkUpdate>,
        ): Pair<List<StrongRef>, List<String>> = profileApi.upsertProfileLinks(originalLinks, updatedLinks)

        suspend fun deleteRemovedProfileLinks(removedUris: List<String>) = profileApi.deleteRemovedProfileLinks(removedUris)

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

        suspend fun getAccountEmailInfo(): Pair<String?, Boolean> = settingsApi.getAccountEmailInfo()

        suspend fun updateEmailAuthFactor(
            email: String,
            enabled: Boolean,
        ) = settingsApi.updateEmailAuthFactor(email, enabled)
    }
