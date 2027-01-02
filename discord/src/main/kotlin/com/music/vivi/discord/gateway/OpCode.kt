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
package com.music.vivi.discord.gateway

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(OpCodeSerializer::class)
enum class OpCode(val value: Int) {
    DISPATCH(0),
    HEARTBEAT(1),
    IDENTIFY(2),
    PRESENCE_UPDATE(3),
    VOICE_STATE(4),
    RESUME(6),
    RECONNECT(7),
    REQUEST_GUILD_MEMBERS(8),
    INVALID_SESSION(9),
    HELLO(10),
    HEARTBEAT_ACK(11),
    UNKNOWN(-1);
}

class OpCodeSerializer : KSerializer<OpCode> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("OpCode", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): OpCode {
        val code = decoder.decodeInt()
        return OpCode.entries.firstOrNull { it.value == code } ?: OpCode.UNKNOWN
    }

    override fun serialize(encoder: Encoder, value: OpCode) {
        encoder.encodeInt(value.value)
    }
}

