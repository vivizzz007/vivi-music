/**
 * vivimusic Project (C) 2027
 * Licensed under GPL-3.0 | See git history for contributors
 */
/*
 *  ******************************************************************
 *  * Copyright (C) 2027 vivimusic Project
 *  *
 *  * This file is part of the :discord module, created and maintained
 *  * exclusively for vivimusic. Any reuse, modification, or distribution
 *  * of this module or its source files must retain this notice and
 *  * explicitly credit the original developer (vivimusic) in every
 *  * .kt file and in your project's documentation.
 *  *
 *  * Distributed under the GNU General Public License v3.0 (GPL-3.0),
 *  * "AS IS" without warranty of any kind.
 *  ******************************************************************
 */
package com.music.vivi.discord.rpc

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.logging.Logger

private const val SETTINGS_PROTO_URL = "https://discord.com/api/v9/users/@me/settings-proto/1"
private val VALID_STATUSES = setOf("online", "idle", "dnd", "invisible")
private val statusSyncLogger = Logger.getLogger("UserStatusSync")

internal suspend fun updateDiscordAccountStatus(
    client: HttpClient,
    token: String,
    status: String,
    userAgent: String,
    superPropertiesBase64: String? = null,
): Boolean {
    if (status !in VALID_STATUSES) return false
    val cleanToken = token.trim().removeSurrounding("\"")
    return runCatching {
        val getResp = client.get(SETTINGS_PROTO_URL) {
            header("Authorization", cleanToken)
            header("User-Agent", userAgent)
            if (superPropertiesBase64 != null) header("X-Super-Properties", superPropertiesBase64)
        }
        if (!getResp.status.isSuccess()) {
            statusSyncLogger.warning("GET settings-protos/1 failed: ${getResp.status}")
            return false
        }

        val currentBase64 = JSONObject(getResp.bodyAsText()).optString("settings", "")
        if (currentBase64.isEmpty()) return false

        val rawBytes = Base64.getDecoder().decode(currentBase64)
        val patchedBytes = patchStatusInPreloadedUserSettings(rawBytes, status) ?: run {
            statusSyncLogger.warning("StatusSettings field not found in PreloadedUserSettings; skipping PATCH")
            return false
        }

        val patchedBase64 = Base64.getEncoder().encodeToString(patchedBytes)
        val patchBody = JSONObject().put("settings", patchedBase64).toString()
        val patchResp = client.patch(SETTINGS_PROTO_URL) {
            header("Authorization", cleanToken)
            header("User-Agent", userAgent)
            if (superPropertiesBase64 != null) header("X-Super-Properties", superPropertiesBase64)
            header("Content-Type", "application/json")
            setBody(patchBody)
        }
        if (!patchResp.status.isSuccess()) {
            statusSyncLogger.warning("PATCH settings-protos/1 failed: ${patchResp.status}")
            return false
        }
        true
    }.getOrElse {
        statusSyncLogger.warning("Failed to update Discord account status: ${it.message}")
        false
    }
}

private data class ProtoField(val tag: Long, val wireType: Int, val fieldNumber: Int, val rawValue: ByteArray)

private fun patchStatusInPreloadedUserSettings(bytes: ByteArray, newStatus: String): ByteArray? {
    val fields = parseProtoFields(bytes) ?: return null
    var replaced = false
    val out = ByteArrayOutputStream(bytes.size + 16)

    for (field in fields) {
        writeVarint(out, field.tag)
        if (!replaced && field.wireType == 2 && isStatusSettingsMessage(field.rawValue)) {
            val patchedSub = patchStatusSettingsSubmessage(field.rawValue, newStatus) ?: return null
            writeVarint(out, patchedSub.size.toLong())
            out.write(patchedSub)
            replaced = true
        } else {
            if (field.wireType == 2) writeVarint(out, field.rawValue.size.toLong())
            out.write(field.rawValue)
        }
    }
    return if (replaced) out.toByteArray() else null
}

