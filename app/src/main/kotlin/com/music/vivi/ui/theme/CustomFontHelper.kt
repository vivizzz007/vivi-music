/**
 * vivimusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.music.vivi.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.music.vivi.constants.AppFont
import com.music.vivi.constants.CustomFontBoldPathKey
import com.music.vivi.constants.CustomFontExtraBoldPathKey
import com.music.vivi.constants.CustomFontLightPathKey
import com.music.vivi.constants.CustomFontMediumPathKey
import com.music.vivi.constants.CustomFontPathKey
import com.music.vivi.constants.CustomFontSemiBoldPathKey
import com.music.vivi.utils.rememberPreference
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.math.roundToInt

enum class CustomFontWeightSlot(
    val weight: Int,
    val storageKey: String,
) {
    LIGHT(300, "light"),
    REGULAR(400, "regular"),
    MEDIUM(500, "medium"),
    SEMIBOLD(600, "semibold"),
    BOLD(700, "bold"),
    EXTRABOLD(800, "extrabold"),
    ;

    companion object {
        fun nearestFor(weight: Int): CustomFontWeightSlot = when {
            weight <= 349 -> LIGHT
            weight <= 449 -> REGULAR
            weight <= 549 -> MEDIUM
            weight <= 649 -> SEMIBOLD
            weight <= 749 -> BOLD
            else -> EXTRABOLD
        }
    }
}

internal data class AxisRange(
    val min: Float,
    val default: Float,
    val max: Float,
)

internal data class CustomFontMetadata(
    val weightClass: Int,
    val isItalic: Boolean,
    val wghtAxis: AxisRange?,
    val italAxis: AxisRange?,
    val slntAxis: AxisRange?,
) {
    val isVariableWeight: Boolean
        get() = wghtAxis != null && wghtAxis.max > wghtAxis.min
}

private const val SFNT_TRUETYPE_1 = 0x00010000
private const val SFNT_TRUETYPE_APPLE = 0x74727565 // "true"
private const val SFNT_OTTO = 0x4F54544F           // "OTTO"
private const val SFNT_TYP1 = 0x74797031           // "typ1"
private const val TAG_TTCF = 0x74746366            // "ttcf"
private const val TAG_OS2 = 0x4F532F32             // "OS/2"
private const val TAG_HEAD = 0x68656164            // "head"
private const val TAG_FVAR = 0x66766172            // "fvar"
private const val TAG_WGHT = 0x77676874            // "wght"
private const val TAG_ITAL = 0x6974616C            // "ital"
private const val TAG_SLNT = 0x736C6E74            // "slnt"

private val STANDARD_WEIGHTS = listOf(100, 200, 300, 400, 500, 600, 700, 800, 900)

private fun isValidSfntTag(tag: Int): Boolean =
    tag == SFNT_TRUETYPE_1 ||
        tag == SFNT_OTTO ||
        tag == SFNT_TRUETYPE_APPLE ||
        tag == SFNT_TYP1

/**
 * Inspects OpenType / TrueType metadata (`OS/2`, `head`, and `fvar`) from [file] without reading
 * glyph tables into memory. Returns null if the file is unreadable or not a valid SFNT font.
 */
