package com.rmc8.android.urara.ui.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.PostDraft
import com.rmc8.android.urara.data.local.UserSession
import com.rmc8.android.urara.data.remote.model.ReplyRestriction
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder

@Composable
internal fun ComposePostDialogs(
    showLinkTextDialog: Boolean,
    textValue: TextFieldValue,
    customLinks: List<CustomLinkSpan>,
    onDismissLinkTextDialog: () -> Unit,
    onInsertLinkText: (TextFieldValue, List<CustomLinkSpan>) -> Unit,
    showLanguageDialog: Boolean,
    selectedLang: String,
    onDismissLanguageDialog: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    showReplyControlDialog: Boolean,
    replyRestriction: ReplyRestriction,
    disableQuotes: Boolean,
    onToggleDisableQuotes: () -> Unit,
    onDismissReplyControlDialog: () -> Unit,
    onSelectReplyRestriction: (ReplyRestriction) -> Unit,
    showAccountPickerDialog: Boolean,
    savedAccounts: List<UserSession>,
    selectedAccountDid: String?,
    onDismissAccountPickerDialog: () -> Unit,
    onSelectAccount: (UserSession) -> Unit,
    onAddAccountClick: () -> Unit,
    altEditIndex: Int?,
    attachedImages: List<AttachedImageDraft>,
    onDismissAltDialog: () -> Unit,
    onSaveAlt: (Int, String) -> Unit,
    showDraftsDialog: Boolean,
    drafts: List<PostDraft>,
    onDismissDraftsDialog: () -> Unit,
    onLoadDraft: (PostDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
) {
    if (showLinkTextDialog) {
        val sel = textValue.selection
        val selStart = minOf(sel.start, sel.end).coerceIn(0, textValue.text.length)
        val selEnd = maxOf(sel.start, sel.end).coerceIn(selStart, textValue.text.length)
        val selectedLabel = textValue.text.substring(selStart, selEnd)
        LinkTextDialog(
            initialLabel = selectedLabel,
            onDismiss = onDismissLinkTextDialog,
            onInsert = { label, url ->
                val cleanLabel = label.trim()
                val cleanUrl = url.trim()
                if (cleanLabel.isNotEmpty() && (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://"))) {
                    val before = textValue.text.substring(0, selStart)
                    val after = textValue.text.substring(selEnd)
                    val newText = before + cleanLabel + after
                    if (newText.length <= 300) {
                        val shifted =
                            RichTextFacetBuilder
                                .adjustCustomLinks(customLinks, textValue.text, newText)
                                .filterNot { selStart < it.endChar && (selStart + cleanLabel.length) > it.startChar }
                        val updatedLinks =
                            shifted +
                                CustomLinkSpan(
                                    startChar = selStart,
                                    endChar = selStart + cleanLabel.length,
                                    uri = cleanUrl,
                                )
                        val newCursor = selStart + cleanLabel.length
                        onInsertLinkText(
                            TextFieldValue(
                                text = newText,
                                selection = TextRange(newCursor),
                            ),
                            updatedLinks,
                        )
                    }
                }
                onDismissLinkTextDialog()
            },
        )
    }

    if (showLanguageDialog) {
        PostLanguageDialog(
            selectedLang = selectedLang,
            onDismiss = onDismissLanguageDialog,
            onSelect = { lang ->
                onSelectLanguage(lang)
                onDismissLanguageDialog()
            },
        )
    }

    if (showReplyControlDialog) {
        ReplyRestrictionDialog(
            selected = replyRestriction,
            disableQuotes = disableQuotes,
            onToggleDisableQuotes = onToggleDisableQuotes,
            onDismiss = onDismissReplyControlDialog,
            onSelect = { restriction ->
                onSelectReplyRestriction(restriction)
                onDismissReplyControlDialog()
            },
        )
    }

    if (showAccountPickerDialog) {
        ComposeAccountPickerDialog(
            accounts = savedAccounts,
            selectedDid = selectedAccountDid,
            onDismiss = onDismissAccountPickerDialog,
            onSelectAccount = { account ->
                onDismissAccountPickerDialog()
                onSelectAccount(account)
            },
            onAddAccount = {
                onDismissAccountPickerDialog()
                onAddAccountClick()
            },
        )
    }

    if (altEditIndex != null && altEditIndex in attachedImages.indices) {
        val targetImage = attachedImages[altEditIndex]
        var altDraft by remember(altEditIndex, targetImage.alt) { mutableStateOf(targetImage.alt) }
        Dialog(
            onDismissRequest = onDismissAltDialog,
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            Scaffold(
                topBar = {
                    @OptIn(ExperimentalMaterial3Api::class)
                    TopAppBar(
                        title = { Text(stringResource(R.string.composer_alt_label)) },
                        navigationIcon = {
                            IconButton(onClick = onDismissAltDialog) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_close),
                                )
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = {
                                    onSaveAlt(altEditIndex, altDraft.trim())
                                    onDismissAltDialog()
                                },
                            ) {
                                Text(stringResource(R.string.action_save))
                            }
                        },
                    )
                },
            ) { innerPadding ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                            .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = targetImage.uri,
                        contentDescription = altDraft.ifBlank { null },
                        contentScale = ContentScale.Fit,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                    )
                    OutlinedTextField(
                        value = altDraft,
                        onValueChange = { if (it.length <= 1000) altDraft = it },
                        label = { Text(stringResource(R.string.composer_alt_label)) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showDraftsDialog) {
        Dialog(
            onDismissRequest = onDismissDraftsDialog,
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            Scaffold(
                topBar = {
                    @OptIn(ExperimentalMaterial3Api::class)
                    TopAppBar(
                        title = { Text(stringResource(R.string.composer_drafts_title)) },
                        navigationIcon = {
                            IconButton(onClick = onDismissDraftsDialog) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_close),
                                )
                            }
                        },
                    )
                },
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding,
                ) {
                    if (drafts.isEmpty()) {
                        item(key = "drafts_empty", contentType = "empty") {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.composer_drafts_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(
                        items = drafts,
                        key = { it.id },
                        contentType = { "draft" },
                    ) { draft ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadDraft(draft)
                                        onDismissDraftsDialog()
                                    }.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = draft.text.ifBlank { "(${draft.imageUris.size} images)" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (draft.imageUris.isNotEmpty() && draft.text.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${draft.imageUris.size} images",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteDraft(draft.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.action_delete),
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}
