package com.rmc8.android.urara.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.remote.model.AuthorProfile
import com.rmc8.android.urara.ui.PostEditBlocked
import com.rmc8.android.urara.ui.PostEditHistoryUiState
import com.rmc8.android.urara.ui.PostEditUiState
import com.rmc8.android.urara.ui.timeline.CustomLinkChipsRow
import com.rmc8.android.urara.ui.timeline.LinkTextDialog
import com.rmc8.android.urara.ui.timeline.PostLanguageDialog
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.timeline.composeRichTextVisualTransformation
import com.rmc8.android.urara.ui.timeline.extractActiveMentionToken
import com.rmc8.android.urara.ui.util.CustomLinkSpan
import com.rmc8.android.urara.ui.util.PostEditRules
import com.rmc8.android.urara.ui.util.RichTextFacetBuilder
import com.rmc8.android.urara.ui.util.asString
import com.skydoves.compose.stability.runtime.TraceRecomposition
import kotlinx.coroutines.delay

private const val MAX_POST_LENGTH = 300

private val CustomLinkSpanListSaver =
    listSaver<List<CustomLinkSpan>, Any>(
        save = { links -> links.flatMap { listOf(it.startChar, it.endChar, it.uri) } },
        restore = { values ->
            values.chunked(3).mapNotNull { chunk ->
                val start = chunk.getOrNull(0) as? Int
                val end = chunk.getOrNull(1) as? Int
                val uri = chunk.getOrNull(2) as? String
                if (start != null && end != null && uri != null) {
                    CustomLinkSpan(startChar = start, endChar = end, uri = uri)
                } else {
                    null
                }
            }
        },
    )

