package com.rmc8.android.urara.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import com.rmc8.android.urara.data.local.TimelineCacheStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AdvancedSettingsViewModel @Inject constructor(
    private val timelineCacheStore: TimelineCacheStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {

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
