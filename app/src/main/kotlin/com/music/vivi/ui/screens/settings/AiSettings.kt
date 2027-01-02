/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.api.AiModelCatalog
import com.music.vivi.constants.AiProviderKey
import com.music.vivi.constants.AimlApiPreset
import com.music.vivi.constants.WorldRouterPreset
import com.music.vivi.constants.MartLlmPreset
import com.music.vivi.constants.AutoTranslateLyricsKey
import com.music.vivi.constants.DeeplApiKey
import com.music.vivi.constants.DeeplFormalityKey
import com.music.vivi.constants.LanguageCodeToName
import com.music.vivi.constants.OpenRouterApiKey
import com.music.vivi.constants.LlmHubApiKey
import com.music.vivi.constants.LlmHubPreset
import com.music.vivi.constants.OpenRouterBaseUrlKey
import com.music.vivi.constants.OpenRouterModelKey
import com.music.vivi.constants.TranslateLanguageKey
import com.music.vivi.constants.TranslateLyricsKey
import com.music.vivi.constants.TranslateModeKey
import com.music.vivi.ui.component.EnumDialog
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.component.ModernSwitch
import com.music.vivi.ui.component.TextFieldDialog
import com.music.vivi.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    var aiProvider by rememberPreference(AiProviderKey, "OpenRouter")
    val sharedKey = rememberPreference(OpenRouterApiKey, "")
    val llmHubKey = rememberPreference(LlmHubApiKey, "")
    var translationApiKey by (if (aiProvider == LlmHubPreset.NAME) llmHubKey else sharedKey)
    var openRouterBaseUrl by rememberPreference(OpenRouterBaseUrlKey, "https://openrouter.ai/api/v1/chat/completions")
    var openRouterModel by rememberPreference(OpenRouterModelKey, "qwen/qwen3.7-flash")
    var translateLanguage by rememberPreference(TranslateLanguageKey, "en")
    var translateMode by rememberPreference(TranslateModeKey, "Literal")
    var deeplApiKey by rememberPreference(DeeplApiKey, "")
    var deeplFormality by rememberPreference(DeeplFormalityKey, "default")
    val (translateLyricsEnabled, onTranslateLyricsEnabledChange) = rememberPreference(
        TranslateLyricsKey,
        defaultValue = false
    )
    val (autoTranslateLyrics, onAutoTranslateLyricsChange) = rememberPreference(
        AutoTranslateLyricsKey,
        defaultValue = false
    )

    val aiProviders = mapOf(
        "OpenRouter" to "https://openrouter.ai/api/v1/chat/completions",
        AimlApiPreset.NAME to AimlApiPreset.BASE_URL,
        WorldRouterPreset.NAME to WorldRouterPreset.BASE_URL,
        MartLlmPreset.NAME to MartLlmPreset.BASE_URL,
        LlmHubPreset.NAME to LlmHubPreset.BASE_URL,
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
        WorldRouterPreset.NAME to stringResource(R.string.ai_provider_worldrouter_help),
        MartLlmPreset.NAME to stringResource(R.string.ai_provider_martllm_help),
        LlmHubPreset.NAME to stringResource(R.string.ai_provider_llmhub_help),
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
            "qwen/qwen3.7-flash",
            "google/gemma-4-26b-a4b-it:free",
            "google/gemma-4-31b-it:free",
            "google/gemini-2.5-flash-lite",
            "google/gemini-2.5-flash",
            "x-ai/grok-4.1-fast",
            "deepseek/deepseek-v3.1-terminus:exacto",
        ),
        AimlApiPreset.NAME to AimlApiPreset.MODELS,
        WorldRouterPreset.NAME to WorldRouterPreset.MODELS,
        MartLlmPreset.NAME to MartLlmPreset.MODELS,
        LlmHubPreset.NAME to LlmHubPreset.MODELS,
        "OpenAI" to listOf(
            "gpt-6-luna",
        ),
        "Claude" to listOf(
            "claude-haiku-5-5",
            "claude-sonnet-5-5",
            "claude-opus-5-5",
        ),
        //fixed issue with gemni
        "Gemini" to listOf(
            "gemini-flash-lite-latest",
            "gemini-3.5-flash",
            "gemini-3-flash",
            "gemini-3.1-flash-lite",
            "gemini-3.1-pro",
            "gemini-2.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.5-pro",
        ),
        "Perplexity" to listOf(
            "sonar",
            "sonar-pro",
            "sonar-reasoning"
        ),
        "XAi" to listOf(
            "grok-build-0.1",
            "grok-4-1-fast",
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
    var showTranslateModeDialog by rememberSaveable { mutableStateOf(false) }
    var showTranslateModeHelpDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showDeeplApiKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showDeeplFormalityDialog by rememberSaveable { mutableStateOf(false) }
    var showBaseUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    var showCustomModelInput by rememberSaveable { mutableStateOf(false) }
    var dynamicModels by remember(aiProvider, translationApiKey, openRouterBaseUrl) {
        mutableStateOf<List<String>?>(null)
    }

    LaunchedEffect(showModelDialog, aiProvider, translationApiKey, openRouterBaseUrl) {
        if (showModelDialog && aiProvider != "Custom" && aiProvider != "DeepL") {
            AiModelCatalog.fetchModels(
                provider = aiProvider,
                apiKey = translationApiKey,
                baseUrl = openRouterBaseUrl,
            ).onSuccess { fetched ->
                dynamicModels = fetched
            }
        }
    }

    val availableModels = remember(commonModels, dynamicModels) {
        val fetched = dynamicModels
        if (fetched.isNullOrEmpty()) commonModels else (commonModels + fetched).distinct()
    }

    if (showProviderHelpDialog) {
        ModalBottomSheet(
            onDismissRequest = { showProviderHelpDialog = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(painterResource(R.drawable.info), contentDescription = null)
                    Text(
                        text = stringResource(R.string.ai_provider_help),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                ExpressiveSettingGroup(
                    items = providerHelpText.entries
                        .filter { it.value.isNotEmpty() }
                        .map { (provider, help) ->
                            Material3SettingsItem(
                                title = { Text(provider) },
                                description = { Text(help) }
                            )
                        }
                )

            }
        }
    }

    if (showTranslateModeHelpDialog) {
        ModalBottomSheet(
            onDismissRequest = { showTranslateModeHelpDialog = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Icon(painterResource(R.drawable.info), contentDescription = null)
                    Text(
                        text = stringResource(R.string.ai_translation_mode),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                ExpressiveSettingGroup(
                    items = listOf(
                        Material3SettingsItem(
                            title = { Text(stringResource(R.string.ai_translation_literal)) },
                            description = { Text(stringResource(R.string.ai_translation_literal_desc)) }
                        ),
                        Material3SettingsItem(
                            title = { Text(stringResource(R.string.ai_translation_transcribed)) },
                            description = { Text(stringResource(R.string.ai_translation_transcribed_desc)) }
                        )
                    )
                )

            }
        }
    }

    if (showProviderDialog) {
        EnumDialog(
            onDismiss = { showProviderDialog = false },
            onSelect = {
                aiProvider = it
                openRouterBaseUrl = if (it == "Custom" || it == "DeepL") "" else aiProviders[it].orEmpty()
                // Set model to first available model for the selected provider
                val modelsForProvider = modelsByProvider[it] ?: listOf()
                openRouterModel = if (modelsForProvider.isNotEmpty()) {
                    modelsForProvider[0]
                } else {
                    ""
                }
                showProviderDialog = false
            },
            title = stringResource(R.string.ai_provider),
            current = aiProvider,
            values = aiProviders.keys.toList(),
            valueText = { it }
        )
    }

    if (showTranslateModeDialog) {
        EnumDialog(
            onDismiss = { showTranslateModeDialog = false },
            onSelect = {
                translateMode = it
                showTranslateModeDialog = false
            },
            title = stringResource(R.string.ai_translation_mode),
            current = translateMode,
            values = listOf("Literal", "Transcribed"),
            valueText = {
                when (it) {
                    "Literal" -> stringResource(R.string.ai_translation_literal)
                    "Transcribed" -> stringResource(R.string.ai_translation_transcribed)
                    else -> it
                }
            }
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
            initialTextFieldValue = TextFieldValue(text = translationApiKey),
            onDone = {
                translationApiKey = it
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
            current = if (openRouterModel in availableModels) openRouterModel else "custom_input",
            values = availableModels + "custom_input",
            valueText = { 
                if (it == "custom_input") "Custom" else it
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
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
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
                                    if (translationApiKey.isNotEmpty())
                                        "•".repeat(minOf(translationApiKey.length, 8))
                                    else 
                                        stringResource(R.string.not_set)
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = { showApiKeyDialog = true }
                        )
                    )
                    if (aiProvider != "Custom") {
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.discover_tune),
                                title = { Text(stringResource(R.string.ai_model)) },
                                searchKey = R.string.ai_model,
                                trailingContent = { Text(openRouterModel.ifBlank { stringResource(R.string.not_set) }) },
                                enabled = translateLyricsEnabled,
                                onClick = { showModelDialog = true }
                            )
                        )
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(27.dp))

        ExpressiveSettingGroup(
            title = stringResource(R.string.ai_translation_mode),
            items = buildList {
                if (aiProvider != "DeepL") {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.translate),
                            title = { Text(stringResource(R.string.ai_translation_mode)) },
                            searchKey = R.string.ai_translation_mode,
                            description = {
                                Text(
                                    when (translateMode) {
                                        "Literal" -> stringResource(R.string.ai_translation_literal)
                                        "Transcribed" -> stringResource(R.string.ai_translation_transcribed)
                                        else -> translateMode
                                    }
                                )
                            },
                            enabled = translateLyricsEnabled,
                            onClick = { showTranslateModeDialog = true },
                            trailingContent = {
                                IconButton(
                                    onClick = { showTranslateModeHelpDialog = true },
                                    enabled = translateLyricsEnabled
                                ) {
                                    Icon(
                                        painterResource(R.drawable.info),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    )
                }
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.language),
                        title = { Text(stringResource(R.string.ai_target_language)) },
                        searchKey = R.string.ai_target_language,
                        trailingContent = { Text(LanguageCodeToName[translateLanguage] ?: translateLanguage) },
                        enabled = translateLyricsEnabled,
                        onClick = { showLanguageDialog = true }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.translate),
                        title = { Text(stringResource(R.string.ai_auto_translate_lyrics)) },
                        searchKey = R.string.ai_auto_translate_lyrics,
                        description = { Text(stringResource(R.string.ai_auto_translate_lyrics_desc)) },
                        enabled = translateLyricsEnabled,
                        onClick = { onAutoTranslateLyricsChange(!autoTranslateLyrics) },
                        trailingContent = {
                            ModernSwitch(
                                checked = autoTranslateLyrics,
                                onCheckedChange = onAutoTranslateLyricsChange,
                                enabled = translateLyricsEnabled
                            )
                        }
                    )
                )
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.ai_lyrics_translation)) },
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
