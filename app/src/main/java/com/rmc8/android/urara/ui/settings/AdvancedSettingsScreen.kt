package com.rmc8.android.urara.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import android.app.Activity
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rmc8.android.urara.data.billing.TipJarBillingManager
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.BuildConfig
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.AuthType
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.ui.components.UserAvatar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSettingsScreen(
    activeSession: UserSession?,
    currentAvatarUrl: String? = null,
    currentDisplayName: String? = null,
    currentHandle: String? = null,
    onModerationClick: () -> Unit = {},
    onContentAndMediaClick: () -> Unit = {},
    onNotificationSettingsClick: () -> Unit = {},
    onPrivacyAndAccountClick: () -> Unit = {},
    onBackClick: () -> Unit,
    viewModel: AdvancedSettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val isClearingCache by viewModel.isClearingCache.collectAsStateWithLifecycle()
    val localSettings by viewModel.localSettings.collectAsStateWithLifecycle()
    var showTipJarDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 48.dp,
                title = {
                    Text(
                        text = stringResource(R.string.drawer_advanced_settings),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            val resolvedHandle = currentHandle?.takeIf { it.isNotBlank() }
                ?: activeSession?.handle.orEmpty()
            val resolvedName = currentDisplayName?.takeIf { it.isNotBlank() }
                ?: resolvedHandle.ifBlank { stringResource(R.string.nav_profile) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                UserAvatar(
                    avatarUrl = currentAvatarUrl,
                    size = 42.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (resolvedHandle.isNotBlank()) {
                        Text(
                            text = "@$resolvedHandle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                text = stringResource(R.string.settings_section_preferences),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            )
            NavigationSettingRow(
                icon = Icons.Outlined.Shield,
                title = stringResource(R.string.drawer_moderation),
                onClick = onModerationClick,
            )
            NavigationSettingRow(
                icon = Icons.Outlined.PhotoLibrary,
                title = stringResource(R.string.drawer_content_media),
                onClick = onContentAndMediaClick,
            )
            NavigationSettingRow(
                icon = Icons.Outlined.NotificationsActive,
                title = stringResource(R.string.drawer_notification_settings),
                onClick = onNotificationSettingsClick,
            )
            NavigationSettingRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.drawer_privacy_account),
                onClick = onPrivacyAndAccountClick,
            )
            Text(
                text = stringResource(R.string.settings_section_experimental),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_show_timeline_quick_filter_bar),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Switch(
                    checked = localSettings.showTimelineQuickFilterBar,
                    onCheckedChange = { viewModel.setShowTimelineQuickFilterBar(it) },
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_show_post_inspector),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Switch(
                    checked = localSettings.showPostInspector,
                    onCheckedChange = { viewModel.setShowPostInspector(it) },
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_zen_mode),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Switch(
                    checked = localSettings.zenMode,
                    onCheckedChange = { viewModel.setZenMode(it) },
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_media_gallery_mode),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                Switch(
                    checked = localSettings.mediaGalleryMode,
                    onCheckedChange = { viewModel.setMediaGalleryMode(it) },
                )
            }
            Text(
                text = stringResource(R.string.settings_section_about),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
            )
            if (activeSession != null) {
                InfoRow(
                    label = "Handle",
                    value = "@${activeSession.handle}",
                )
                InfoRow(
                    label = "DID",
                    value = activeSession.did,
                )
                InfoRow(
                    label = "PDS",
                    value = activeSession.serviceUrl,
                )
                InfoRow(
                    label = stringResource(R.string.settings_auth_method),
                    value = if (activeSession.authType == AuthType.OAUTH) {
                        "OAuth 2.1 (DPoP)"
                    } else {
                        "App Password"
                    },
                )
            }
            InfoRow(
                label = stringResource(R.string.settings_app_version),
                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            )
            LinkRow(
                title = "Urara Web",
                subtitle = "https://urara.rmc-8.com",
                onClick = { openUrl("https://urara.rmc-8.com") },
            )
            LinkRow(
                title = stringResource(R.string.settings_privacy_policy),
                subtitle = "https://urara.rmc-8.com/privacy",
                onClick = { openUrl("https://urara.rmc-8.com/privacy") },
            )
            LinkRow(
                title = "GitHub",
                subtitle = "https://github.com/rmc8/Urara",
                onClick = { openUrl("https://github.com/rmc8/Urara") },
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            OutlinedButton(
                onClick = {
                    viewModel.clearCache {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                resources.getString(R.string.settings_cache_cleared),
                            )
                        }
                    }
                },
                enabled = !isClearingCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(stringResource(R.string.settings_clear_cache))
            }
            OutlinedButton(
                onClick = { showTipJarDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(stringResource(R.string.settings_tip_jar_title))
            }
            if (showTipJarDialog) {
                TipJarDialog(
                    onDismiss = { showTipJarDialog = false },
                    onThankYou = {
                        showTipJarDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(resources.getString(R.string.tip_jar_thank_you))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun LinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun NavigationSettingRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun TipJarDialog(
    onDismiss: () -> Unit,
    onThankYou: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val manager = remember(context) {
        TipJarBillingManager(
            context = context,
            onThankYou = onThankYou,
            onError = {},
        )
    }
    DisposableEffect(manager) {
        manager.startConnection()
        onDispose { manager.endConnection() }
    }
    val tiers by manager.tiers.collectAsStateWithLifecycle()
    val isLoading by manager.isLoading.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_tip_jar_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.tip_jar_description),
                    style = MaterialTheme.typography.bodyMedium,
                )
                when {
                    isLoading -> CircularProgressIndicator()
                    tiers.isEmpty() -> Text(
                        text = stringResource(R.string.tip_jar_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> tiers.forEach { tier ->
                        OutlinedButton(
                            onClick = {
                                if (activity != null) {
                                    manager.launchPurchase(activity, tier)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${tier.title} (${tier.formattedPrice})")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cd_close))
            }
        },
    )
}
