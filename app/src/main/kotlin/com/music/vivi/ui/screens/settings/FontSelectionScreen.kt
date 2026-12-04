/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.screens.settings

import android.content.Context
import android.graphics.Typeface as AndroidTypeface
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.music.vivi.LocalPlayerAwareWindowInsets
import com.music.vivi.R
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.CustomFontBoldPathKey
import com.music.vivi.constants.CustomFontExtraBoldPathKey
import com.music.vivi.constants.CustomFontLightPathKey
import com.music.vivi.constants.CustomFontMediumPathKey
import com.music.vivi.constants.CustomFontPathKey
import com.music.vivi.constants.CustomFontSemiBoldPathKey
import com.music.vivi.constants.SelectedFontKey
import com.music.vivi.ui.component.AnimatedRadioButton
import com.music.vivi.ui.component.ExpressiveSettingGroup
import com.music.vivi.ui.component.IconButton
import com.music.vivi.ui.component.Material3SettingsItem
import com.music.vivi.ui.theme.CustomFontWeightSlot
import com.music.vivi.ui.theme.OutfitFontFamily
import com.music.vivi.ui.theme.PlusJakartaSansFontFamily
import com.music.vivi.ui.theme.PoppinsFontFamily
import com.music.vivi.ui.theme.inspectFontFile
import com.music.vivi.ui.theme.loadCustomFontFamily
import com.music.vivi.ui.theme.rememberSelectedBrandFont
import com.music.vivi.ui.theme.resolveStaticFontWeight
import com.music.vivi.ui.utils.backToMain
import com.music.vivi.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontSelectionScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (selectedFont, onSelectedFontChange) = rememberPreference(
        SelectedFontKey,
        defaultValue = AppFont.POPPINS.value
    )
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val (customFontPath, onCustomFontPathChange) = rememberPreference(CustomFontPathKey, "")
    val (customLightPath, onCustomLightPathChange) = rememberPreference(CustomFontLightPathKey, "")
    val (customMediumPath, onCustomMediumPathChange) = rememberPreference(CustomFontMediumPathKey, "")
    val (customSemiBoldPath, onCustomSemiBoldPathChange) = rememberPreference(CustomFontSemiBoldPathKey, "")
    val (customBoldPath, onCustomBoldPathChange) = rememberPreference(CustomFontBoldPathKey, "")
    val (customExtraBoldPath, onCustomExtraBoldPathChange) = rememberPreference(CustomFontExtraBoldPathKey, "")

    val extraWeightPaths = remember(
        customLightPath,
        customMediumPath,
        customSemiBoldPath,
        customBoldPath,
        customExtraBoldPath,
    ) {
        mapOf(
            CustomFontWeightSlot.LIGHT.weight to customLightPath,
            CustomFontWeightSlot.MEDIUM.weight to customMediumPath,
            CustomFontWeightSlot.SEMIBOLD.weight to customSemiBoldPath,
            CustomFontWeightSlot.BOLD.weight to customBoldPath,
            CustomFontWeightSlot.EXTRABOLD.weight to customExtraBoldPath,
        )
    }

    val setPathForSlot: (CustomFontWeightSlot, String) -> Unit = { slot, value ->
        when (slot) {
            CustomFontWeightSlot.LIGHT -> onCustomLightPathChange(value)
            CustomFontWeightSlot.REGULAR -> onCustomFontPathChange(value)
            CustomFontWeightSlot.MEDIUM -> onCustomMediumPathChange(value)
            CustomFontWeightSlot.SEMIBOLD -> onCustomSemiBoldPathChange(value)
            CustomFontWeightSlot.BOLD -> onCustomBoldPathChange(value)
            CustomFontWeightSlot.EXTRABOLD -> onCustomExtraBoldPathChange(value)
        }
    }

    val pathForSlot: (CustomFontWeightSlot) -> String = { slot ->
        when (slot) {
            CustomFontWeightSlot.LIGHT -> customLightPath
            CustomFontWeightSlot.REGULAR -> customFontPath
            CustomFontWeightSlot.MEDIUM -> customMediumPath
            CustomFontWeightSlot.SEMIBOLD -> customSemiBoldPath
            CustomFontWeightSlot.BOLD -> customBoldPath
            CustomFontWeightSlot.EXTRABOLD -> customExtraBoldPath
        }
    }

    val clearExtraStaticSlots: () -> Unit = {
        val stalePaths = listOf(
            CustomFontWeightSlot.LIGHT,
            CustomFontWeightSlot.MEDIUM,
            CustomFontWeightSlot.SEMIBOLD,
            CustomFontWeightSlot.BOLD,
            CustomFontWeightSlot.EXTRABOLD,
        ).mapNotNull { slot ->
            val p = pathForSlot(slot)
            setPathForSlot(slot, "")
            p.takeIf { it.isNotBlank() }
        }
        if (stalePaths.isNotEmpty()) {
            coroutineScope.launch(Dispatchers.IO) {
                stalePaths.forEach(::deleteFontFileIfExists)
            }
        }
    }

    var pendingSlot by remember { mutableStateOf(CustomFontWeightSlot.REGULAR) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val previousPrimary = customFontPath
            val previousExtras = extraWeightPaths
            val outcome = withContext(Dispatchers.IO) {
                val imported = uris.mapNotNull { uri -> copyAndValidateFont(context, uri) }
                if (imported.isEmpty()) return@withContext null

                // Variable fonts handle all weights from a single file cleanly
                val variableCandidate = imported.firstOrNull { it.metadata.isVariableWeight && !it.metadata.isItalic }
                    ?: imported.firstOrNull { it.metadata.isVariableWeight }
                if (variableCandidate != null) {
                    imported.filter { it !== variableCandidate }.forEach { it.tempFile.delete() }
                    val finalFile = promoteTempFontFile(
                        context = context,
                        tempFile = variableCandidate.tempFile,
                        slot = CustomFontWeightSlot.REGULAR,
                        displayName = variableCandidate.displayName,
                    )
                    deleteFontFileIfExists(previousPrimary)
                    previousExtras.values.forEach(::deleteFontFileIfExists)
                    return@withContext mapOf(CustomFontWeightSlot.REGULAR to finalFile.absolutePath)
                }

                if (imported.size == 1) {
                    val single = imported.first()
                    val finalFile = promoteTempFontFile(
                        context = context,
                        tempFile = single.tempFile,
                        slot = CustomFontWeightSlot.REGULAR,
                        displayName = single.displayName,
                    )
                    deleteFontFileIfExists(previousPrimary)
                    val preserved = previousExtras.entries
                        .filter { (_, p) -> p.isNotBlank() }
                        .associate { (w, p) -> CustomFontWeightSlot.nearestFor(w) to p }
                    return@withContext preserved + (CustomFontWeightSlot.REGULAR to finalFile.absolutePath)
                }

                val assigned = LinkedHashMap<CustomFontWeightSlot, ImportedFontCandidate>()
                for (candidate in imported) {
                    val weight = resolveStaticFontWeight(File(candidate.displayName), candidate.metadata)
                    val slot = CustomFontWeightSlot.nearestFor(weight)
                    val existing = assigned[slot]
                    if (existing == null || (existing.metadata.isItalic && !candidate.metadata.isItalic)) {
                        existing?.tempFile?.delete()
                        assigned[slot] = candidate
                    } else {
                        candidate.tempFile.delete()
                    }
                }
                val primaryCandidate = assigned[CustomFontWeightSlot.REGULAR]
                    ?: assigned.entries.minByOrNull { abs(it.key.weight - 400) }?.value

                val result = LinkedHashMap<CustomFontWeightSlot, String>()
                if (primaryCandidate != null) {
                    val promotedPrimary = promoteTempFontFile(
                        context = context,
                        tempFile = primaryCandidate.tempFile,
                        slot = CustomFontWeightSlot.REGULAR,
                        displayName = primaryCandidate.displayName,
                    )
                    deleteFontFileIfExists(previousPrimary)
                    result[CustomFontWeightSlot.REGULAR] = promotedPrimary.absolutePath
                }

                listOf(
                    CustomFontWeightSlot.LIGHT,
                    CustomFontWeightSlot.MEDIUM,
                    CustomFontWeightSlot.SEMIBOLD,
                    CustomFontWeightSlot.BOLD,
                    CustomFontWeightSlot.EXTRABOLD,
                ).forEach { slot ->
                    val candidate = assigned[slot]
                    deleteFontFileIfExists(previousExtras[slot.weight].orEmpty())
                    if (candidate != null && candidate !== primaryCandidate) {
                        val promoted = promoteTempFontFile(
                            context = context,
                            tempFile = candidate.tempFile,
                            slot = slot,
                            displayName = candidate.displayName,
                        )
                        result[slot] = promoted.absolutePath
                    }
                }
                result
            }

            if (outcome == null) {
                Toast.makeText(context, context.getString(R.string.error_invalid_font), Toast.LENGTH_SHORT).show()
                return@launch
            }
            CustomFontWeightSlot.entries.forEach { slot ->
                setPathForSlot(slot, outcome[slot].orEmpty())
            }
            onSelectedFontChange(AppFont.CUSTOM.value)
        }
    }

    val singleWeightPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val targetSlot = pendingSlot
        val previousSlotPath = pathForSlot(targetSlot)
        coroutineScope.launch {
            val promoted = withContext(Dispatchers.IO) {
                val candidate = copyAndValidateFont(context, uri) ?: return@withContext null
                val dest = promoteTempFontFile(
                    context = context,
                    tempFile = candidate.tempFile,
                    slot = targetSlot,
                    displayName = candidate.displayName,
                )
                deleteFontFileIfExists(previousSlotPath)
                dest.absolutePath
            }
            if (promoted == null) {
                Toast.makeText(context, context.getString(R.string.error_invalid_font), Toast.LENGTH_SHORT).show()
                return@launch
            }
            setPathForSlot(targetSlot, promoted)
            onSelectedFontChange(AppFont.CUSTOM.value)
        }
    }

    val activeFontFamily = rememberSelectedBrandFont(selectedFont)
    val customFontPreviewFamily = remember(customFontPath, extraWeightPaths) {
        loadCustomFontFamily(customFontPath, extraWeightPaths)
    }
    val primaryFontMeta = remember(customFontPath) {
        customFontPath.takeIf { it.isNotEmpty() }?.let { inspectFontFile(File(it)) }
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {

        // Typography Preview Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = stringResource(R.string.typography_preview).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = stringResource(R.string.preview_text_quote),
                    fontFamily = activeFontFamily,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Text(
                    text = "Expressive typeface is applied to display, headlines, and titles. Body copy and labels adapt cleanly with the active font.",
                    fontFamily = activeFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Regular",
                        fontFamily = activeFontFamily,
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = "Medium",
                        fontFamily = activeFontFamily,
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = "SemiBold",
                        fontFamily = activeFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = "Bold",
                        fontFamily = activeFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Options settings group
        ExpressiveSettingGroup(
            title = stringResource(R.string.font_selection),
            items = buildList {
                add(
                    Material3SettingsItem(
                        leadingContent = {
                            AnimatedRadioButton(
                                selected = selectedFont == AppFont.POPPINS.value,
                                onClick = null
                            )
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.font_poppins),
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(R.string.font_poppins_desc),
                                fontFamily = PoppinsFontFamily
                            )
                        },
                        onClick = { onSelectedFontChange(AppFont.POPPINS.value) }
                    )
                )

                add(
                    Material3SettingsItem(
                        leadingContent = {
                            AnimatedRadioButton(
                                selected = selectedFont == AppFont.SYSTEM.value,
                                onClick = null
                            )
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.font_system),
                                fontFamily = FontFamily.Default
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(R.string.font_system_desc),
                                fontFamily = FontFamily.Default
                            )
                        },
                        onClick = { onSelectedFontChange(AppFont.SYSTEM.value) }
                    )
                )

                add(
                    Material3SettingsItem(
                        leadingContent = {
                            AnimatedRadioButton(
                                selected = selectedFont == AppFont.OUTFIT.value,
                                onClick = null
                            )
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.font_outfit),
                                fontFamily = OutfitFontFamily
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(R.string.font_outfit_desc),
                                fontFamily = OutfitFontFamily
                            )
                        },
                        onClick = { onSelectedFontChange(AppFont.OUTFIT.value) }
                    )
                )
                
                add(
                    Material3SettingsItem(
                        leadingContent = {
                            AnimatedRadioButton(
                                selected = selectedFont == AppFont.PLUS_JAKARTA_SANS.value,
                                onClick = null
                            )
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.font_plus_jakarta_sans),
                                fontFamily = PlusJakartaSansFontFamily
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(R.string.font_plus_jakarta_sans_desc),
                                fontFamily = PlusJakartaSansFontFamily
                            )
                        },
                        onClick = { onSelectedFontChange(AppFont.PLUS_JAKARTA_SANS.value) }
                    )
                )

                val customFontLoaded = customFontPath.isNotEmpty() && File(customFontPath).exists()
                val loadedStaticCount = remember(customFontPath, extraWeightPaths) {
                    (listOf(customFontPath) + extraWeightPaths.values)
                        .filter { it.isNotEmpty() && File(it).exists() }
                        .distinct()
                        .size
                }
                if (customFontLoaded) {
                    val customSummary = primaryFontMeta?.wghtAxis?.takeIf { it.max > it.min }?.let { wght ->
                        stringResource(
                            R.string.custom_font_variable_summary,
                            wght.min.roundToInt(),
                            wght.max.roundToInt(),
                        )
                    } ?: stringResource(R.string.custom_font_static_summary, loadedStaticCount)
                    add(
                        Material3SettingsItem(
                            leadingContent = {
                                AnimatedRadioButton(
                                    selected = selectedFont == AppFont.CUSTOM.value,
                                    onClick = null
                                )
                            },
                            title = {
                                Text(
                                    text = stringResource(R.string.font_custom),
                                    fontFamily = customFontPreviewFamily,
                                    fontWeight = FontWeight.Medium,
                                )
                            },
                            description = {
                                Text(
                                    text = "${displayFontFileName(customFontPath)} • $customSummary",
                                    fontFamily = FontFamily.Default
                                )
                            },
                            trailingContent = {
                                IconButton(
                                    onClick = {
                                        val primaryToDelete = customFontPath
                                        onCustomFontPathChange("")
                                        clearExtraStaticSlots()
                                        if (selectedFont == AppFont.CUSTOM.value) {
                                            onSelectedFontChange(AppFont.POPPINS.value)
                                        }
                                        coroutineScope.launch(Dispatchers.IO) {
                                            deleteFontFileIfExists(primaryToDelete)
                                        }
                                    },
                                    onLongClick = {}
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = "Delete Custom Font"
                                    )
                                }
                            },
                            onClick = { onSelectedFontChange(AppFont.CUSTOM.value) }
                        )
                    )
                }
                
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.add),
                        title = {
                            Text(
                                text = stringResource(R.string.import_custom_font),
                                fontFamily = FontFamily.Default
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(R.string.font_custom_desc),
                                fontFamily = FontFamily.Default
                            )
                        },
                        onClick = { fontPickerLauncher.launch(arrayOf("*/*")) }
                    )
                )
            }
        )

        if (customFontLoaded && primaryFontMeta?.isVariableWeight != true) {
            Spacer(modifier = Modifier.height(16.dp))
            val weightSlotLabels = mapOf(
                CustomFontWeightSlot.LIGHT to R.string.font_weight_light,
                CustomFontWeightSlot.REGULAR to R.string.font_weight_regular,
                CustomFontWeightSlot.MEDIUM to R.string.font_weight_medium,
                CustomFontWeightSlot.SEMIBOLD to R.string.font_weight_semibold,
                CustomFontWeightSlot.BOLD to R.string.font_weight_bold,
                CustomFontWeightSlot.EXTRABOLD to R.string.font_weight_extrabold,
            )
            ExpressiveSettingGroup(
                title = stringResource(R.string.custom_font_weights_title),
                items = CustomFontWeightSlot.entries.map { slot ->
                    val slotPath = pathForSlot(slot)
                    val isSet = slotPath.isNotEmpty() && File(slotPath).exists()
                    Material3SettingsItem(
                        title = {
                            Text(
                                text = stringResource(weightSlotLabels.getValue(slot)),
                                fontFamily = customFontPreviewFamily,
                                fontWeight = FontWeight(slot.weight),
                            )
                        },
                        description = {
                            Text(
                                text = if (isSet) {
                                    displayFontFileName(slotPath)
                                } else {
                                    stringResource(R.string.custom_font_weight_tap_to_set)
                                }
                            )
                        },
                        trailingContent = if (isSet && slot != CustomFontWeightSlot.REGULAR) {
                            {
                                IconButton(
                                    onClick = {
                                        setPathForSlot(slot, "")
                                        coroutineScope.launch(Dispatchers.IO) {
                                            deleteFontFileIfExists(slotPath)
                                        }
                                    },
                                    onLongClick = {}
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.delete),
                                        contentDescription = null
                                    )
                                }
                            }
                        } else null,
                        onClick = {
                            pendingSlot = slot
                            singleWeightPickerLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            )
        }
        Spacer(modifier = Modifier.height(36.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.app_font)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        }
    )
}