private fun isStatusSettingsMessage(bytes: ByteArray): Boolean {
    val subFields = parseProtoFields(bytes) ?: return false
    val statusWrapper = subFields.firstOrNull { it.fieldNumber == 1 && it.wireType == 2 } ?: return false
    val innerFields = parseProtoFields(statusWrapper.rawValue) ?: return false
    val innerStr = innerFields.firstOrNull { it.fieldNumber == 1 && it.wireType == 2 } ?: return false
    return innerStr.rawValue.toString(Charsets.UTF_8) in VALID_STATUSES
}

private fun patchStatusSettingsSubmessage(bytes: ByteArray, newStatus: String): ByteArray? {
    val subFields = parseProtoFields(bytes) ?: return null
    val out = ByteArrayOutputStream(bytes.size + 16)
    val encodedWrapper = encodeStringValue(newStatus)
    var wroteStatus = false

    for (field in subFields) {
        if (field.fieldNumber == 1 && field.wireType == 2) {
            writeVarint(out, field.tag)
            writeVarint(out, encodedWrapper.size.toLong())
            out.write(encodedWrapper)
            wroteStatus = true
        } else {
            writeVarint(out, field.tag)
            if (field.wireType == 2) writeVarint(out, field.rawValue.size.toLong())
            out.write(field.rawValue)
        }
    }
    return if (wroteStatus) out.toByteArray() else null
}

private fun encodeStringValue(value: String): ByteArray {
    val strBytes = value.toByteArray(Charsets.UTF_8)
    val out = ByteArrayOutputStream(strBytes.size + 4)
    out.write(0x0A) // field 1, wire type 2
    writeVarint(out, strBytes.size.toLong())
    out.write(strBytes)
    return out.toByteArray()
}

private fun parseProtoFields(bytes: ByteArray): List<ProtoField>? {
    val result = mutableListOf<ProtoField>()
    var pos = 0
    while (pos < bytes.size) {
        val (tag, nextPos) = readVarint(bytes, pos) ?: return null
        pos = nextPos
        val wireType = (tag and 0x07L).toInt()
        val fieldNumber = (tag ushr 3).toInt()
        if (fieldNumber <= 0) return null

        val valueEnd: Int
        val rawValue: ByteArray
        when (wireType) {
            0 -> {
                val (_, afterVarint) = readVarint(bytes, pos) ?: return null
                valueEnd = afterVarint
                rawValue = bytes.copyOfRange(pos, valueEnd)
            }
            1 -> {
                valueEnd = pos + 8
                if (valueEnd > bytes.size) return null
                rawValue = bytes.copyOfRange(pos, valueEnd)
            }
            2 -> {
                val (len, afterLen) = readVarint(bytes, pos) ?: return null
                if (len < 0 || len > bytes.size - afterLen) return null
                pos = afterLen
                valueEnd = pos + len.toInt()
                rawValue = bytes.copyOfRange(pos, valueEnd)
            }
            5 -> {
                valueEnd = pos + 4
                if (valueEnd > bytes.size) return null
                rawValue = bytes.copyOfRange(pos, valueEnd)
            }
            else -> return null
        }
        result.add(ProtoField(tag, wireType, fieldNumber, rawValue))
        pos = valueEnd
    }
    return result
}

private fun readVarint(bytes: ByteArray, start: Int): Pair<Long, Int>? {
    var value = 0L
    var shift = 0
    var pos = start
    while (pos < bytes.size && shift < 64) {
        val b = bytes[pos++].toInt() and 0xFF
        value = value or ((b.toLong() and 0x7FL) shl shift)
        if ((b and 0x80) == 0) return value to pos
        shift += 7
    }
    return null
}

private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
    var v = value
    while ((v and -128L) != 0L) {
        out.write(((v.toInt() and 0x7F) or 0x80))
        v = v ushr 7
    }
    out.write(v.toInt() and 0x7F)
}

