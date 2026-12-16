package com.rmc8.android.urara.data.remote.oauth

import android.net.Uri
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OAuthCallbackBus
    @Inject
    constructor() {
        private val _callbacks = MutableSharedFlow<Uri>(replay = 1, extraBufferCapacity = 4)
        val callbacks: SharedFlow<Uri> = _callbacks.asSharedFlow()

        fun emit(uri: Uri) {
            _callbacks.tryEmit(uri)
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        fun clearReplay() {
            _callbacks.resetReplayCache()
        }
    }
