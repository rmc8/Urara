package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class CreateSessionRequest(
    val identifier: String,
    val password: String,
)

@Serializable
data class SessionResponse(
    val did: String,
    val handle: String,
    val accessJwt: String,
    val refreshJwt: String,
    val didDoc: DidDoc? = null,
)

@Serializable
data class DidDoc(
    val service: List<DidService> = emptyList(),
    val alsoKnownAs: List<String> = emptyList(),
) {
    fun extractPdsUrl(): String? {
        val pds = service.firstOrNull {
            it.id == "#atproto_pds" || it.type == "AtprotoPersonalDataServer"
        }
        return pds?.serviceEndpoint?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?.removeSuffix("/")
    }
}

@Serializable
data class DidService(
    val id: String = "",
    val type: String = "",
    val serviceEndpoint: String = "",
)

@Serializable
data class TimelineResponse(
    val feed: List<FeedViewPost> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class FeedViewPost(
    val post: PostView,
    val reason: JsonObject? = null,
)

@Serializable
data class PostView(
    val uri: String,
    val cid: String,
    val author: AuthorProfile,
    val record: PostRecord,
    val embed: JsonObject? = null,
    val replyCount: Int = 0,
    val repostCount: Int = 0,
    val likeCount: Int = 0,
    val quoteCount: Int = 0,
    val indexedAt: String = "",
    val viewer: ViewerState? = null,
)

@Serializable
data class AuthorProfile(
    val did: String,
    val handle: String,
    val displayName: String? = null,
    val pronouns: String? = null,
    val avatar: String? = null,
    val banner: String? = null,
    val description: String? = null,
    val followersCount: Int = 0,
    val followsCount: Int = 0,
    val postsCount: Int = 0,
    val viewer: ProfileViewerState? = null,
    val verification: VerificationState? = null,
    val associated: AssociatedState? = null,
    val links: List<ProfileLink> = emptyList(),
    val pinnedPost: StrongRef? = null,
)

@Serializable
data class AssociatedChatState(
    val allowIncoming: String? = null,
)

@Serializable
data class AssociatedState(
    val chat: AssociatedChatState? = null,
)

fun AuthorProfile.canBeMessaged(): Boolean = when (associated?.chat?.allowIncoming) {
    "none" -> false
    "all" -> true
    "following", null -> viewer?.followedBy != null
    else -> false
}

@Serializable
data class ProfileLink(
    val uri: String = "",
    val cid: String = "",
    val url: String = "",
    val title: String = "",
    val icon: String? = null,
)

data class ProfileLinkUpdate(
    val existingUri: String? = null,
    val url: String,
    val title: String,
)

@Serializable
data class VerificationState(
    val verifiedStatus: String? = null,
)

@Serializable
data class ProfileViewerState(
    val following: String? = null,
    val followedBy: String? = null,
    val muted: Boolean = false,
    val blocking: String? = null,
)

@Serializable
data class PostRecord(
    val text: String = "",
    val createdAt: String = "",
    val facets: List<Facet> = emptyList(),
    val reply: ReplyRef? = null,
    val via: String? = null,
)

@Serializable
data class ReplyRef(
    val root: StrongRef,
    val parent: StrongRef,
)

@Serializable
data class PostThreadResponse(
    val thread: JsonObject,
)

@Serializable
data class Facet(
    val index: ByteSlice,
    val features: List<JsonObject> = emptyList(),
)

@Serializable
data class ByteSlice(
    val byteStart: Int,
    val byteEnd: Int,
)

@Serializable
data class ViewerState(
    val like: String? = null,
    val repost: String? = null,
)

@Serializable
data class CreateRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String? = null,
    val record: JsonObject,
)

@Serializable
data class CreateRecordResponse(
    val uri: String,
    val cid: String,
)

@Serializable
data class GetRecordResponse(
    val uri: String,
    val cid: String? = null,
    val value: JsonObject,
)

@Serializable
data class PutRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String,
    val record: JsonObject,
    val swapRecord: String? = null,
)

@Serializable
data class DeleteRecordRequest(
    val repo: String,
    val collection: String,
    val rkey: String,
)

@Serializable
data class AtProtoErrorResponse(
    val error: String? = null,
    val message: String? = null,
)

@Serializable
data class StrongRef(
    val uri: String,
    val cid: String,
)

@Serializable
data class LikeRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.like",
    val subject: StrongRef,
    val createdAt: String,
)

@Serializable
data class RepostRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.repost",
    val subject: StrongRef,
    val createdAt: String,
)

@Serializable
data class FollowRecord(
    @SerialName($$"$type") val type: String = "app.bsky.graph.follow",
    val subject: String,
    val createdAt: String,
)

@Serializable
data class BlockRecord(
    @SerialName($$"$type") val type: String = "app.bsky.graph.block",
    val subject: String,
    val createdAt: String,
)

