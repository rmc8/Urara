package com.rmc8.android.urara.ui.timeline

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.SharedPostPayload
import com.rmc8.android.urara.data.local.PostDraft
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.ui.components.UserAvatar
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.ImageAttachmentProcessor
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@Composable
internal fun AttachedImagesStrip(
    images: List<AttachedImageDraft>,
    enabled: Boolean,
    onEditAlt: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
    ) {
        images.forEachIndexed { index, item ->
            Box(
                modifier =
                    Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(12.dp)),
            ) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.alt.ifBlank { null },
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clickable(enabled = enabled) { onEditAlt(index) },
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable(enabled = enabled) { onRemove(index) },
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Surface(
                    color =
                        if (item.alt.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Black.copy(alpha = 0.65f)
                        },
                    shape = RoundedCornerShape(6.dp),
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .clickable(enabled = enabled) { onEditAlt(index) },
                ) {
                    Text(
                        text = if (item.alt.isNotBlank()) "ALT ✓" else "+ ALT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun LinkCardEditor(
    draft: LinkCardDraft,
    enabled: Boolean,
    onChange: (LinkCardDraft) -> Unit,
    onFetchPreview: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    OutlinedCard(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                        if (draft.isLoading) {
                            stringResource(R.string.composer_link_loading)
                        } else {
                            stringResource(R.string.cd_attach_link)
                        },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = enabled,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft.uri,
                    onValueChange = { onChange(draft.copy(uri = it)) },
                    label = { Text(stringResource(R.string.composer_link_url_label)) },
                    singleLine = true,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onFetchPreview(draft.uri.trim()) },
                    enabled = enabled && !draft.isLoading && draft.uri.trim().startsWith("http"),
                ) {
                    if (draft.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.composer_link_fetch),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { onChange(draft.copy(title = it)) },
                label = { Text(stringResource(R.string.composer_link_title_label)) },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = { onChange(draft.copy(description = it)) },
                label = { Text(stringResource(R.string.composer_link_description_label)) },
                maxLines = 2,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun AltTextDialog(
    initialAlt: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var alt by remember(initialAlt) { mutableStateOf(initialAlt) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_alt_label)) },
        text = {
            OutlinedTextField(
                value = alt,
                onValueChange = { if (it.length <= 1000) alt = it },
                placeholder = { Text(stringResource(R.string.composer_alt_placeholder)) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(alt) }) {
                Text(stringResource(R.string.composer_alt_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

internal val SUPPORTED_POST_LANGUAGES =
    listOf(
        "ja" to "日本語 (ja)",
        "en" to "English (en)",
        "pt" to "Português (pt)",
        "es" to "Español (es)",
        "de" to "Deutsch (de)",
        "fr" to "Français (fr)",
        "ko" to "한국어 (ko)",
    )

internal fun ReplyRestriction.labelResId(): Int =
    when (this) {
        ReplyRestriction.EVERYONE -> R.string.reply_control_everyone
        ReplyRestriction.FOLLOWING -> R.string.reply_control_following
        ReplyRestriction.FOLLOWERS -> R.string.reply_control_followers
        ReplyRestriction.MENTIONED -> R.string.reply_control_mentioned
        ReplyRestriction.NOBODY -> R.string.reply_control_nobody
    }

@Composable
internal fun PostLanguageDialog(
    selectedLang: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_lang_title)) },
        text = {
            Column {
                SUPPORTED_POST_LANGUAGES.forEach { (code, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(code) }
                                .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = code == selectedLang,
                            onClick = { onSelect(code) },
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun ReplyRestrictionDialog(
    selected: ReplyRestriction,
    disableQuotes: Boolean,
    onToggleDisableQuotes: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (ReplyRestriction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_reply_control_title)) },
        text = {
            Column {
                ReplyRestriction.entries.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(option) }
                                .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                        )
                        Text(
                            text = stringResource(option.labelResId()),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDisableQuotes() }
                            .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.composer_allow_quotes),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = !disableQuotes,
                        onCheckedChange = { onToggleDisableQuotes() },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun ComposeAccountPickerDialog(
    accounts: List<UserSession>,
    selectedDid: String?,
    onDismiss: () -> Unit,
    onSelectAccount: (UserSession) -> Unit,
    onAddAccount: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_switch_account)) },
        text = {
            Column {
                accounts.forEach { account ->
                    val selected = account.did == selectedDid && !account.isSessionExpired
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectAccount(account) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        UserAvatar(
                            avatarUrl = account.avatarUrl,
                            size = 32.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.displayName?.takeIf { it.isNotBlank() } ?: "@${account.handle}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "@${account.handle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (account.isSessionExpired) {
                                Text(
                                    text = stringResource(R.string.account_session_expired),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectAccount(account) },
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAddAccount)
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.account_add),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun CustomLinkChipsRow(
    text: String,
    links: List<CustomLinkSpan>,
    enabled: Boolean,
    onRemove: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
    ) {
        links.forEachIndexed { index, span ->
            val label =
                if (span.startChar in 0 until span.endChar && span.endChar <= text.length) {
                    text.substring(span.startChar, span.endChar)
                } else {
                    ""
                }
            val host =
                span.uri
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .substringBefore("/")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Text(
                        text = "$label → $host",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(
                        onClick = { onRemove(index) },
                        enabled = enabled,
                        modifier = Modifier.size(20.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LinkTextDialog(
    initialLabel: String,
    onDismiss: () -> Unit,
    onInsert: (String, String) -> Unit,
) {
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var url by remember { mutableStateOf("https://") }
    val trimmedUrl = url.trim()
    val isValid =
        label.isNotBlank() && (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")) &&
            trimmedUrl.length > "https://".length

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.composer_link_text_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.composer_link_text_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(stringResource(R.string.composer_link_url_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onInsert(label, trimmedUrl) },
                enabled = isValid,
            ) {
                Text(stringResource(R.string.composer_link_text_insert))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

internal data class ThreadExtraDraft(
    val id: String = UUID.randomUUID().toString(),
    val text: TextFieldValue = TextFieldValue(""),
    val images: List<AttachedImageDraft> = emptyList(),
)

internal fun extractActiveMentionToken(
    text: String,
    cursor: Int,
): Pair<Int, String>? {
    if (cursor <= 0 || cursor > text.length) return null
    val beforeCursor = text.substring(0, cursor)
    val atIndex = beforeCursor.lastIndexOf('@')
    if (atIndex < 0) return null
    if (atIndex > 0) {
        val prevChar = beforeCursor[atIndex - 1]
        if (prevChar.isLetterOrDigit() || prevChar == '.' || prevChar == '_' || prevChar == '-') {
            return null
        }
    }
    val query = beforeCursor.substring(atIndex + 1)
    if (query.isEmpty()) return null
    if (!query.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }) {
        return null
    }
    return atIndex to query
}