internal fun inspectFontFile(file: File): CustomFontMetadata? {
    if (!file.exists() || !file.isFile) return null
    val fileLength = file.length()
    if (fileLength < 12L) return null

    return try {
        RandomAccessFile(file, "r").use { raf ->
            val firstTag = raf.readInt()
            val fontStartOffset = if (firstTag == TAG_TTCF) {
                if (fileLength < 16L) return null
                raf.skipBytes(4) // ttc major/minor version
                val numFonts = raf.readInt()
                if (numFonts <= 0 || fileLength < 20L) return null
                raf.readInt().toLong() and 0xFFFFFFFFL
            } else {
                0L
            }

            if (fontStartOffset + 12L > fileLength) return null
            raf.seek(fontStartOffset)
            val sfntVersion = raf.readInt()
            if (!isValidSfntTag(sfntVersion)) return null

            val numTables = raf.readUnsignedShort()
            if (numTables !in 1..128) return null
            val tableDirectoryEnd = fontStartOffset + 12L + numTables.toLong() * 16L
            if (tableDirectoryEnd > fileLength) return null

            // Skip searchRange, entrySelector, rangeShift
            raf.skipBytes(6)

            var os2Offset = -1L
            var os2Length = 0L
            var headOffset = -1L
            var headLength = 0L
            var fvarOffset = -1L
            var fvarLength = 0L

            for (i in 0 until numTables) {
                val tag = raf.readInt()
                raf.skipBytes(4) // checksum
                val offset = raf.readInt().toLong() and 0xFFFFFFFFL
                val length = raf.readInt().toLong() and 0xFFFFFFFFL
                if (offset + length > fileLength) continue
                when (tag) {
                    TAG_OS2 -> {
                        os2Offset = offset
                        os2Length = length
                    }
                    TAG_HEAD -> {
                        headOffset = offset
                        headLength = length
                    }
                    TAG_FVAR -> {
                        fvarOffset = offset
                        fvarLength = length
                    }
                }
            }

            var weightClass = 400
            var isItalic = false
            var hasOs2Weight = false

            if (os2Offset >= 0L && os2Length >= 6L) {
                raf.seek(os2Offset + 4L)
                val rawWeight = raf.readUnsignedShort()
                weightClass = when {
                    rawWeight in 100..1000 -> {
                        hasOs2Weight = true
                        rawWeight
                    }
                    rawWeight in 1..9 -> {
                        hasOs2Weight = true
                        rawWeight * 100
                    }
                    else -> 400
                }
                if (os2Length >= 64L) {
                    raf.seek(os2Offset + 62L)
                    val fsSelection = raf.readUnsignedShort()
                    if ((fsSelection and 0x0001) != 0) {
                        isItalic = true
                    }
                }
            }

            if (headOffset >= 0L && headLength >= 46L) {
                raf.seek(headOffset + 44L)
                val macStyle = raf.readUnsignedShort()
                if (!hasOs2Weight && (macStyle and 0x0001) != 0) {
                    weightClass = 700
                }
                if ((macStyle and 0x0002) != 0) {
                    isItalic = true
                }
            }

            var wghtAxis: AxisRange? = null
            var italAxis: AxisRange? = null
            var slntAxis: AxisRange? = null

            if (fvarOffset >= 0L && fvarLength >= 16L) {
                raf.seek(fvarOffset)
                val version = raf.readInt()
                if (version == 0x00010000) {
                    val axesArrayOffset = raf.readUnsignedShort()
                    raf.skipBytes(2) // reserved
                    val axisCount = raf.readUnsignedShort()
                    val axisSize = raf.readUnsignedShort()
                    if (axisCount in 1..64 && axisSize >= 20) {
                        for (a in 0 until axisCount) {
                            val recordStart = fvarOffset + axesArrayOffset.toLong() + a.toLong() * axisSize.toLong()
                            if (recordStart + 16L > fvarOffset + fvarLength) break
                            raf.seek(recordStart)
                            val axisTag = raf.readInt()
                            val minVal = raf.readInt() / 65536f
                            val defVal = raf.readInt() / 65536f
                            val maxVal = raf.readInt() / 65536f
                            if (minVal.isNaN() || maxVal.isNaN() || maxVal < minVal) continue
                            val range = AxisRange(min = minVal, default = defVal, max = maxVal)
                            when (axisTag) {
                                TAG_WGHT -> wghtAxis = range
                                TAG_ITAL -> italAxis = range
                                TAG_SLNT -> slntAxis = range
                            }
                        }
                    }
                }
            }

            CustomFontMetadata(
                weightClass = weightClass,
                isItalic = isItalic,
                wghtAxis = wghtAxis,
                italAxis = italAxis,
                slntAxis = slntAxis,
            )
        }
    } catch (_: Exception) {
        null
    }
}

/**
 * Infers an OpenType weight (`100..900`) from common font filename suffixes when static font
 * metadata omits `OS/2.usWeightClass`.
 */
