package com.rmc8.android.urara.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rmc8.android.urara.R
import com.rmc8.android.urara.ui.PostEditBlocked
import com.rmc8.android.urara.ui.PostEditHistoryUiState
import com.rmc8.android.urara.ui.PostEditUiState
import com.rmc8.android.urara.ui.timeline.PostLanguageDialog
import com.rmc8.android.urara.ui.timeline.PostUiModel
import com.rmc8.android.urara.ui.util.PostEditRules
import com.rmc8.android.urara.ui.util.asString
import kotlinx.coroutines.delay

private const val MAX_POST_LENGTH = 300

@Composable
internal fun PostEditDialog(
    state: PostEditUiState,
    onDismiss: () -> Unit,
    onSave: (text: String, langs: List<String>, alts: List<String>?, labels: List<String>) -> Unit,
) {
    if (!state.visible) return
    val target = state.target
    val post = state.post
    var text by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("") }
    var otherLangs by remember { mutableStateOf<List<String>>(emptyList()) }
    var alts by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedLabels by remember { mutableStateOf<List<String>>(emptyList()) }
    var loadedKey by remember { mutableStateOf("") }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(target, post?.uri) {
        if (target == null) return@LaunchedEffect
        val key = "${post?.uri}:${target.cid}"
        if (key == loadedKey) return@LaunchedEffect
        loadedKey = key
        text = target.text
        selectedLang = target.langs.firstOrNull().orEmpty()
        otherLangs = target.langs.drop(1)
        alts = target.imageAlts
        selectedLabels = emptyList()
    }
    LaunchedEffect(state.visible) {
        while (state.visible) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val remaining =
        if (post != null) {
            PostEditRules.editTimeRemaining(post.indexedAtIso, post.createdAtIso, now)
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
                text.trim() == target.text.trim() &&
                    effectiveLangs == target.langs &&
                    alts.size == target.imageAlts.size &&
                    alts.indices.none { alts[it].trim() != target.imageAlts[it].trim() } &&
                    selectedLabels.isEmpty()
            )
    val canSave =
        !state.loading &&
            !state.saving &&
            state.blocked == null &&
            remaining > 0L &&
            !unchanged &&
            text.trim().isNotEmpty() &&
            text.length <= MAX_POST_LENGTH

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

    AlertDialog(
        onDismissRequest = {
            if (!state.saving) onDismiss()
        },
        title = { Text(stringResource(R.string.post_edit_title)) },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        OutlinedTextField(
                            value = text,
                            onValueChange = { value ->
                                if (value.length <= MAX_POST_LENGTH) text = value
                            },
                            enabled = !state.saving,
                            label = { Text(stringResource(R.string.post_edit_text)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = { showLanguageDialog = true },
                            enabled = !state.saving,
                        ) {
                            Text(
                                stringResource(R.string.composer_lang_title) +
                                    ": " +
                                    selectedLang.ifBlank { autoLanguageLabel },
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
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                enabled = !state.saving,
                                                onCheckedChange = { next ->
                                                    selectedLabels =
                                                        if (next) {
                                                            selectedLabels + value
                                                        } else {
                                                            selectedLabels - value
                                                        }
                                                },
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
        },
        confirmButton = {
            if (state.blocked == null && !state.loading && target != null) {
                TextButton(
                    enabled = canSave,
                    onClick = {
                        onSave(
                            text.trim(),
                            effectiveLangs,
                            if (target.imageAlts.isNotEmpty()) alts else null,
                            selectedLabels,
                        )
                    },
                ) {
                    if (state.saving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !state.saving,
                onClick = onDismiss,
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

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
