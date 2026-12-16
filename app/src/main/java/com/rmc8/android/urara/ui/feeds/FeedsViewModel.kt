package com.rmc8.android.urara.ui.feeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.SessionStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.GeneratorView
import com.rmc8.android.urara.data.remote.model.SavedFeedPrefItem
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SavedFeedEntryUi(
    val pref: SavedFeedPrefItem,
    val generator: GeneratorView,
)

data class FeedsUiState(
    val savedItems: List<SavedFeedPrefItem> = emptyList(),
    val generatorsByUri: Map<String, GeneratorView> = emptyMap(),
    val createdFeeds: List<GeneratorView> = emptyList(),
    val discoverFeeds: List<GeneratorView> = emptyList(),
    val discoverCursor: String? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isUpdating: Boolean = false,
    val hasChanges: Boolean = false,
    val errorMessage: UiText? = null,
) {
    val pinnedFeeds: List<SavedFeedEntryUi>
        get() =
            savedItems.mapNotNull { pref ->
                if (pref.type == "feed" && pref.pinned) {
                    generatorsByUri[pref.value]?.let { SavedFeedEntryUi(pref, it) }
                } else {
                    null
                }
            }

    val unpinnedSavedFeeds: List<SavedFeedEntryUi>
        get() =
            savedItems.mapNotNull { pref ->
                if (pref.type == "feed" && !pref.pinned) {
                    generatorsByUri[pref.value]?.let { SavedFeedEntryUi(pref, it) }
                } else {
                    null
                }
            }

    val savedFeedUris: Set<String>
        get() = savedItems.filter { it.type == "feed" }.map { it.value }.toSet()

    val pinnedFeedUris: Set<String>
        get() = savedItems.filter { it.type == "feed" && it.pinned }.map { it.value }.toSet()
}

