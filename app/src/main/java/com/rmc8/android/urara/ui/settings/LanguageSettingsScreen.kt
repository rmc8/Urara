package com.rmc8.android.urara.ui.settings

import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rmc8.android.urara.R
import com.rmc8.android.urara.data.local.LocalAppSettings

private data class AppLanguageOption(
    val tag: String?,
    val nativeLabel: String,
)

private val APP_LANGUAGE_OPTIONS =
    listOf(
        AppLanguageOption(null, ""),
        AppLanguageOption("en", "English"),
        AppLanguageOption("ja", "日本語"),
        AppLanguageOption("pt", "Português"),
        AppLanguageOption("es", "Español"),
        AppLanguageOption("de", "Deutsch"),
        AppLanguageOption("fr", "Français"),
        AppLanguageOption("ko", "한국어"),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSettingsScreen(
    localSettings: LocalAppSettings = LocalAppSettings(),
    onSelectPrimaryPostLanguage: (String) -> Unit = {},
    onToggleContentLanguage: (String) -> Unit = {},
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTag by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
                if (locales == null || locales.isEmpty) null else locales.get(0).language
            } else {
                null
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                expandedHeight = 48.dp,
                title = {
                    Text(
                        text = stringResource(R.string.drawer_language),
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
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            item(key = "section_app_language") {
                Text(
                    text = stringResource(R.string.language_section_app),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
                )
            }
            items(APP_LANGUAGE_OPTIONS, key = { it.tag ?: "system" }) { option ->
                val isSelected = selectedTag == option.tag
                val label =
                    if (option.tag == null) {
                        stringResource(R.string.theme_mode_system)
                    } else {
                        option.nativeLabel
                    }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedTag = option.tag
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val localeManager = context.getSystemService(LocaleManager::class.java)
                                    localeManager?.applicationLocales =
                                        if (option.tag == null) {
                                            LocaleList.getEmptyLocaleList()
                                        } else {
                                            LocaleList.forLanguageTags(option.tag)
                                        }
                                } else {
                                    val intent =
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    runCatching { context.startActivity(intent) }
                                }
                            }.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        if (option.tag != null) {
                            Text(
                                text = option.tag.uppercase(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    TextButton(
                        onClick = {
                            val intent =
                                Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(stringResource(R.string.language_open_system_settings))
                    }
                }
            }
            item(key = "section_primary_post_language") {
                Text(
                    text = stringResource(R.string.language_section_post),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
                )
            }
            items(
                items = APP_LANGUAGE_OPTIONS.filter { it.tag != null },
                key = { "post_${it.tag}" },
            ) { option ->
                val code = option.tag ?: return@items
                val isSelected = localSettings.primaryPostLanguage == code
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPrimaryPostLanguage(code) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = option.nativeLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            item(key = "section_content_languages") {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.language_section_content),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.language_section_content_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                items = APP_LANGUAGE_OPTIONS.filter { it.tag != null },
                key = { "content_${it.tag}" },
            ) { option ->
                val code = option.tag ?: return@items
                val isChecked = code in localSettings.contentLanguages
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onToggleContentLanguage(code) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = option.nativeLabel,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = null,
                    )
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}
