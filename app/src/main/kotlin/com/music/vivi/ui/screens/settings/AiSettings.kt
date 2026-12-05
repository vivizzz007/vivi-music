/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.api.OpenRouterService
import com.music.vivi.constants.AiProviderKey
import com.music.vivi.constants.AiTranscriptionPersistentKey
import com.music.vivi.constants.AiTranslationPersistentKey
import com.music.vivi.constants.AimlApiPreset
import com.music.vivi.constants.DeeplApiKey
import com.music.vivi.constants.DeeplFormalityKey
import com.music.vivi.constants.LanguageCodeToName
import com.music.vivi.constants.OpenRouterApiKey
import com.music.vivi.constants.OpenRouterBaseUrlKey
import com.music.vivi.constants.OpenRouterModelKey
import com.music.vivi.constants.TranslateLanguageKey
import com.music.vivi.constants.TranslateLyricsKey
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.ModernSwitch
import com.music.vivi.ui.component.TextFieldDialog
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    var aiProvider by rememberPreference(AiProviderKey, "OpenRouter")
    var openRouterApiKey by rememberPreference(OpenRouterApiKey, "")
    var openRouterBaseUrl by rememberPreference(OpenRouterBaseUrlKey, "https://openrouter.ai/api/v1/chat/completions")
    var openRouterModel by rememberPreference(OpenRouterModelKey, "google/gemini-2.5-flash-lite")
    var translateLanguage by rememberPreference(TranslateLanguageKey, "en")
    var deeplApiKey by rememberPreference(DeeplApiKey, "")
    var deeplFormality by rememberPreference(DeeplFormalityKey, "default")
    val (translateLyricsEnabled, onTranslateLyricsEnabledChange) = rememberPreference(
        TranslateLyricsKey,
        defaultValue = false
    )
    val (aiTranslationPersistent, onAiTranslationPersistentChange) = rememberPreference(
        AiTranslationPersistentKey,
        defaultValue = true
    )
    val (aiTranscriptionPersistent, onAiTranscriptionPersistentChange) = rememberPreference(
        AiTranscriptionPersistentKey,
        defaultValue = true
    )

    val coroutineScope = rememberCoroutineScope()

    val aiProviders = mapOf(
        "OpenRouter" to "https://openrouter.ai/api/v1/chat/completions",
        AimlApiPreset.NAME to AimlApiPreset.BASE_URL,
        "OpenAI" to "https://api.openai.com/v1/chat/completions",
        "Perplexity" to "https://api.perplexity.ai/chat/completions",
        "Claude" to "https://api.anthropic.com/v1/messages",
        "Gemini" to "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        "XAi" to "https://api.x.ai/v1/chat/completions",
        "Mistral" to "https://api.mistral.ai/v1/chat/completions",
        "DeepL" to "https://api.deepl.com/v2/translate",
        "Custom" to ""
    )

    val providerHelpText = mapOf(
        "OpenRouter" to stringResource(R.string.ai_provider_openrouter_help),
        AimlApiPreset.NAME to stringResource(R.string.ai_provider_aimlapi_help),
        "OpenAI" to stringResource(R.string.ai_provider_openai_help),
        "Perplexity" to stringResource(R.string.ai_provider_perplexity_help),
        "Claude" to stringResource(R.string.ai_provider_claude_help),
        "Gemini" to stringResource(R.string.ai_provider_gemini_help),
        "XAi" to stringResource(R.string.ai_provider_xai_help),
        "Mistral" to stringResource(R.string.ai_provider_mistral_help),
        "DeepL" to stringResource(R.string.ai_provider_deepl_help),
        "Custom" to ""
    )

    val modelsByProvider = mapOf(
        "OpenRouter" to listOf(
            "google/gemini-2.5-flash-lite",
            "google/gemini-2.5-flash",
            "x-ai/grok-4.1-fast",
            "deepseek/deepseek-v3.1-terminus:exacto",
            "openai/gpt-4o-mini",
            "google/gemini-3-flash-preview"
        ),
        AimlApiPreset.NAME to AimlApiPreset.MODELS,
        "OpenAI" to listOf(
            "gpt-4o-mini",
            "gpt-4o",
            "gpt-4-turbo"
        ),
        "Claude" to listOf(
            "claude-3-5-haiku-latest",
            "claude-3-5-sonnet-latest",
            "claude-3-opus-latest"
        ),
        //fixed issue with gemni
        "Gemini" to listOf(
            "gemini-2.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-1.5-flash",
            "gemini-3.5-flash",
            "gemini-3-flash",
            "gemini-3.1-flash-lite",
            "gemini-3.1-pro"
        ),
        "Perplexity" to listOf(
            "sonar",
            "sonar-pro",
            "sonar-reasoning"
        ),
        "XAi" to listOf(
            "grok-4-1-fast",
            "grok-vision-beta"
        ),
        "Mistral" to listOf(
            "mistral-large-latest",
            "mistral-medium-latest",
            "mistral-small-latest",
            "mistral-tiny-latest"
        ),
        "DeepL" to listOf(),
        "Custom" to listOf()
    )

    val commonModels = modelsByProvider[aiProvider] ?: listOf()

    var showProviderDialog by rememberSaveable { mutableStateOf(false) }
    var showProviderHelpDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showDeeplApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showDeeplFormalityDialog by rememberSaveable { mutableStateOf(false) }
    var showBaseUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomModelPickerDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomModelInput by rememberSaveable { mutableStateOf(false) }

    var fetchedCustomModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingCustomModels by remember { mutableStateOf(false) }
    var customModelsError by remember { mutableStateOf<String?>(null) }
    var customModelSearchQuery by rememberSaveable { mutableStateOf("") }

    fun loadCustomModels() {
        if (openRouterBaseUrl.isBlank()) {
            fetchedCustomModels = emptyList()
            customModelsError = null
            isFetchingCustomModels = false
            return
        }
        coroutineScope.launch {
            isFetchingCustomModels = true
            customModelsError = null
            val result = OpenRouterService.fetchModels(
                baseUrl = openRouterBaseUrl,
                apiKey = openRouterApiKey,
            )
            result.onSuccess { models ->
                fetchedCustomModels = models
            }.onFailure { error ->
                fetchedCustomModels = emptyList()
                customModelsError = error.message
            }
            isFetchingCustomModels = false
        }
    }

    LaunchedEffect(showCustomModelPickerDialog, openRouterBaseUrl, openRouterApiKey) {
        if (showCustomModelPickerDialog) {
            customModelSearchQuery = ""
            loadCustomModels()
        }
    }

    if (showProviderHelpDialog) {
        AlertDialog(
            onDismissRequest = { showProviderHelpDialog = false },
            confirmButton = {
                TextButton(onClick = { showProviderHelpDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            icon = { Icon(painterResource(R.drawable.info), null) },
            title = { Text(stringResource(R.string.ai_provider_help)) },
            text = { 
                Column {
                    providerHelpText.forEach { (provider, help) ->
                        if (help.isNotEmpty()) {
                            Text(
                                text = "$provider: $help",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        )
    }

    if (showProviderDialog) {
        EnumDialog(
            onDismiss = { showProviderDialog = false },
            onSelect = {
                aiProvider = it
                if (it != "Custom" && it != "DeepL") {
                    openRouterBaseUrl = aiProviders[it] ?: ""
                } else {
                    openRouterBaseUrl = ""
                }
                val modelsForProvider = modelsByProvider[it] ?: listOf()
                openRouterModel = if (modelsForProvider.isNotEmpty()) {
                    modelsForProvider[0]
                } else {
                    ""
                }
                fetchedCustomModels = emptyList()
                customModelsError = null
                showProviderDialog = false
            },
            title = stringResource(R.string.ai_provider),
            current = aiProvider,
            values = aiProviders.keys.toList(),
            valueText = { it }
        )
    }

    if (showLanguageDialog) {
        EnumDialog(
            onDismiss = { showLanguageDialog = false },
            onSelect = {
                translateLanguage = it
                showLanguageDialog = false
            },
            title = stringResource(R.string.ai_target_language),
            current = translateLanguage,
            values = LanguageCodeToName.keys.sortedBy { LanguageCodeToName[it] },
            valueText = { LanguageCodeToName[it] ?: it }
        )
    }

    if (showApiKeyDialog) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.ai_api_key)) },
            icon = { Icon(painterResource(R.drawable.key), null) },
            initialTextFieldValue = TextFieldValue(text = openRouterApiKey),
            onDone = {
                openRouterApiKey = it
                showApiKeyDialog = false
            },
            onDismiss = { showApiKeyDialog = false }
        )
    }

    if (showDeeplApiKeyDialog) {
        TextFieldDialog(
            title = { Text("DeepL ${stringResource(R.string.ai_api_key)}") },
            icon = { Icon(painterResource(R.drawable.key), null) },
            initialTextFieldValue = TextFieldValue(text = deeplApiKey),
            onDone = {
                deeplApiKey = it
                showDeeplApiKeyDialog = false
            },
            onDismiss = { showDeeplApiKeyDialog = false }
        )
    }

    if (showDeeplFormalityDialog) {
        EnumDialog(
            onDismiss = { showDeeplFormalityDialog = false },
            onSelect = {
                deeplFormality = it
                showDeeplFormalityDialog = false
            },
            title = stringResource(R.string.ai_deepl_formality),
            current = deeplFormality,
            values = listOf("default", "more", "less"),
            valueText = {
                when (it) {
                    "default" -> stringResource(R.string.ai_deepl_formality_default)
                    "more" -> stringResource(R.string.ai_deepl_formality_more)
                    "less" -> stringResource(R.string.ai_deepl_formality_less)
                    else -> it
                }
            }
        )
    }

    if (showBaseUrlDialog && aiProvider == "Custom") {
        TextFieldDialog(
            title = { Text(stringResource(R.string.ai_base_url)) },
            icon = { Icon(painterResource(R.drawable.link), null) },
            initialTextFieldValue = TextFieldValue(text = openRouterBaseUrl),
            onDone = {
                openRouterBaseUrl = it
                fetchedCustomModels = emptyList()
                customModelsError = null
                showBaseUrlDialog = false
            },
            onDismiss = { showBaseUrlDialog = false }
        )
    }

    if (showModelDialog) {
        EnumDialog(
            onDismiss = { showModelDialog = false },
            onSelect = {
                if (it == "custom_input") {
                    showCustomModelInput = true
                    showModelDialog = false
                } else {
                    openRouterModel = it
                    showModelDialog = false
                }
            },
            title = stringResource(R.string.ai_model),
            current = if (openRouterModel in commonModels) openRouterModel else "custom_input",
            values = commonModels + "custom_input",
            valueText = {
                if (it == "custom_input") "Custom" else it
            }
        )
    }

    if (showCustomModelPickerDialog) {
        val filteredModels = remember(fetchedCustomModels, customModelSearchQuery) {
            if (customModelSearchQuery.isBlank()) {
                fetchedCustomModels
            } else {
                fetchedCustomModels.filter { it.contains(customModelSearchQuery.trim(), ignoreCase = true) }
            }
        }

        AlertDialog(
            onDismissRequest = { showCustomModelPickerDialog = false },
            icon = { Icon(painterResource(R.drawable.discover_tune), contentDescription = null) },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.ai_model),
                        modifier = Modifier.weight(1f)
                    )
                    if (openRouterBaseUrl.isNotBlank()) {
                        IconButton(
                            onClick = { loadCustomModels() },
                            enabled = !isFetchingCustomModels
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.refresh),
                                contentDescription = stringResource(R.string.ai_custom_models_refresh),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when {
                        openRouterBaseUrl.isBlank() -> {
                            Text(
                                text = stringResource(R.string.ai_custom_models_base_url_required),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        isFetchingCustomModels -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularWavyProgressIndicator()
                                    Text(
                                        text = stringResource(R.string.ai_custom_models_loading),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        else -> {
                            val errorText = customModelsError
                            if (errorText != null) {
                                Text(
                                    text = errorText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            } else if (fetchedCustomModels.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.ai_custom_models_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            if (fetchedCustomModels.size > 6) {
                                OutlinedTextField(
                                    value = customModelSearchQuery,
                                    onValueChange = { customModelSearchQuery = it },
                                    singleLine = true,
                                    placeholder = { Text(stringResource(R.string.ai_custom_models_search)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.search),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (customModelSearchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { customModelSearchQuery = "" }) {
                                                Icon(
                                                    painter = painterResource(R.drawable.close),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                )
                            }

                            if (filteredModels.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                ) {
                                    items(filteredModels, key = { it }) { modelId ->
                                        val selected = modelId == openRouterModel
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    openRouterModel = modelId
                                                    showCustomModelPickerDialog = false
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selected,
                                                onClick = {
                                                    openRouterModel = modelId
                                                    showCustomModelPickerDialog = false
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = modelId,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCustomModelPickerDialog = false
                        showCustomModelInput = true
                    }
                ) {
                    Text(stringResource(R.string.ai_custom_models_manual))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomModelPickerDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    if (showCustomModelInput) {
        TextFieldDialog(
            title = { Text(stringResource(R.string.ai_model)) },
            icon = { Icon(painterResource(R.drawable.discover_tune), null) },
            initialTextFieldValue = TextFieldValue(text = openRouterModel),
            onDone = {
                openRouterModel = it
                showCustomModelInput = false
            },
            onDismiss = { showCustomModelInput = false }
        )
    }

    Column(
        Modifier
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )

        Text(
            text = stringResource(R.string.ai_lyrics_translation_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp, top = 16.dp)
        )

        val containerColor by animateColorAsState(
            targetValue = if (translateLyricsEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
            label = "containerColor"
        )

        val contentColor = if (translateLyricsEnabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Card(
            onClick = { onTranslateLyricsEnabledChange(!translateLyricsEnabled) },
            shape = RoundedCornerShape(50),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.ai_lyrics_translation),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor
                )
                ModernSwitch(
                    checked = translateLyricsEnabled,
                    onCheckedChange = onTranslateLyricsEnabledChange
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        ExpressiveSettingGroup(
            title = stringResource(R.string.ai_provider),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.explore_outlined),
                    title = { Text(stringResource(R.string.ai_provider)) },
                    searchKey = R.string.ai_provider,
                    description = { Text(aiProvider) },
                    enabled = translateLyricsEnabled,
                    onClick = { showProviderDialog = true },
                    trailingContent = {
                        IconButton(
                            onClick = { showProviderHelpDialog = true },
                            enabled = translateLyricsEnabled
                        ) {
                            Icon(
                                painterResource(R.drawable.info),
                                contentDescription = stringResource(R.string.ai_provider_help),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                ),
                if (aiProvider == "Custom") {
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.link),
                        title = { Text(stringResource(R.string.ai_base_url)) },
                        searchKey = R.string.ai_base_url,
                        description = { Text(openRouterBaseUrl.ifBlank { stringResource(R.string.not_set) }) },
                        enabled = translateLyricsEnabled,
                        onClick = { showBaseUrlDialog = true }
                    )
                } else {
                    null
                }
            ).filterNotNull()
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.ai_setup_guide),
            items = buildList {
                if (aiProvider == "DeepL") {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.key),
                            title = { Text("DeepL ${stringResource(R.string.ai_api_key)}") },
                            trailingContent = {
                                Text(
                                    if (deeplApiKey.isNotEmpty()) 
                                        "•".repeat(minOf(deeplApiKey.length, 8))
                                    else 
                                        stringResource(R.string.not_set)
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = { showDeeplApiKeyDialog = true }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.tune),
                            title = { Text(stringResource(R.string.ai_deepl_formality)) },
                            searchKey = R.string.ai_deepl_formality,
                            trailingContent = {
                                Text(
                                    when (deeplFormality) {
                                        "default" -> stringResource(R.string.ai_deepl_formality_default)
                                        "more" -> stringResource(R.string.ai_deepl_formality_more)
                                        "less" -> stringResource(R.string.ai_deepl_formality_less)
                                        else -> deeplFormality
                                    }
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = { showDeeplFormalityDialog = true }
                        )
                    )
                } else {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.key),
                            title = { Text(stringResource(R.string.ai_api_key)) },
                            searchKey = R.string.ai_api_key,
                            trailingContent = {
                                Text(
                                    if (openRouterApiKey.isNotEmpty()) 
                                        "•".repeat(minOf(openRouterApiKey.length, 8))
                                    else 
                                        stringResource(R.string.not_set)
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = { showApiKeyDialog = true }
                        )
                    )
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.discover_tune),
                            title = { Text(stringResource(R.string.ai_model)) },
                            searchKey = R.string.ai_model,
                            trailingContent = {
                                Text(
                                    text = openRouterModel.ifBlank { stringResource(R.string.not_set) },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = {
                                if (aiProvider == "Custom") {
                                    showCustomModelPickerDialog = true
                                } else {
                                    showModelDialog = true
                                }
                            }
                        )
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.ai_target_language),
            items = listOf(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.language),
                    title = { Text(stringResource(R.string.ai_target_language)) },
                    searchKey = R.string.ai_target_language,
                    trailingContent = { Text(LanguageCodeToName[translateLanguage] ?: translateLanguage) },
                    enabled = translateLyricsEnabled,
                    onClick = { showLanguageDialog = true }
                )
            )
        )

        Spacer(modifier = Modifier.height(27.dp))

        val persistenceOptions = listOf(
            Triple(R.drawable.translate, R.string.keep_ai_translation_persistent to R.string.keep_ai_translation_persistent_desc, aiTranslationPersistent to onAiTranslationPersistentChange),
            Triple(R.drawable.language, R.string.keep_ai_transcription_persistent to R.string.keep_ai_transcription_persistent_desc, aiTranscriptionPersistent to onAiTranscriptionPersistentChange),
        )
        ExpressiveSettingGroup(
            title = stringResource(R.string.ai_persistence),
            items = persistenceOptions.map { (iconRes, textPair, statePair) ->
                val (titleRes, descRes) = textPair
                val (checked, onCheckedChange) = statePair
                Material3SettingsItem(
                    icon = painterResource(iconRes),
                    title = { Text(stringResource(titleRes)) },
                    description = { Text(stringResource(descRes)) },
                    searchKey = titleRes,
                    enabled = translateLyricsEnabled,
                    onClick = { onCheckedChange(!checked) },
                    trailingContent = {
                        ModernSwitch(
                            checked = checked,
                            onCheckedChange = onCheckedChange,
                            enabled = translateLyricsEnabled
                        )
                    }
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.ai_integration_settings)) },
        navigationIcon = {
            IconButton(onClick = { navController.navigateUp() }) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )
}