@TraceRecomposition(traceStates = true)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PostEditDialog(
    state: PostEditUiState,
    mentionSuggestions: List<AuthorProfile>,
    onMentionQueryChange: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (text: String, customLinks: List<CustomLinkSpan>, langs: List<String>, alts: List<String>?, labels: List<String>) -> Unit,
) {
    if (!state.visible) return
    val target = state.target
    val post = state.post
    var textValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var customLinks by rememberSaveable(stateSaver = CustomLinkSpanListSaver) {
        mutableStateOf<List<CustomLinkSpan>>(emptyList())
    }
    var selectedLang by rememberSaveable { mutableStateOf("") }
    var otherLangs by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var alts by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var selectedLabels by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var loadedKey by rememberSaveable { mutableStateOf("") }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showLinkTextDialog by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val currentOnMentionQueryChange by rememberUpdatedState(onMentionQueryChange)
    val primaryColor = MaterialTheme.colorScheme.primary
    val richTextVisualTransformation =
        remember(primaryColor, customLinks) {
            composeRichTextVisualTransformation(primaryColor, customLinks)
        }
    val initialLinks =
        remember(target) {
            target
                ?.links
                ?.map { link ->
                    CustomLinkSpan(
                        startChar = link.startChar,
                        endChar = link.endChar,
                        uri = link.uri,
                    )
                }.orEmpty()
        }

    SideEffect(target, post?.uri) {
        if (target == null) return@SideEffect
        val key = "${post?.uri}:${target.cid}"
        if (key == loadedKey) return@SideEffect
        loadedKey = key
        textValue = TextFieldValue(target.text, selection = TextRange(target.text.length))
        customLinks = initialLinks
        selectedLang = target.langs.firstOrNull().orEmpty()
        otherLangs = target.langs.drop(1)
        alts = target.imageAlts
        selectedLabels = emptyList()
    }
    SideEffect(state.loading, state.blocked, target != null) {
        if (!state.loading && state.blocked == null && target != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }
    val activeMention =
        remember(textValue.text, textValue.selection) {
            extractActiveMentionToken(textValue.text, textValue.selection.end)
        }
    SideEffect(activeMention?.second) {
        currentOnMentionQueryChange(activeMention?.second)
    }
    DisposableEffect(Unit) {
        onDispose { currentOnMentionQueryChange(null) }
    }

    val remaining =
        if (post != null) {
            PostEditRules.editTimeRemaining(post.indexedAtIso, post.createdAtIso)
        } else {
            0L
        }
    val effectiveLangs =
        if (selectedLang.isNotBlank()) {
            listOf(selectedLang) + otherLangs.filter { it != selectedLang }
        } else {
            emptyList()
        }
    val unchanged =
        target == null ||
            (
                textValue.text.trim() == target.text.trim() &&
                    effectiveLangs == target.langs &&
                    alts.size == target.imageAlts.size &&
                    alts.indices.none { alts[it].trim() != target.imageAlts[it].trim() } &&
                    customLinks == initialLinks &&
                    selectedLabels.isEmpty()
            )
    val canSave =
        !state.loading &&
            !state.saving &&
            state.blocked == null &&
            remaining > 0L &&
            !unchanged &&
            textValue.text.trim().isNotEmpty() &&
            textValue.text.length <= MAX_POST_LENGTH
    val remainingChars = MAX_POST_LENGTH - textValue.text.length

    val autoLanguageLabel = stringResource(R.string.post_edit_auto)
    val labelNames =
        mapOf(
            "porn" to stringResource(R.string.moderation_label_porn),
            "sexual" to stringResource(R.string.moderation_label_sexual),
            "nudity" to stringResource(R.string.moderation_label_nudity),
            "graphic-media" to stringResource(R.string.moderation_label_graphic),
            "violence" to stringResource(R.string.moderation_label_violence),
            "hate" to stringResource(R.string.moderation_label_hate),
            "spam" to stringResource(R.string.report_reason_spam),
        )

    Dialog(
        onDismissRequest = {
            if (!state.saving) onDismiss()
        },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                Column {
                    TopAppBar(
                        expandedHeight = 48.dp,
                        navigationIcon = {
                            TextButton(
                                enabled = !state.saving,
                                onClick = onDismiss,
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.post_edit_title),
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        actions = {
                            if (state.blocked == null && !state.loading && target != null) {
                                Button(
                                    onClick = {
                                        onSave(
                                            textValue.text.trim(),
                                            customLinks,
                                            effectiveLangs,
                                            if (target.imageAlts.isNotEmpty()) alts else null,
                                            selectedLabels,
                                        )
                                    },
                                    enabled = canSave,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.padding(end = 8.dp),
                                ) {
                                    if (state.saving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    } else {
                                        Text(stringResource(R.string.action_save))
                                    }
                                }
                            }
                        },
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            },
            bottomBar = {
                if (target != null && state.blocked == null) {
                    Surface(tonalElevation = 2.dp) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding(),
                        ) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IconButton(
                                    onClick = { showLinkTextDialog = true },
                                    enabled = !state.saving && !state.loading,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddLink,
                                        contentDescription = stringResource(R.string.cd_insert_link_text),
                                    )
                                }
                                AssistChip(
                                    onClick = { showLanguageDialog = true },
                                    enabled = !state.saving && !state.loading,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text =
                                                if (selectedLang.isBlank()) {
                                                    autoLanguageLabel
                                                } else {
                                                    selectedLang.uppercase()
                                                },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = remainingChars.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color =
                                        if (remainingChars <= 20) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                                CircularProgressIndicator(
                                    progress = {
                                        (textValue.text.length / MAX_POST_LENGTH.toFloat()).coerceIn(0f, 1f)
                                    },
                                    modifier =
                                        Modifier
                                            .padding(end = 8.dp)
                                            .size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    color =
                                        if (remainingChars <= 20) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    state.loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        }
                    }

                    state.blocked != null -> {
                        val message =
                            when (state.blocked) {
                                PostEditBlocked.EXPIRED -> {
                                    stringResource(R.string.post_edit_expired)
                                }

                                PostEditBlocked.ACCOUNT_TOO_NEW -> {
                                    stringResource(R.string.post_edit_account_too_new, state.waitDays)
                                }

                                PostEditBlocked.CHANGED -> {
                                    stringResource(R.string.post_edit_stale)
                                }
                            }
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    target != null -> {
                        PostEditRemainingTime(
                            indexedAtIso = post?.indexedAtIso.orEmpty(),
                            createdAtIso = post?.createdAtIso.orEmpty(),
                        )
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { updated ->
                                if (updated.text.length <= MAX_POST_LENGTH) {
                                    customLinks =
                                        RichTextFacetBuilder.adjustCustomLinks(
                                            customLinks,
                                            textValue.text,
                                            updated.text,
                                        )
                                    textValue = updated
                                }
                            },
                            enabled = !state.saving,
                            label = { Text(stringResource(R.string.post_edit_text)) },
                            visualTransformation = richTextVisualTransformation,
                            minLines = 8,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                        )
                        if (activeMention != null && mentionSuggestions.isNotEmpty()) {
                            OutlinedCard(
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    mentionSuggestions.take(6).forEachIndexed { index, actor ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        val (atIndex, _) = activeMention
                                                        val cursor =
                                                            textValue.selection.end.coerceIn(
                                                                atIndex,
                                                                textValue.text.length,
                                                            )
                                                        val insertion = "@${actor.handle} "
                                                        val updatedText =
                                                            textValue.text.replaceRange(
                                                                atIndex,
                                                                cursor,
                                                                insertion,
                                                            )
                                                        if (updatedText.length <= MAX_POST_LENGTH) {
                                                            customLinks =
                                                                RichTextFacetBuilder.adjustCustomLinks(
                                                                    customLinks,
                                                                    textValue.text,
                                                                    updatedText,
                                                                )
                                                            textValue =
                                                                TextFieldValue(
                                                                    text = updatedText,
                                                                    selection =
                                                                        TextRange(
                                                                            atIndex + insertion.length,
                                                                        ),
                                                                )
                                                            onMentionQueryChange(null)
                                                        }
                                                    }.padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            UserAvatar(avatarUrl = actor.avatar, size = 32.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text =
                                                        actor.displayName?.takeIf { it.isNotBlank() }
                                                            ?: actor.handle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "@${actor.handle}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (customLinks.isNotEmpty()) {
                            CustomLinkChipsRow(
                                text = textValue.text,
                                links = customLinks,
                                enabled = !state.saving,
                                onRemove = { index ->
                                    customLinks = customLinks.filterIndexed { i, _ -> i != index }
                                },
                            )
                        }
                        if (target.imageAlts.isNotEmpty()) {
                            target.imageAlts.indices.forEach { index ->
                                OutlinedTextField(
                                    value = alts.getOrElse(index) { "" },
                                    onValueChange = { value ->
                                        alts =
                                            alts.toMutableList().also {
                                                if (index < it.size) it[index] = value
                                            }
                                    },
                                    enabled = !state.saving,
                                    label = {
                                        Text(
                                            stringResource(
                                                R.string.post_edit_image_alt,
                                                index + 1,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        if (target.canLabel || target.labels.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.post_edit_labels),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (target.labels.isNotEmpty()) {
                                Text(
                                    text =
                                        target.labels.joinToString(", ") {
                                            labelNames[it] ?: it
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (target.canLabel) {
                                labelNames.forEach { (value, name) ->
                                    if (value !in target.labels) {
                                        val checked = value in selectedLabels
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .toggleable(
                                                        value = checked,
                                                        enabled = !state.saving,
                                                        role = Role.Checkbox,
                                                    ) { next ->
                                                        selectedLabels =
                                                            if (next) {
                                                                selectedLabels + value
                                                            } else {
                                                                selectedLabels - value
                                                            }
                                                    },
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                enabled = !state.saving,
                                                onCheckedChange = null,
                                            )
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                                if (target.labels.isNotEmpty()) {
                                    Text(
                                        text = stringResource(R.string.post_edit_labels_locked),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (state.error != null) {
                            Text(
                                text = state.error.asString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        PostLanguageDialog(
            selectedLang = selectedLang,
            onDismiss = { showLanguageDialog = false },
            onSelect = { code ->
                selectedLang = code
                showLanguageDialog = false
            },
        )
    }

    if (showLinkTextDialog) {
        val selection = textValue.selection
        val selStart = minOf(selection.start, selection.end).coerceIn(0, textValue.text.length)
        val selEnd = maxOf(selection.start, selection.end).coerceIn(selStart, textValue.text.length)
        val selectedLabel = textValue.text.substring(selStart, selEnd)
        LinkTextDialog(
            initialLabel = selectedLabel,
            onDismiss = { showLinkTextDialog = false },
            onInsert = { label, url ->
                val cleanLabel = label.trim()
                val cleanUrl = url.trim()
                if (cleanLabel.isNotEmpty() &&
                    (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://"))
                ) {
                    val before = textValue.text.substring(0, selStart)
                    val after = textValue.text.substring(selEnd)
                    val newText = before + cleanLabel + after
                    if (newText.length <= MAX_POST_LENGTH) {
                        val shifted =
                            RichTextFacetBuilder
                                .adjustCustomLinks(customLinks, textValue.text, newText)
                                .filterNot {
                                    selStart < it.endChar && (selStart + cleanLabel.length) > it.startChar
                                }
                        customLinks =
                            shifted +
                            CustomLinkSpan(
                                startChar = selStart,
                                endChar = selStart + cleanLabel.length,
                                uri = cleanUrl,
                            )
                        textValue = TextFieldValue(newText, TextRange(selStart + cleanLabel.length))
                    }
                }
                showLinkTextDialog = false
            },
        )
    }
}

@TraceRecomposition(traceStates = true)
@Composable
private fun PostEditRemainingTime(
    indexedAtIso: String,
    createdAtIso: String,
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(indexedAtIso, createdAtIso) {
        while (true) {
            now = System.currentTimeMillis()
            if (PostEditRules.editTimeRemaining(indexedAtIso, createdAtIso, now) <= 0L) break
            delay(1000)
        }
    }
    val remaining = PostEditRules.editTimeRemaining(indexedAtIso, createdAtIso, now)
    if (remaining > 0L) {
        Text(
            text =
                stringResource(
                    R.string.post_edit_remaining,
                    PostEditRules.formatRemaining(remaining),
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            text = stringResource(R.string.post_edit_expired),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
internal fun PostEditHistoryDialog(
    state: PostEditHistoryUiState,
    onDismiss: () -> Unit,
) {
    if (!state.visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.post_edit_history)) },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    state.loading -> {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }

                    state.error != null -> {
                        Text(
                            text = state.error.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    state.versions.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.post_edit_history_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    else -> {
                        state.versions.forEachIndexed { index, version ->
                            PostEditHistoryVersion(
                                version = version,
                                previous = state.versions.getOrNull(index + 1),
                                label =
                                    when {
                                        index == state.versions.lastIndex -> {
                                            stringResource(R.string.post_edit_original)
                                        }

                                        index == 0 -> {
                                            stringResource(R.string.post_edited)
                                        }

                                        else -> {
                                            stringResource(R.string.post_edit_previous)
                                        }
                                    },
                            )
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

@Composable
private fun PostEditHistoryVersion(
    version: PostUiModel,
    previous: PostUiModel?,
    label: String,
) {
    val altChanged = previous != null && version.images.map { it.alt } != previous.images.map { it.alt }
    val langChanged = previous != null && version.langs != previous.langs
    val timestamp =
        remember(version.editedAt, version.createdAtIso) {
            formatFullDateTime(version.editedAt ?: version.createdAtIso).orEmpty()
        }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (timestamp.isNotBlank()) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (version.text.isNotBlank()) {
            Text(
                text = version.text,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (version.images.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                version.images.forEach { image ->
                    AsyncImage(
                        model = image.thumbUrl,
                        contentDescription = image.alt.takeIf { it.isNotBlank() },
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(6.dp)),
                    )
                }
            }
        }
        if (altChanged || langChanged) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (altChanged) {
                    HistoryBadge(stringResource(R.string.post_edit_alt_changed))
                }
                if (langChanged) {
                    HistoryBadge(stringResource(R.string.post_edit_lang_changed))
                }
            }
        }
        if (version.replyCount > 0 || version.repostCount > 0 || version.likeCount > 0) {
            Text(
                text =
                    stringResource(
                        R.string.post_edit_counts,
                        version.replyCount,
                        version.repostCount,
                        version.likeCount,
                    ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun HistoryBadge(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}
