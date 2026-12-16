package com.rmc8.android.urara.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.LocalMuteRule
import com.rmc8.android.urara.data.local.LocalMuteStore
import com.rmc8.android.urara.data.remote.AtProtoClient
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.data.remote.model.ContentModerationPrefs
import com.rmc8.android.urara.data.remote.model.LabelerViewInfo
import com.rmc8.android.urara.data.remote.model.MutedWord
import com.rmc8.android.urara.ui.util.UiText
import com.rmc8.android.urara.ui.util.toUiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModerationUiState(
    val mutes: List<AuthorProfile> = emptyList(),
    val blocks: List<AuthorProfile> = emptyList(),
    val mutedWords: List<MutedWord> = emptyList(),
    val localMuteRules: List<LocalMuteRule> = emptyList(),
    val contentPrefs: ContentModerationPrefs = ContentModerationPrefs(),
    val labelers: List<LabelerViewInfo> = emptyList(),
    val isLoading: Boolean = true,
    val isUpdatingWord: Boolean = false,
    val isUpdatingFilter: Boolean = false,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class ModerationViewModel
    @Inject
    constructor(
        private val atProtoClient: AtProtoClient,
        private val localMuteStore: LocalMuteStore? = null,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ModerationUiState())
        val uiState: StateFlow<ModerationUiState> = _uiState.asStateFlow()

        init {
            if (localMuteStore != null) {
                viewModelScope.launch {
                    localMuteStore.rulesFlow.collect { rules ->
                        _uiState.update { it.copy(localMuteRules = rules) }
                    }
                }
            }
            loadAll()
        }

        fun addLocalMuteRule(
            pattern: String,
            isRegex: Boolean,
        ): Boolean = localMuteStore?.addRule(pattern, isRegex) ?: false

        fun removeLocalMuteRule(id: String) {
            localMuteStore?.removeRule(id)
        }

        fun loadAll() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                runCatching {
                    val mutesDeferred = async { atProtoClient.getMutes().mutes }
                    val blocksDeferred = async { atProtoClient.getBlocks().blocks }
                    val wordsDeferred = async { atProtoClient.getMutedWords() }
                    val contentDeferred = async { atProtoClient.getContentModerationPrefs() }
                    val labelersDeferred =
                        async {
                            runCatching { atProtoClient.getSubscribedLabelers() }.getOrDefault(emptyList())
                        }
                    QuadResult(
                        mutes = mutesDeferred.await(),
                        blocks = blocksDeferred.await(),
                        words = wordsDeferred.await(),
                        contentPrefs = contentDeferred.await(),
                        labelers = labelersDeferred.await(),
                    )
                }.onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            mutes = result.mutes,
                            blocks = result.blocks,
                            mutedWords = result.words,
                            contentPrefs = result.contentPrefs,
                            labelers = result.labelers,
                            isLoading = false,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.toUiText(R.string.error_moderation_load),
                        )
                    }
                }
            }
        }

        fun unmuteActor(actorDid: String) {
            val previous = _uiState.value.mutes
            _uiState.update { it.copy(mutes = it.mutes.filterNot { m -> m.did == actorDid }) }
            viewModelScope.launch {
                runCatching { atProtoClient.unmuteActor(actorDid) }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                mutes = previous,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun unblockActor(actor: AuthorProfile) {
            val blockUri = actor.viewer?.blocking ?: return
            val previous = _uiState.value.blocks
            _uiState.update { it.copy(blocks = it.blocks.filterNot { b -> b.did == actor.did }) }
            viewModelScope.launch {
                runCatching { atProtoClient.unblockActor(blockUri) }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                blocks = previous,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun addMutedWord(word: String) {
            val trimmed = word.trim()
            if (trimmed.isEmpty()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isUpdatingWord = true, errorMessage = null) }
                runCatching { atProtoClient.addMutedWord(trimmed) }
                    .onSuccess { updated ->
                        _uiState.update { it.copy(mutedWords = updated, isUpdatingWord = false) }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isUpdatingWord = false,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun removeMutedWord(idOrValue: String) {
            val previous = _uiState.value.mutedWords
            _uiState.update {
                it.copy(
                    mutedWords = it.mutedWords.filterNot { w -> w.id == idOrValue || w.value == idOrValue },
                    isUpdatingWord = true,
                )
            }
            viewModelScope.launch {
                runCatching { atProtoClient.removeMutedWord(idOrValue) }
                    .onSuccess { updated ->
                        _uiState.update { it.copy(mutedWords = updated, isUpdatingWord = false) }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                mutedWords = previous,
                                isUpdatingWord = false,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun setAdultContentEnabled(enabled: Boolean) {
            val previous = _uiState.value.contentPrefs
            _uiState.update {
                it.copy(
                    contentPrefs = previous.copy(adultContentEnabled = enabled),
                    isUpdatingFilter = true,
                )
            }
            viewModelScope.launch {
                runCatching { atProtoClient.setAdultContentEnabled(enabled) }
                    .onSuccess {
                        _uiState.update { it.copy(isUpdatingFilter = false) }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                contentPrefs = previous,
                                isUpdatingFilter = false,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun setContentLabelVisibility(
            label: String,
            visibility: String,
        ) {
            val previous = _uiState.value.contentPrefs
            val updatedLabels =
                previous.labelVisibilities.toMutableMap().apply {
                    this[label] = visibility
                }
            _uiState.update {
                it.copy(
                    contentPrefs = previous.copy(labelVisibilities = updatedLabels),
                    isUpdatingFilter = true,
                )
            }
            viewModelScope.launch {
                runCatching { atProtoClient.setContentLabelVisibility(label, visibility) }
                    .onSuccess {
                        _uiState.update { it.copy(isUpdatingFilter = false) }
                    }.onFailure { error ->
                        _uiState.update {
                            it.copy(
                                contentPrefs = previous,
                                isUpdatingFilter = false,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun removeSubscribedLabeler(did: String) {
            val previous = _uiState.value.labelers
            _uiState.update {
                it.copy(
                    labelers = it.labelers.filterNot { l -> l.creator?.did == did },
                    isUpdatingFilter = true,
                )
            }
            viewModelScope.launch {
                runCatching { atProtoClient.removeSubscribedLabeler(did) }
                    .onSuccess { _uiState.update { it.copy(isUpdatingFilter = false) } }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                labelers = previous,
                                isUpdatingFilter = false,
                                errorMessage = error.toUiText(R.string.error_moderation_action),
                            )
                        }
                    }
            }
        }

        fun clearError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        private data class QuadResult(
            val mutes: List<AuthorProfile>,
            val blocks: List<AuthorProfile>,
            val words: List<MutedWord>,
            val contentPrefs: ContentModerationPrefs,
            val labelers: List<LabelerViewInfo>,
        )
    }