@HiltViewModel
class FeedsViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val sessionStore: SessionStore,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(FeedsUiState())
        val uiState: StateFlow<FeedsUiState> = _uiState.asStateFlow()

        private var searchJob: Job? = null

        init {
            loadAll()
        }

        fun loadAll() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                runCatching {
                    val myDid = sessionStore.getSession()?.did
                    val savedDeferred = async { atProtoClient.getSavedFeedItems() }
                    val createdDeferred =
                        async {
                            if (!myDid.isNullOrBlank()) {
                                runCatching { atProtoClient.getActorFeeds(actor = myDid, limit = 50).feeds }
                                    .getOrDefault(emptyList())
                            } else {
                                emptyList()
                            }
                        }
                    val popularDeferred =
                        async {
                            atProtoClient.getPopularFeedGenerators(
                                query = _uiState.value.searchQuery.takeIf { it.isNotBlank() },
                                cursor = null,
                                limit = 20,
                            )
                        }
                    val savedItems = savedDeferred.await()
                    val feedUris = savedItems.filter { it.type == "feed" }.map { it.value }.distinct()
                    val hydrated =
                        if (feedUris.isNotEmpty()) {
                            atProtoClient.getFeedGenerators(feedUris)
                        } else {
                            emptyList()
                        }
                    val created = createdDeferred.await()
                    val popular = popularDeferred.await()
                    QuadResult(savedItems, hydrated, created, popular)
                }.onSuccess { (savedItems, hydrated, created, popular) ->
                    _uiState.update { state ->
                        val mergedMap = state.generatorsByUri.toMutableMap()
                        hydrated.forEach { mergedMap[it.uri] = it }
                        created.forEach { mergedMap[it.uri] = it }
                        popular.feeds.forEach { mergedMap[it.uri] = it }
                        state.copy(
                            savedItems = savedItems,
                            generatorsByUri = mergedMap,
                            createdFeeds = created,
                            discoverFeeds = popular.feeds,
                            discoverCursor = popular.cursor,
                            isLoading = false,
                            isSearching = false,
                            errorMessage = null,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSearching = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun onSearchQueryChange(query: String) {
            _uiState.update { it.copy(searchQuery = query, isSearching = true, errorMessage = null) }
            searchJob?.cancel()
            searchJob =
                viewModelScope.launch {
                    if (query.isNotBlank()) {
                        delay(400)
                    }
                    runCatching {
                        atProtoClient.getPopularFeedGenerators(
                            query = query.takeIf { it.isNotBlank() },
                            cursor = null,
                            limit = 20,
                        )
                    }.onSuccess { response ->
                        _uiState.update { state ->
                            val mergedMap = state.generatorsByUri.toMutableMap()
                            response.feeds.forEach { mergedMap[it.uri] = it }
                            state.copy(
                                generatorsByUri = mergedMap,
                                discoverFeeds = response.feeds,
                                discoverCursor = response.cursor,
                                isSearching = false,
                            )
                        }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isSearching = false,
                                errorMessage = error.toUiText(R.string.error_network),
                            )
                        }
                    }
                }
        }

        fun loadMoreDiscover() {
            val state = _uiState.value
            val cursor = state.discoverCursor ?: return
            if (state.isLoading || state.isLoadingMore || state.isSearching) return

            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                runCatching {
                    atProtoClient.getPopularFeedGenerators(
                        query = state.searchQuery.takeIf { it.isNotBlank() },
                        cursor = cursor,
                        limit = 20,
                    )
                }.onSuccess { response ->
                    _uiState.update { current ->
                        val mergedMap = current.generatorsByUri.toMutableMap()
                        response.feeds.forEach { mergedMap[it.uri] = it }
                        val existingUris = current.discoverFeeds.map { it.uri }.toSet()
                        val appended = response.feeds.filterNot { it.uri in existingUris }
                        current.copy(
                            generatorsByUri = mergedMap,
                            discoverFeeds = current.discoverFeeds + appended,
                            discoverCursor = response.cursor,
                            isLoadingMore = false,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        fun toggleSaveFeed(generator: GeneratorView) {
            val previous = _uiState.value.savedItems
            val existingIndex = previous.indexOfFirst { it.type == "feed" && it.value == generator.uri }
            val updated =
                if (existingIndex >= 0) {
                    previous.filterIndexed { index, _ -> index != existingIndex }
                } else {
                    previous +
                        SavedFeedPrefItem(
                            id = UUID.randomUUID().toString(),
                            type = "feed",
                            value = generator.uri,
                            pinned = false,
                        )
                }
            persistSavedItems(previous = previous, updated = updated, cacheGenerator = generator)
        }

        fun togglePinFeed(generator: GeneratorView) {
            val previous = _uiState.value.savedItems
            val existingIndex = previous.indexOfFirst { it.type == "feed" && it.value == generator.uri }
            val updated =
                if (existingIndex >= 0) {
                    previous.mapIndexed { index, item ->
                        if (index == existingIndex) item.copy(pinned = !item.pinned) else item
                    }
                } else {
                    previous +
                        SavedFeedPrefItem(
                            id = UUID.randomUUID().toString(),
                            type = "feed",
                            value = generator.uri,
                            pinned = true,
                        )
                }
            persistSavedItems(previous = previous, updated = updated, cacheGenerator = generator)
        }

        fun movePinnedFeed(
            feedUri: String,
            direction: Int,
        ) {
            if (direction == 0) return
            val previous = _uiState.value.savedItems
            val pinnedIndices =
                previous.indices.filter {
                    previous[it].type == "feed" && previous[it].pinned
                }
            val posInPinned = pinnedIndices.indexOfFirst { previous[it].value == feedUri }
            if (posInPinned < 0) return
            val targetPosInPinned = posInPinned + direction
            if (targetPosInPinned !in pinnedIndices.indices) return

            val indexA = pinnedIndices[posInPinned]
            val indexB = pinnedIndices[targetPosInPinned]
            val updated = previous.toMutableList()
            val temp = updated[indexA]
            updated[indexA] = updated[indexB]
            updated[indexB] = temp

            persistSavedItems(previous = previous, updated = updated)
        }

        private fun persistSavedItems(
            previous: List<SavedFeedPrefItem>,
            updated: List<SavedFeedPrefItem>,
            cacheGenerator: GeneratorView? = null,
        ) {
            if (_uiState.value.isUpdating) return
            _uiState.update { state ->
                val map =
                    if (cacheGenerator != null) {
                        state.generatorsByUri + (cacheGenerator.uri to cacheGenerator)
                    } else {
                        state.generatorsByUri
                    }
                state.copy(
                    savedItems = updated,
                    generatorsByUri = map,
                    isUpdating = true,
                    errorMessage = null,
                )
            }
            viewModelScope.launch {
                runCatching {
                    atProtoClient.overwriteSavedFeedItems(updated)
                }.onSuccess {
                    _uiState.update {
                        it.copy(
                            isUpdating = false,
                            hasChanges = true,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            savedItems = previous,
                            isUpdating = false,
                            errorMessage = error.toUiText(R.string.error_network),
                        )
                    }
                }
            }
        }

        private data class QuadResult(
            val savedItems: List<SavedFeedPrefItem>,
            val hydrated: List<GeneratorView>,
            val created: List<GeneratorView>,
            val popular: com.rmc8.android.urara.data.remote.model.GetPopularFeedGeneratorsResponse,
        )
    }
