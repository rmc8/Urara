package com.rmc8.android.urara

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import com.rmc8.android.urara.data.remote.oauth.OAuthCallbackBus
import com.rmc8.android.urara.ui.UraraApp
import com.rmc8.android.urara.ui.util.BskyDeepLink
import com.rmc8.android.urara.ui.util.BskyDeepLinkParser
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

data class SharedPostPayload(
    val text: String = "",
    val imageUris: List<Uri> = emptyList(),
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var oAuthCallbackBus: OAuthCallbackBus

    private var pendingSharePayload by mutableStateOf<SharedPostPayload?>(null)
    private var pendingDeepLink by mutableStateOf<BskyDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        handleIncomingIntent(intent)
        setContent {
            UraraApp(
                pendingSharePayload = pendingSharePayload,
                onConsumeSharePayload = { pendingSharePayload = null },
                pendingDeepLink = pendingDeepLink,
                onConsumeDeepLink = { pendingDeepLink = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null && data.scheme == "com.rmc-8.urara" && data.path == "/oauth/callback") {
            oAuthCallbackBus.emit(data)
            return
        }
        if (intent?.action == Intent.ACTION_VIEW && data != null) {
            val parsed = BskyDeepLinkParser.parse(data.toString())
            if (parsed != null) {
                pendingDeepLink = parsed
                return
            }
        }
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (text.isNotBlank() || streamUri != null) {
                    pendingSharePayload =
                        SharedPostPayload(
                            text = text,
                            imageUris = listOfNotNull(streamUri),
                        )
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                val uris =
                    IntentCompat
                        .getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        .orEmpty()
                        .take(4)
                if (text.isNotBlank() || uris.isNotEmpty()) {
                    pendingSharePayload =
                        SharedPostPayload(
                            text = text,
                            imageUris = uris,
                        )
                }
            }
        }
    }
}