@Serializable
data class MuteActorRequest(
    val actor: String,
)

@Serializable
data class NewPostRecord(
    @SerialName($$"$type") val type: String = "app.bsky.feed.post",
    val text: String,
    val createdAt: String,
    val facets: List<Facet>? = null,
    val reply: ReplyRef? = null,
    val embed: JsonObject? = null,
    val langs: List<String>? = null,
    val via: String = "Urara (Android)",
)

enum class ReplyRestriction {
    EVERYONE,
    FOLLOWING,
    FOLLOWERS,
    MENTIONED,
    NOBODY,
}

@Serializable
data class GetListsResponse(
    val lists: List<ListView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetActorFeedsResponse(
    val feeds: List<GeneratorView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetPreferencesResponse(
    val preferences: List<JsonObject> = emptyList(),
)

@Serializable
data class PutPreferencesRequest(
    val preferences: List<JsonObject>,
)

@Serializable
data class MutedWord(
    val id: String? = null,
    val value: String = "",
    val targets: List<String> = listOf("content", "tag"),
    val actorTarget: String? = "all",
    val expiresAt: String? = null,
)

@Serializable
data class GetMutesResponse(
    val mutes: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetBlocksResponse(
    val blocks: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetFeedGeneratorsResponse(
    val feeds: List<GeneratorView> = emptyList(),
)

@Serializable
data class GetPopularFeedGeneratorsResponse(
    val feeds: List<GeneratorView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class SavedFeedPrefItem(
    val id: String,
    val type: String,
    val value: String,
    val pinned: Boolean = false,
)

@Serializable
data class GeneratorView(
    val uri: String,
    val cid: String = "",
    val did: String = "",
    val creator: AuthorProfile? = null,
    val displayName: String = "",
    val description: String? = null,
    val avatar: String? = null,
    val likeCount: Int? = null,
)

@Serializable
data class ListView(
    val uri: String,
    val cid: String = "",
    val name: String = "",
    val purpose: String = "",
    val description: String? = null,
    val avatar: String? = null,
    val listItemCount: Int? = null,
)

@Serializable
data class GetActorStarterPacksResponse(
    val starterPacks: List<StarterPackViewBasic> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class StarterPackViewBasic(
    val uri: String,
    val cid: String = "",
    val record: StarterPackRecord = StarterPackRecord(),
    val listItemCount: Int? = null,
    val joinedAllTimeCount: Int? = null,
)

@Serializable
data class StarterPackRecord(
    val name: String = "",
    val description: String? = null,
    val list: String = "",
)

@Serializable
data class ListItemView(
    val uri: String,
)

@Serializable
data class ListWithMembership(
    val list: ListView,
    val listItem: ListItemView? = null,
)

@Serializable
data class GetListsWithMembershipResponse(
    val listsWithMembership: List<ListWithMembership> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetListItem(
    val uri: String,
    val subject: AuthorProfile,
)

@Serializable
data class GetListResponse(
    val list: ListView? = null,
    val items: List<GetListItem> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class StarterPackView(
    val uri: String,
    val cid: String = "",
    val record: StarterPackRecord = StarterPackRecord(),
    val creator: AuthorProfile? = null,
    val list: ListView? = null,
    val listItemsSample: List<GetListItem> = emptyList(),
    val feeds: List<GeneratorView> = emptyList(),
    val joinedAllTimeCount: Int? = null,
)

@Serializable
data class GetStarterPackResponse(
    val starterPack: StarterPackView,
)

@Serializable
data class NotificationsResponse(
    val notifications: List<NotificationItem> = emptyList(),
    val cursor: String? = null,
    val seenAt: String? = null,
)

@Serializable
data class ListConvosResponse(
    val convos: List<ConvoView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class ConvoView(
    val id: String,
    val rev: String = "",
    val members: List<ConvoMember> = emptyList(),
    val lastMessage: JsonObject? = null,
    val muted: Boolean = false,
    val status: String? = null,
    val unreadCount: Int = 0,
)

@Serializable
data class GetConvoResponse(
    val convo: ConvoView,
)

@Serializable
data class ConvoMember(
    val did: String,
    val handle: String = "",
    val displayName: String? = null,
    val avatar: String? = null,
)

@Serializable
data class GetMessagesResponse(
    val messages: List<JsonObject> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class ChatMessageInput(
    val text: String,
)

@Serializable
data class SendMessageRequest(
    val convoId: String,
    val message: ChatMessageInput,
)

@Serializable
data class UpdateReadRequest(
    val convoId: String,
    val messageId: String? = null,
)

@Serializable
data class ConvoIdRequest(
    val convoId: String,
)

@Serializable
data class MessageReactionRequest(
    val convoId: String,
    val messageId: String,
    val value: String,
)

@Serializable
data class DeleteMessageForSelfRequest(
    val convoId: String,
    val messageId: String,
)

@Serializable
data class ReactionActionResponse(
    val message: JsonObject,
)

@Serializable
data class GetFollowersResponse(
    val followers: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetFollowsResponse(
    val follows: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetLikesResponse(
    val likes: List<LikeItem> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class LikeItem(
    val actor: AuthorProfile,
)

@Serializable
data class GetRepostedByResponse(
    val repostedBy: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class GetQuotesResponse(
    val uri: String = "",
    val cid: String? = null,
    val cursor: String? = null,
    val posts: List<PostView> = emptyList(),
)

@Serializable
data class NotificationItem(
    val uri: String,
    val cid: String = "",
    val author: AuthorProfile,
    val reason: String = "",
    val reasonSubject: String? = null,
    val record: JsonObject? = null,
    val isRead: Boolean = false,
    val indexedAt: String = "",
)

@Serializable
data class UnreadCountResponse(
    val count: Int = 0,
)

@Serializable
data class UpdateSeenRequest(
    val seenAt: String,
)

@Serializable
data class SearchPostsResponse(
    val posts: List<PostView> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class SearchActorsResponse(
    val actors: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class ResolveHandleResponse(
    val did: String,
)

@Serializable
data class UploadBlobResponse(
    val blob: JsonObject,
)

data class LinkPreview(
    val uri: String,
    val title: String,
    val description: String,
    val thumbUrl: String? = null,
)

data class ContentModerationPrefs(
    val adultContentEnabled: Boolean = false,
    val labelVisibilities: Map<String, String> = mapOf(
        "porn" to "hide",
        "sexual" to "warn",
        "graphic-media" to "warn",
        "nudity" to "warn",
    ),
)

data class FeedViewPrefs(
    val hideReplies: Boolean = false,
    val hideReposts: Boolean = false,
    val hideQuotePosts: Boolean = false,
)

data class ThreadViewPrefs(
    val sort: String = "hotness",
    val prioritizeFollowedUsers: Boolean = true,
)

data class FeedAndThreadPrefs(
    val feedView: FeedViewPrefs = FeedViewPrefs(),
    val threadView: ThreadViewPrefs = ThreadViewPrefs(),
)

@Serializable
data class AppPasswordInfo(
    val name: String,
    val createdAt: String = "",
    val privileged: Boolean = false,
)

@Serializable
data class ListAppPasswordsResponse(
    val passwords: List<AppPasswordInfo> = emptyList(),
)

@Serializable
data class CreateAppPasswordRequest(
    val name: String,
    val privileged: Boolean = false,
)

@Serializable
data class CreateAppPasswordResponse(
    val name: String,
    val password: String,
    val createdAt: String = "",
    val privileged: Boolean = false,
)

@Serializable
data class RevokeAppPasswordRequest(
    val name: String,
)

@Serializable
data class FilterableNotificationPref(
    val include: String = "all",
    val list: Boolean = true,
    val push: Boolean = true,
)

@Serializable
data class NotificationPreferencesBody(
    val follow: FilterableNotificationPref = FilterableNotificationPref(),
    val like: FilterableNotificationPref = FilterableNotificationPref(),
    val mention: FilterableNotificationPref = FilterableNotificationPref(),
    val quote: FilterableNotificationPref = FilterableNotificationPref(),
    val reply: FilterableNotificationPref = FilterableNotificationPref(),
    val repost: FilterableNotificationPref = FilterableNotificationPref(),
)

@Serializable
data class GetNotificationPreferencesResponse(
    val preferences: NotificationPreferencesBody = NotificationPreferencesBody(),
)

@Serializable
data class PutNotificationPreferencesV2Request(
    val follow: FilterableNotificationPref? = null,
    val like: FilterableNotificationPref? = null,
    val mention: FilterableNotificationPref? = null,
    val quote: FilterableNotificationPref? = null,
    val reply: FilterableNotificationPref? = null,
    val repost: FilterableNotificationPref? = null,
)

@Serializable
data class LabelerViewInfo(
    val uri: String,
    val cid: String = "",
    val creator: AuthorProfile? = null,
    val likeCount: Int? = null,
)

@Serializable
data class GetLabelerServicesResponse(
    val views: List<LabelerViewInfo> = emptyList(),
)

@Serializable
data class CreateBookmarkRequest(
    val uri: String,
    val cid: String,
)

@Serializable
data class DeleteBookmarkRequest(
    val uri: String,
)

@Serializable
data class BookmarkViewItem(
    val createdAt: String? = null,
    val item: JsonObject? = null,
)

@Serializable
data class GetBookmarksResponse(
    val bookmarks: List<BookmarkViewItem> = emptyList(),
    val cursor: String? = null,
)

@Serializable
data class CreateReportRequest(
    val reasonType: String,
    val reason: String? = null,
    val subject: JsonObject,
)