private data class ImportedFontCandidate(
    val tempFile: File,
    val displayName: String,
    val metadata: com.music.vivi.ui.theme.CustomFontMetadata,
)

private fun customFontsDir(context: Context): File =
    File(context.filesDir, "custom_fonts").apply { mkdirs() }

private fun queryDisplayName(context: Context, uri: Uri): String {
    var name = "custom_font.ttf"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1) {
                name = cursor.getString(idx) ?: name
            }
        }
    }
    return name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "custom_font.ttf" }
}

private fun copyAndValidateFont(context: Context, uri: Uri): ImportedFontCandidate? {
    val displayName = queryDisplayName(context, uri)
    val tempFile = File(customFontsDir(context), "tmp_${System.nanoTime()}_$displayName")
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        input.use { src ->
            FileOutputStream(tempFile).use { dst ->
                src.copyTo(dst)
            }
        }
        val metadata = inspectFontFile(tempFile)
        val nativeBuilt = metadata != null && AndroidTypeface.Builder(tempFile).build() != null
        if (!nativeBuilt || metadata == null) {
            tempFile.delete()
            null
        } else {
            ImportedFontCandidate(tempFile = tempFile, displayName = displayName, metadata = metadata)
        }
    } catch (_: Exception) {
        tempFile.delete()
        null
    }
}

private fun promoteTempFontFile(
    context: Context,
    tempFile: File,
    slot: CustomFontWeightSlot,
    displayName: String,
): File {
    val dest = File(customFontsDir(context), "${slot.storageKey}_${System.currentTimeMillis()}_$displayName")
    if (!tempFile.renameTo(dest)) {
        tempFile.copyTo(dest, overwrite = true)
        tempFile.delete()
    }
    return dest
}

private fun deleteFontFileIfExists(path: String) {
    if (path.isNotBlank()) {
        runCatching { File(path).delete() }
    }
}

private fun displayFontFileName(path: String): String {
    val name = File(path).name
    val prefixRegex = Regex("^(?:light|regular|medium|semibold|bold|extrabold)_\\d+_")
    return name.replaceFirst(prefixRegex, "")
}
