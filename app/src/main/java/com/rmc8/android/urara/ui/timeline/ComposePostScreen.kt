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
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalResources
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposePostScreen(
    onBackClick: () -> Unit,
    onAddAccountClick: () -> Unit = {},
    onReauthAccountClick: (UserSession) -> Unit = {},
    defaultPostLanguage: String? = null,
    requireAltText: Boolean = false,
    drafts: List<PostDraft> = emptyList(),
    onSaveDraft: (PostDraft) -> Unit = {},
    onDeleteDraft: (String) -> Unit = {},
    pendingSharePayload: SharedPostPayload? = null,
    onConsumeSharePayload: () -> Unit = {},
    viewModel: TimelineViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var textValue by remember { mutableStateOf(TextFieldValue("")) }
    var customLinks by remember { mutableStateOf<List<CustomLinkSpan>>(emptyList()) }
    var attachedImages by remember { mutableStateOf<List<AttachedImageDraft>>(emptyList()) }
    var attachedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var linkCard by remember { mutableStateOf<LinkCardDraft?>(null) }
    var dismissedDetectedUrl by remember { mutableStateOf<String?>(null) }
    var altEditIndex by remember { mutableStateOf<Int?>(null) }
    var showLinkTextDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showReplyControlDialog by remember { mutableStateOf(false) }
    var showAccountPickerDialog by remember { mutableStateOf(false) }
    var showDraftsDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val richTextVisualTransformation =
        remember(primaryColor) {
            composeRichTextVisualTransformation(primaryColor)
        }
    var loadedDraftId by remember { mutableStateOf<String?>(null) }
    var selectedAccountDid by remember(uiState.currentUserDid) { mutableStateOf(uiState.currentUserDid) }
    val selectedAccount =
        remember(uiState.savedAccounts, selectedAccountDid) {
            uiState.savedAccounts.firstOrNull { it.did == selectedAccountDid }
        }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var selectedLang by remember(defaultPostLanguage) {
        mutableStateOf(
            defaultPostLanguage?.takeIf { it in SUPPORTED_POST_LANGUAGES.map { l -> l.first } }
                ?: Locale.getDefault().language.takeIf { it in SUPPORTED_POST_LANGUAGES.map { l -> l.first } }
                ?: "en",
        )
    }
    var replyRestriction by remember { mutableStateOf(ReplyRestriction.EVERYONE) }
    var disableQuotes by remember { mutableStateOf(false) }
    var threadExtras by remember { mutableStateOf<List<ThreadExtraDraft>>(emptyList()) }
    var activeExtraImageIndex by remember { mutableStateOf<Int?>(null) }
    val remaining = 300 - textValue.text.length
    val accentColor = MaterialTheme.colorScheme.primary
    val activeMention =
        remember(textValue.text, textValue.selection) {
            extractActiveMentionToken(textValue.text, textValue.selection.end)
        }

    SideEffect(pendingSharePayload) {
        val payload = pendingSharePayload ?: return@SideEffect
        val sharedText = payload.text.take(300)
        if (sharedText.isNotBlank()) {
            textValue = TextFieldValue(text = sharedText, selection = TextRange(sharedText.length))
        }
        if (payload.imageUris.isNotEmpty()) {
            attachedImages = payload.imageUris.take(4).map { AttachedImageDraft(it) }
            attachedVideoUri = null
            linkCard = null
        }
        onConsumeSharePayload()
    }

    SideEffect(uiState.composePrefillText) {
        val prefill = uiState.composePrefillText ?: return@SideEffect
        if (textValue.text.isEmpty()) {
            textValue = TextFieldValue(text = prefill, selection = TextRange(prefill.length))
        }
        viewModel.setComposePrefillText(null)
    }

    SideEffect(activeMention?.second) {
        viewModel.updateMentionQuery(activeMention?.second)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearMentionSuggestions() }
    }

    val imagePickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
        ) { uris ->
            if (uris.isNotEmpty()) {
                attachedImages = (attachedImages + uris.map { AttachedImageDraft(it) }).take(4)
                attachedVideoUri = null
                linkCard = null
            }
        }

    val videoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                attachedVideoUri = uri
                attachedImages = emptyList()
                linkCard = null
            }
        }

    val extraImagePickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4),
        ) { uris ->
            val idx = activeExtraImageIndex
            activeExtraImageIndex = null
            if (idx != null && uris.isNotEmpty() && idx in threadExtras.indices) {
                threadExtras =
                    threadExtras.mapIndexed { i, item ->
                        if (i == idx) {
                            item.copy(images = (item.images + uris.map { AttachedImageDraft(it) }).take(4))
                        } else {
                            item
                        }
                    }
            }
        }

    val cameraLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture(),
        ) { success ->
            val capturedUri = pendingCameraUri
            pendingCameraUri = null
            if (success && capturedUri != null) {
                attachedImages = (attachedImages + AttachedImageDraft(capturedUri)).take(4)
                linkCard = null
            }
        }

    SideEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message.asString(context))
            viewModel.clearError()
        }
    }

    val detectedUrl = remember(textValue.text) { RichTextFacetBuilder.extractFirstUrl(textValue.text) }
    LaunchedEffect(detectedUrl, attachedImages.isEmpty()) {
        if (detectedUrl != null &&
            attachedImages.isEmpty() &&
            linkCard == null &&
            dismissedDetectedUrl != detectedUrl
        ) {
            linkCard = LinkCardDraft(uri = detectedUrl, isLoading = true)
            val preview = viewModel.fetchLinkPreview(detectedUrl)
            linkCard =
                if (preview != null) {
                    LinkCardDraft(
                        uri = preview.uri,
                        title = preview.title,
                        description = preview.description,
                        thumbUrl = preview.thumbUrl,
                        isLoading = false,
                        associatedRefs = preview.associatedRefs,
                    )
                } else {
                    LinkCardDraft(uri = detectedUrl, isLoading = false)
                }
        }
    }

    val extrasValid = threadExtras.all { it.text.text.isNotBlank() || it.images.isNotEmpty() }
    val canSubmit =
        !uiState.isPosting && extrasValid && (
            textValue.text.isNotBlank() ||
                attachedImages.isNotEmpty() ||
                attachedVideoUri != null ||
                linkCard?.uri?.trim()?.let { it.startsWith("http://") || it.startsWith("https://") } == true ||
                uiState.quotingPost != null
        )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    expandedHeight = 48.dp,
                    navigationIcon = {
                        TextButton(
                            onClick = {
                                if (textValue.text.isNotBlank() || attachedImages.isNotEmpty()) {
                                    showDiscardDialog = true
                                } else {
                                    viewModel.setQuoteTarget(null)
                                    onBackClick()
                                }
                            },
                            enabled = !uiState.isPosting,
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                    title = {
                        Text(
                            text = stringResource(R.string.composer_title),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    actions = {
                        if (textValue.text.isNotBlank() || attachedImages.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val draftId = loadedDraftId ?: UUID.randomUUID().toString()
                                    onSaveDraft(
                                        PostDraft(
                                            id = draftId,
                                            text = textValue.text,
                                            lang = selectedLang,
                                            imageUris = attachedImages.map { it.uri.toString() },
                                            imageAlts = attachedImages.map { it.alt },
                                        ),
                                    )
                                    loadedDraftId = draftId
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            resources.getString(R.string.composer_draft_saved),
                                        )
                                    }
                                },
                                enabled = !uiState.isPosting,
                            ) {
                                Text(stringResource(R.string.composer_save_draft))
                            }
                        } else if (drafts.isNotEmpty()) {
                            TextButton(
                                onClick = { showDraftsDialog = true },
                                enabled = !uiState.isPosting,
                            ) {
                                Text(stringResource(R.string.composer_drafts_count, drafts.size))
                            }
                        }
                        Button(
                            onClick = {
                                if (requireAltText && attachedImages.any { it.alt.isBlank() }) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            resources.getString(R.string.composer_alt_required_error),
                                        )
                                    }
                                    return@Button
                                }
                                viewModel.createPost(
                                    text = textValue.text,
                                    customLinks = customLinks,
                                    images = attachedImages,
                                    videoUri = attachedVideoUri,
                                    linkCard = linkCard,
                                    langs = listOf(selectedLang),
                                    replyRestriction = replyRestriction,
                                    disableQuotes = disableQuotes,
                                    extraPosts =
                                        threadExtras.map {
                                            ThreadPostSubmitItem(text = it.text.text, images = it.images)
                                        },
                                    accountDid = selectedAccountDid,
                                    context = context,
                                    onSuccess = {
                                        loadedDraftId?.let(onDeleteDraft)
                                        onBackClick()
                                    },
                                )
                            },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            if (uiState.isPosting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text(stringResource(R.string.composer_submit))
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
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
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AssistChip(
                            onClick = { showReplyControlDialog = true },
                            enabled = !uiState.isPosting,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(replyRestriction.labelResId()),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                        AssistChip(
                            onClick = { showLanguageDialog = true },
                            enabled = !uiState.isPosting,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(selectedLang.uppercase()) },
                        )
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !uiState.isPosting && attachedImages.size < 4,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = stringResource(R.string.cd_attach_image),
                            )
                        }
                        IconButton(
                            onClick = {
                                val uri = ImageAttachmentProcessor.createCameraCaptureUri(context)
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            },
                            enabled = !uiState.isPosting && attachedImages.size < 4,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.cd_take_photo),
                            )
                        }
                        IconButton(
                            onClick = {
                                videoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            enabled = !uiState.isPosting && attachedImages.isEmpty() && attachedVideoUri == null,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = stringResource(R.string.cd_attach_video),
                            )
                        }
                        IconButton(
                            onClick = { showLinkTextDialog = true },
                            enabled = !uiState.isPosting,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddLink,
                                contentDescription = stringResource(R.string.cd_insert_link_text),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (linkCard == null) {
                                    linkCard = LinkCardDraft(uri = detectedUrl ?: "https://")
                                } else {
                                    dismissedDetectedUrl = linkCard?.uri
                                    linkCard = null
                                }
                            },
                            enabled = !uiState.isPosting && attachedImages.isEmpty(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = stringResource(R.string.cd_attach_link),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "$remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color =
                                if (remaining <= 20) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        CircularProgressIndicator(
                            progress = { (textValue.text.length / 300f).coerceIn(0f, 1f) },
                            modifier =
                                Modifier
                                    .padding(end = 8.dp)
                                    .size(22.dp),
                            strokeWidth = 2.5.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            color =
                                if (remaining <= 20) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                        )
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
        ) {
            val handle = selectedAccount?.handle ?: uiState.currentUserHandle
            if (!handle.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !uiState.isPosting) {
                                showAccountPickerDialog = true
                            }.padding(vertical = 4.dp)
                            .padding(bottom = 4.dp),
                ) {
                    UserAvatar(
                        avatarUrl = selectedAccount?.avatarUrl ?: uiState.currentUserAvatarUrl,
                        size = 36.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val displayName =
                            selectedAccount?.displayName?.takeIf { it.isNotBlank() }
                                ?: uiState.currentUserDisplayName
                                ?: handle
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@$handle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = stringResource(R.string.composer_switch_account),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Value-based text fields and VisualTransformation are deprecated; migrate this field to
            // the state-based OutlinedTextField with OutputTransformation.
            @Suppress("DEPRECATION")
            val linkHighlightTransformation =
                remember(customLinks, accentColor, primaryColor) {
                    VisualTransformation { annotated ->
                        val raw = annotated.text
                        TransformedText(
                            buildAnnotatedString {
                                append(raw)
                                COMPOSER_HIGHLIGHT_REGEX.findAll(raw).forEach { match ->
                                    addStyle(
                                        SpanStyle(color = primaryColor),
                                        match.range.first,
                                        match.range.last + 1,
                                    )
                                }
                                customLinks.forEach { span ->
                                    if (span.startChar in 0 until span.endChar && span.endChar <= raw.length) {
                                        addStyle(
                                            SpanStyle(
                                                color = accentColor,
                                                textDecoration = TextDecoration.Underline,
                                            ),
                                            span.startChar,
                                            span.endChar,
                                        )
                                    }
                                }
                            },
                            OffsetMapping.Identity,
                        )
                    }
                }

            OutlinedTextField(
                value = textValue,
                onValueChange = { updated ->
                    val oldText = textValue.text
                    if (updated.text != oldText) {
                        customLinks = RichTextFacetBuilder.adjustCustomLinks(customLinks, oldText, updated.text)
                    }
                    textValue = updated
                },
                placeholder = { Text(stringResource(R.string.composer_placeholder)) },
                minLines = 6,
                enabled = !uiState.isPosting,
                visualTransformation = linkHighlightTransformation,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = Color.Transparent,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
            )
            if (textValue.text.length > 300) {
                OutlinedButton(
                    onClick = {
                        val chunks = splitTextForThread(textValue.text, maxLen = 300)
                        if (chunks.isNotEmpty()) {
                            textValue = TextFieldValue(chunks.first())
                            val extraChunks =
                                chunks.drop(1).map { chunk ->
                                    ThreadExtraDraft(text = TextFieldValue(chunk))
                                }
                            threadExtras = extraChunks + threadExtras
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.composer_auto_split_thread))
                }
            }

            if (activeMention != null && uiState.mentionSuggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.mentionSuggestions.take(6).forEachIndexed { index, actor ->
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
                                            val cursor = textValue.selection.end.coerceIn(atIndex, textValue.text.length)
                                            val insertion = "@${actor.handle} "
                                            val updatedText = textValue.text.replaceRange(atIndex, cursor, insertion)
                                            if (updatedText.length <= 300) {
                                                customLinks =
                                                    RichTextFacetBuilder.adjustCustomLinks(
                                                        customLinks,
                                                        textValue.text,
                                                        updatedText,
                                                    )
                                                val newCursor = atIndex + insertion.length
                                                textValue =
                                                    TextFieldValue(
                                                        text = updatedText,
                                                        selection = TextRange(newCursor),
                                                    )
                                                viewModel.clearMentionSuggestions()
                                            }
                                        }.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                UserAvatar(avatarUrl = actor.avatar, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = actor.displayName?.takeIf { it.isNotBlank() } ?: actor.handle,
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
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (customLinks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                CustomLinkChipsRow(
                    text = textValue.text,
                    links = customLinks,
                    enabled = !uiState.isPosting,
                    onRemove = { index ->
                        customLinks = customLinks.filterIndexed { i, _ -> i != index }
                    },
                )
            }

            if (attachedVideoUri != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(R.string.composer_video_attached),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        IconButton(
                            onClick = { attachedVideoUri = null },
                            enabled = !uiState.isPosting,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_close),
                            )
                        }
                    }
                }
            }

            if (attachedImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                AttachedImagesStrip(
                    images = attachedImages,
                    enabled = !uiState.isPosting,
                    onEditAlt = { index -> altEditIndex = index },
                    onRemove = { index ->
                        attachedImages = attachedImages.filterIndexed { i, _ -> i != index }
                    },
                )
            }

            val currentLink = linkCard
            if (currentLink != null) {
                Spacer(modifier = Modifier.height(12.dp))
                LinkCardEditor(
                    draft = currentLink,
                    enabled = !uiState.isPosting,
                    onChange = { linkCard = it },
                    onFetchPreview = { url ->
                        coroutineScope.launch {
                            linkCard = currentLink.copy(isLoading = true)
                            val preview = viewModel.fetchLinkPreview(url)
                            linkCard =
                                if (preview != null) {
                                    LinkCardDraft(
                                        uri = preview.uri,
                                        title = preview.title,
                                        description = preview.description,
                                        thumbUrl = preview.thumbUrl,
                                        isLoading = false,
                                        associatedRefs = preview.associatedRefs,
                                    )
                                } else {
                                    currentLink.copy(isLoading = false)
                                }
                        }
                    },
                    onDismiss = {
                        dismissedDetectedUrl = currentLink.uri
                        linkCard = null
                    },
                )
            }

            val quoting = uiState.quotingPost
            if (quoting != null) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedCard(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                UserAvatar(
                                    avatarUrl = quoting.authorAvatarUrl,
                                    size = 22.dp,
                                )
                                Text(
                                    text = quoting.authorDisplayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "@${quoting.authorHandle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.setQuoteTarget(null) },
                                enabled = !uiState.isPosting,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        if (quoting.text.isNotBlank()) {
                            Text(
                                text = quoting.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            val threadAvatarUrl = selectedAccount?.avatarUrl ?: uiState.currentUserAvatarUrl
            threadExtras.forEachIndexed { idx, extra ->
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(44.dp),
                    ) {
                        VerticalDivider(
                            thickness = 2.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.height(12.dp),
                        )
                        UserAvatar(
                            avatarUrl = threadAvatarUrl,
                            size = 36.dp,
                        )
                        if (idx < threadExtras.lastIndex) {
                            Spacer(modifier = Modifier.height(4.dp))
                            VerticalDivider(
                                thickness = 2.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.composer_thread_post_number, idx + 2),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                val extraRemaining = 300 - extra.text.text.length
                                Text(
                                    text = extraRemaining.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color =
                                        if (extraRemaining <=
                                            20
                                        ) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                                IconButton(
                                    onClick = {
                                        activeExtraImageIndex = idx
                                        extraImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !uiState.isPosting && extra.images.size < 4,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = stringResource(R.string.cd_attach_image),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        threadExtras = threadExtras.filterIndexed { i, _ -> i != idx }
                                    },
                                    enabled = !uiState.isPosting,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_close),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = extra.text,
                            visualTransformation = richTextVisualTransformation,
                            onValueChange = { updated ->
                                if (updated.text.length <= 300) {
                                    threadExtras =
                                        threadExtras.mapIndexed { i, item ->
                                            if (i == idx) item.copy(text = updated) else item
                                        }
                                }
                            },
                            placeholder = { Text(stringResource(R.string.composer_thread_placeholder)) },
                            minLines = 2,
                            enabled = !uiState.isPosting,
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (extra.images.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            // Plain Row instead of LazyRow: this column sits inside a
                            // height(IntrinsicSize.Min) Row, and intrinsic measurement of a
                            // SubcomposeLayout (LazyRow) throws IllegalStateException.
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            ) {
                                extra.images.forEachIndexed { imgIdx, draft ->
                                    Box(modifier = Modifier.size(72.dp)) {
                                        AsyncImage(
                                            model = draft.uri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(8.dp)),
                                        )
                                        IconButton(
                                            onClick = {
                                                threadExtras =
                                                    threadExtras.mapIndexed { i, item ->
                                                        if (i == idx) {
                                                            item.copy(images = item.images.filterIndexed { j, _ -> j != imgIdx })
                                                        } else {
                                                            item
                                                        }
                                                    }
                                            },
                                            modifier =
                                                Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.cd_close),
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (threadExtras.size < 9 && attachedVideoUri == null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { threadExtras = threadExtras + ThreadExtraDraft() },
                    enabled = !uiState.isPosting,
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.composer_add_thread_post))
                }
            }
        }
    }

    ComposePostDialogs(
        showLinkTextDialog = showLinkTextDialog,
        textValue = textValue,
        customLinks = customLinks,
        onDismissLinkTextDialog = { showLinkTextDialog = false },
        onInsertLinkText = { newTextValue, updatedLinks ->
            textValue = newTextValue
            customLinks = updatedLinks
        },
        showLanguageDialog = showLanguageDialog,
        selectedLang = selectedLang,
        onDismissLanguageDialog = { showLanguageDialog = false },
        onSelectLanguage = { selectedLang = it },
        showReplyControlDialog = showReplyControlDialog,
        replyRestriction = replyRestriction,
        disableQuotes = disableQuotes,
        onToggleDisableQuotes = { disableQuotes = !disableQuotes },
        onDismissReplyControlDialog = { showReplyControlDialog = false },
        onSelectReplyRestriction = { replyRestriction = it },
        showAccountPickerDialog = showAccountPickerDialog,
        savedAccounts = uiState.savedAccounts,
        selectedAccountDid = selectedAccountDid,
        onDismissAccountPickerDialog = { showAccountPickerDialog = false },
        onSelectAccount = { account ->
            if (account.isSessionExpired) {
                onReauthAccountClick(account)
            } else {
                selectedAccountDid = account.did
            }
        },
        onAddAccountClick = onAddAccountClick,
        altEditIndex = altEditIndex,
        attachedImages = attachedImages,
        onDismissAltDialog = { altEditIndex = null },
        onSaveAlt = { index, newAlt ->
            attachedImages =
                attachedImages.mapIndexed { i, item ->
                    if (i == index) item.copy(alt = newAlt) else item
                }
        },
        showDraftsDialog = showDraftsDialog,
        drafts = drafts,
        onDismissDraftsDialog = { showDraftsDialog = false },
        onLoadDraft = { draft ->
            textValue = TextFieldValue(draft.text)
            selectedLang = draft.lang
            attachedImages =
                draft.imageUris.mapIndexed { idx, uriStr ->
                    AttachedImageDraft(
                        uri = Uri.parse(uriStr),
                        alt = draft.imageAlts.getOrElse(idx) { "" },
                    )
                }
            loadedDraftId = draft.id
        },
        onDeleteDraft = onDeleteDraft,
    )

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.composer_save_draft)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val draftId = loadedDraftId ?: UUID.randomUUID().toString()
                        onSaveDraft(
                            PostDraft(
                                id = draftId,
                                text = textValue.text,
                                lang = selectedLang,
                                imageUris = attachedImages.map { it.uri.toString() },
                                imageAlts = attachedImages.map { it.alt },
                            ),
                        )
                        showDiscardDialog = false
                        viewModel.setQuoteTarget(null)
                        onBackClick()
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { showDiscardDialog = false },
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = {
                            showDiscardDialog = false
                            viewModel.setQuoteTarget(null)
                            onBackClick()
                        },
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            },
        )
    }
}

