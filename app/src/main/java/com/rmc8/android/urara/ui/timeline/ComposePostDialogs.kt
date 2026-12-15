package com.rmc8.android.urara.ui.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                        val shifted = RichTextFacetBuilder.adjustCustomLinks(customLinks, textValue.text, newText)
                            .filterNot { selStart < it.endChar && (selStart + cleanLabel.length) > it.startChar }
                        val updatedLinks = shifted + CustomLinkSpan(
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
        AltTextDialog(
            initialAlt = attachedImages[altEditIndex].alt,
            onDismiss = onDismissAltDialog,
            onSave = { newAlt ->
                onSaveAlt(altEditIndex, newAlt)
                onDismissAltDialog()
            },
        )
    }

    if (showDraftsDialog) {
        AlertDialog(
            onDismissRequest = onDismissDraftsDialog,
            title = { Text(stringResource(R.string.composer_drafts_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    drafts.forEach { draft ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLoadDraft(draft)
                                    onDismissDraftsDialog()
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = draft.text,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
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
            },
            confirmButton = {
                TextButton(onClick = onDismissDraftsDialog) {
                    Text(stringResource(R.string.cd_close))
                }
            },
        )
    }
}