internal fun inferWeightFromFileName(fileName: String): Int? {
    val base = fileName.substringBeforeLast('.').lowercase(Locale.ROOT)
    val tokens = base.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    val joined = tokens.joinToString("")

    return when {
        "extrabold" in joined || "ultrabold" in joined || "w800" in joined || "800" in tokens -> 800
        "semibold" in joined || "demibold" in joined || "w600" in joined || "600" in tokens -> 600
        "extralight" in joined || "ultralight" in joined || "w200" in joined || "200" in tokens -> 200
        "medium" in joined || "w500" in joined || "500" in tokens -> 500
        "light" in joined || "w300" in joined || "300" in tokens -> 300
        "thin" in joined || "hairline" in joined || "w100" in joined || "100" in tokens -> 100
        "black" in joined || "heavy" in joined || "w900" in joined || "900" in tokens -> 900
        "bold" in joined || "w700" in joined || "700" in tokens -> 700
        "regular" in joined || "normal" in joined || "book" in joined || "roman" in joined || "w400" in joined || "400" in tokens -> 400
        else -> null
    }
}

/**
 * Resolves the effective intrinsic weight of a static font file using its `OS/2` weight class
 * and falling back to filename cues only when `OS/2` left the default `400` placeholder.
 */
internal fun resolveStaticFontWeight(file: File, meta: CustomFontMetadata?): Int {
    val os2Weight = meta?.weightClass?.takeIf { it in 100..1000 } ?: 400
    if (os2Weight != 400) return os2Weight
    return inferWeightFromFileName(file.name) ?: 400
}

/**
 * Produces the distinct weight stops inside [wghtAxis] so Compose's `FontMatcher` resolves
 * standard weights without triggering synthetic bolding when genuine strokes exist.
 */
internal fun resolveVariableWeights(wghtAxis: AxisRange): List<Int> {
    val minW = wghtAxis.min.coerceIn(1f, 1000f)
    val maxW = wghtAxis.max.coerceIn(minW, 1000f)
    val minInt = minW.roundToInt().coerceIn(1, 1000)
    val maxInt = maxW.roundToInt().coerceIn(minInt, 1000)

    val out = ArrayList<Int>(11)
    val firstStd = STANDARD_WEIGHTS.firstOrNull { it.toFloat() in minW..maxW }
    if (firstStd == null || minInt < firstStd) {
        out.add(minInt)
    }
    for (w in STANDARD_WEIGHTS) {
        if (w.toFloat() in minW..maxW && w !in out) {
            out.add(w)
        }
    }
    if (maxInt !in out) {
        out.add(maxInt)
    }
    return out
}

/**
 * Builds a weight-aware Compose [FontFamily] for `AppFont.CUSTOM`.
 *
 * Variable fonts (`fvar` with `'wght'`) expose real OpenType variation instances across all
 * supported weights instead of freezing at the single default axis instance via `ComposeTypeface`.
 * Static fonts load with their true `OS/2` / slot weights and optional per-weight file overrides.
 */
