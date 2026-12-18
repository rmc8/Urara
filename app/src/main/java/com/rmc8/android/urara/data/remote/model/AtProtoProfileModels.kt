package com.rmc8.android.urara.data.remote.model

import kotlinx.serialization.Serializable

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
    val createdAt: String? = null,
)

@Serializable
data class AssociatedChatState(
    val allowIncoming: String? = null,
)

@Serializable
data class AssociatedState(
    val chat: AssociatedChatState? = null,
)

fun AuthorProfile.canBeMessaged(): Boolean =
    when (associated?.chat?.allowIncoming) {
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
data class LikeItem(
    val actor: AuthorProfile,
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
data class ResolveHandleResponse(
    val did: String,
)

@Serializable
data class SearchActorsResponse(
    val actors: List<AuthorProfile> = emptyList(),
    val cursor: String? = null,
)
