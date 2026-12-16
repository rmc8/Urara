package com.rmc8.android.urara.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.FilterableNotificationPref
import com.rmc8.android.urara.ui.util.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    onBackClick: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.asString(context))
        viewModel.clearError()
    }

    val categories =
        listOf(
            Triple(NotificationSettingType.LIKE, stringResource(R.string.notif_pref_likes), uiState.prefs.like),
            Triple(NotificationSettingType.REPLY, stringResource(R.string.notif_pref_replies), uiState.prefs.reply),
            Triple(NotificationSettingType.REPOST, stringResource(R.string.notif_pref_reposts), uiState.prefs.repost),
            Triple(NotificationSettingType.MENTION, stringResource(R.string.notif_pref_mentions), uiState.prefs.mention),
            Triple(NotificationSettingType.QUOTE, stringResource(R.string.notif_pref_quotes), uiState.prefs.quote),
            Triple(NotificationSettingType.FOLLOW, stringResource(R.string.notif_pref_follows), uiState.prefs.follow),
        )

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 48.dp,
                title = {
                    Text(
                        text = stringResource(R.string.drawer_notification_settings),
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
        if (uiState.isLoading) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState()),
            ) {
                categories.forEach { (type, title, pref) ->
                    NotificationCategoryRow(
                        title = title,
                        pref = pref,
                        isUpdating = uiState.isUpdating,
                        onToggleEnabled = { checked ->
                            viewModel.updateCategory(type) { it.copy(list = checked, push = checked) }
                        },
                        onSelectInclude = { include ->
                            viewModel.updateCategory(type) { it.copy(include = include) }
                        },
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCategoryRow(
    title: String,
    pref: FilterableNotificationPref,
    isUpdating: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectInclude: (String) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Switch(
                checked = pref.list,
                onCheckedChange = onToggleEnabled,
                enabled = !isUpdating,
            )
        }
        if (pref.list) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = pref.include == "all",
                    onClick = { onSelectInclude("all") },
                    enabled = !isUpdating,
                    label = { Text(stringResource(R.string.notif_pref_everyone)) },
                )
                FilterChip(
                    selected = pref.include == "follows",
                    onClick = { onSelectInclude("follows") },
                    enabled = !isUpdating,
                    label = { Text(stringResource(R.string.notif_pref_follows_only)) },
                )
            }
        }
    }
}
