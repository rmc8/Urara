package com.rmc8.android.urara.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.rmc8.android.urara.data.local.AppPreferencesStore
import com.rmc8.android.urara.data.local.LocalAppSettings
import com.rmc8.android.urara.data.local.TimelineCacheStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AdvancedSettingsViewModel
    @Inject
    constructor(
        private val timelineCacheStore: TimelineCacheStore,
        private val appPreferencesStore: AppPreferencesStore,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        val localSettings: StateFlow<LocalAppSettings> =
            appPreferencesStore.settingsFlow
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalAppSettings())

        fun setShowTimelineQuickFilterBar(enabled: Boolean) {
            viewModelScope.launch {
                appPreferencesStore.setShowTimelineQuickFilterBar(enabled)
            }
        }

        fun setShowPostInspector(enabled: Boolean) {
            viewModelScope.launch {
                appPreferencesStore.setShowPostInspector(enabled)
            }
        }

        fun setZenMode(enabled: Boolean) {
            viewModelScope.launch {
                appPreferencesStore.setZenMode(enabled)
            }
        }

        fun setMediaGalleryMode(enabled: Boolean) {
            viewModelScope.launch {
                appPreferencesStore.setMediaGalleryMode(enabled)
            }
        }

        private val _isClearingCache = MutableStateFlow(false)
        val isClearingCache: StateFlow<Boolean> = _isClearingCache.asStateFlow()

        fun clearCache(onDone: () -> Unit) {
            if (_isClearingCache.value) return
            _isClearingCache.value = true
            viewModelScope.launch {
                runCatching {
                    timelineCacheStore.clearAll()
                    withContext(Dispatchers.IO) {
                        val loader = SingletonImageLoader.get(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                    }
                }
                _isClearingCache.value = false
                onDone()
            }
        }
    }