private fun splitTextForThread(
    text: String,
    maxLen: Int = 300,
): List<String> {
    val result = mutableListOf<String>()
    var remaining = text.trim()
    while (remaining.length > maxLen) {
        val window = remaining.substring(0, maxLen)
        val splitAt =
            listOf(
                window.lastIndexOf('\n'),
                window.lastIndexOf('。'),
                window.lastIndexOf(". "),
                window.lastIndexOf(' '),
            ).maxOrNull()?.takeIf { it > maxLen / 2 }?.plus(1) ?: maxLen
        result += remaining.substring(0, splitAt).trimEnd()
        remaining = remaining.substring(splitAt).trimStart()
    }
    if (remaining.isNotEmpty()) {
        result += remaining
    }
    return result
}

private val COMPOSER_HIGHLIGHT_REGEX = Regex("""(https?://\S+|@[A-Za-z0-9._-]+|#[^\s#]+)""")

internal fun composeRichTextVisualTransformation(
    highlightColor: androidx.compose.ui.graphics.Color,
    customLinks: List<com.rmc8.android.urara.ui.util.CustomLinkSpan> = emptyList(),
): androidx.compose.ui.text.input.VisualTransformation =
    androidx.compose.ui.text.input.VisualTransformation { text ->
        val annotated =
            androidx.compose.ui.text.buildAnnotatedString {
                append(text.text)
                COMPOSER_HIGHLIGHT_REGEX.findAll(text.text).forEach { match ->
                    addStyle(
                        style =
                            androidx.compose.ui.text
                                .SpanStyle(color = highlightColor),
                        start = match.range.first,
                        end = match.range.last + 1,
                    )
                }
                customLinks.forEach { span ->
                    if (span.startChar in 0 until span.endChar && span.endChar <= text.text.length) {
                        addStyle(
                            style =
                                androidx.compose.ui.text.SpanStyle(
                                    color = highlightColor,
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                ),
                            start = span.startChar,
                            end = span.endChar,
                        )
                    }
                }
            }
        androidx.compose.ui.text.input.TransformedText(
            annotated,
            androidx.compose.ui.text.input.OffsetMapping.Identity,
        )
    }