@OptIn(ExperimentalTextApi::class)
fun loadCustomFontFamily(
    primaryPath: String,
    extraWeightPaths: Map<Int, String> = emptyMap(),
): FontFamily {
    if (primaryPath.isBlank()) return FontFamily.Default
    val primaryFile = File(primaryPath)
    val primaryMeta = inspectFontFile(primaryFile) ?: return FontFamily.Default

    return try {
        if (primaryMeta.isVariableWeight) {
            val wghtAxis = primaryMeta.wghtAxis!!
            val weights = resolveVariableWeights(wghtAxis)
            val italAxis = primaryMeta.italAxis
            val slntAxis = primaryMeta.slntAxis

            val fonts = ArrayList<Font>(weights.size * 2)
            for (w in weights) {
                val normalSettings = buildList {
                    add(FontVariation.weight(w))
                    if (italAxis != null && 0f in italAxis.min..italAxis.max) {
                        add(FontVariation.italic(0f))
                    }
                    if (slntAxis != null && 0f in slntAxis.min..slntAxis.max) {
                        add(FontVariation.slant(0f))
                    }
                }.toTypedArray()

                fonts.add(
                    Font(
                        file = primaryFile,
                        weight = FontWeight(w),
                        style = FontStyle.Normal,
                        variationSettings = FontVariation.Settings(*normalSettings),
                    )
                )

                val supportsItalAxis = italAxis != null && italAxis.max >= 1f
                val supportsSlntAxis = !supportsItalAxis && slntAxis != null && slntAxis.min < -0.5f
                if (supportsItalAxis || supportsSlntAxis) {
                    val italicSettings = buildList {
                        add(FontVariation.weight(w))
                        if (supportsItalAxis && italAxis != null) {
                            add(FontVariation.italic(1f.coerceIn(italAxis.min, italAxis.max)))
                        } else if (supportsSlntAxis && slntAxis != null) {
                            add(FontVariation.slant((-10f).coerceIn(slntAxis.min, slntAxis.max)))
                        }
                    }.toTypedArray()

                    fonts.add(
                        Font(
                            file = primaryFile,
                            weight = FontWeight(w),
                            style = FontStyle.Italic,
                            variationSettings = FontVariation.Settings(*italicSettings),
                        )
                    )
                }
            }
            if (fonts.isEmpty()) FontFamily.Default else FontFamily(fonts)
        } else {
            val entries = LinkedHashMap<Pair<Int, FontStyle>, Font>()
            val hasExtraWeights = extraWeightPaths.values.any { path ->
                path.isNotBlank() && File(path).exists()
            }
            val primaryWeight = if (hasExtraWeights) {
                // Keep primary anchored at 400 unless user explicitly imported a single non-regular font
                val inferred = resolveStaticFontWeight(primaryFile, primaryMeta)
                if (inferred in 350..449 || extraWeightPaths.containsKey(inferred)) 400 else inferred
            } else {
                resolveStaticFontWeight(primaryFile, primaryMeta)
            }
            val primaryStyle = if (primaryMeta.isItalic) FontStyle.Italic else FontStyle.Normal
            entries[primaryWeight to primaryStyle] = Font(
                file = primaryFile,
                weight = FontWeight(primaryWeight),
                style = primaryStyle,
                variationSettings = FontVariation.Settings(),
            )

            for ((slotWeight, path) in extraWeightPaths) {
                if (path.isBlank()) continue
                val extraFile = File(path)
                val extraMeta = inspectFontFile(extraFile) ?: continue
                val style = if (extraMeta.isItalic) FontStyle.Italic else FontStyle.Normal
                val key = slotWeight.coerceIn(1, 1000) to style
                if (!entries.containsKey(key)) {
                    val varSettings = if (extraMeta.isVariableWeight) {
                        val range = extraMeta.wghtAxis!!
                        FontVariation.Settings(
                            FontVariation.weight(
                                slotWeight.toFloat().coerceIn(range.min, range.max).roundToInt().coerceIn(1, 1000)
                            )
                        )
                    } else {
                        FontVariation.Settings()
                    }
                    entries[key] = Font(
                        file = extraFile,
                        weight = FontWeight(key.first),
                        style = style,
                        variationSettings = varSettings,
                    )
                }
            }

            if (entries.isEmpty()) FontFamily.Default else FontFamily(entries.values.toList())
        }
    } catch (_: Exception) {
        FontFamily.Default
    }
}

@Composable
fun rememberCustomFontExtraWeightPaths(): Map<Int, String> {
    val lightPath by rememberPreference(CustomFontLightPathKey, "")
    val mediumPath by rememberPreference(CustomFontMediumPathKey, "")
    val semiBoldPath by rememberPreference(CustomFontSemiBoldPathKey, "")
    val boldPath by rememberPreference(CustomFontBoldPathKey, "")
    val extraBoldPath by rememberPreference(CustomFontExtraBoldPathKey, "")
    return remember(lightPath, mediumPath, semiBoldPath, boldPath, extraBoldPath) {
        mapOf(
            CustomFontWeightSlot.LIGHT.weight to lightPath,
            CustomFontWeightSlot.MEDIUM.weight to mediumPath,
            CustomFontWeightSlot.SEMIBOLD.weight to semiBoldPath,
            CustomFontWeightSlot.BOLD.weight to boldPath,
            CustomFontWeightSlot.EXTRABOLD.weight to extraBoldPath,
        )
    }
}

@Composable
fun rememberSelectedBrandFont(selectedFontValue: String): FontFamily {
    val primaryPath by rememberPreference(CustomFontPathKey, "")
    val extraWeightPaths = rememberCustomFontExtraWeightPaths()
    return remember(selectedFontValue, primaryPath, extraWeightPaths) {
        when (AppFont.fromValue(selectedFontValue)) {
            AppFont.POPPINS -> PoppinsFontFamily
            AppFont.SYSTEM -> FontFamily.Default
            AppFont.OUTFIT -> OutfitFontFamily
            AppFont.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
            AppFont.CUSTOM -> loadCustomFontFamily(primaryPath, extraWeightPaths)
        }
    }
}
