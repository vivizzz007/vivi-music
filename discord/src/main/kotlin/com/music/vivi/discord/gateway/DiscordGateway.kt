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

import com.music.vivi.discord.presence.Presence
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.header
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class DiscordGateway(
    private val token: String,
    private val properties: IdentifyProperties,
    private val userAgent: String,
) : CoroutineScope {
    private val logger = Logger.getLogger(DiscordGateway::class.java.name)
    private val gatewayUrl = "wss://gateway.discord.gg/?v=9&encoding=json"
    private var websocket: DefaultClientWebSocketSession? = null
    private var sequence = 0
    private var sessionId: String? = null
    private var resumeGatewayUrl: String? = null
    private var heartbeatJob: Job? = null
    private var reconnectionJob: Job? = null
    private var currentReconnectDelay = INITIAL_RECONNECT_DELAY
    private var connected = false
    private var authFailed = false
    private val sessionReady = MutableStateFlow(false)

    @Volatile
    private var awaitingAck = false

    @Volatile
    private var lastPresence: Presence? = null

    @Volatile
    private var lastExternalStatus: String? = null

    @Volatile
    private var onExternalStatusChanged: ((String) -> Unit)? = null

    fun setOnExternalStatusChanged(listener: ((String) -> Unit)?) {
        onExternalStatusChanged = listener
    }

    private val client = HttpClient { install(WebSockets) }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        logger.log(Level.WARNING, "DiscordGateway unhandled error: ${throwable.message}", throwable)
    }
    private var scopeJob = SupervisorJob()

    override val coroutineContext: CoroutineContext
        get() = scopeJob + Dispatchers.IO + exceptionHandler

    fun connect() {
        if (authFailed) {
            logger.warning("Gateway authentication previously failed (4004); skipping connect.")
            return
        }
        if (connected || isWebSocketConnected()) return
        if (!scopeJob.isActive) scopeJob = SupervisorJob()

        reconnectionJob?.cancel()
        reconnectionJob = launch {
            try {
                val url = resumeGatewayUrl ?: gatewayUrl
                logger.info("Connecting to Discord Gateway at $url")
                websocket = client.webSocketSession(url) {
                    header("User-Agent", userAgent)
                    header("Accept-Language", "en-US")
                    header("Cache-Control", "no-cache")
                    header("Pragma", "no-cache")
                }
                logger.info("WebSocket session opened, awaiting Gateway READY.")
                websocket!!.incoming.receiveAsFlow().collect { frame ->
                    if (frame is Frame.Text) {
                        onMessage(json.decodeFromString(frame.readText()))
                    }
                }
                reconnectionJob = null
                handleClose()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Gateway connection error: ${e.message}")
                reconnectionJob = null
                scheduleReconnection()
            }
        }
    }

    private fun scheduleReconnection() {
        if (!scopeJob.isActive || authFailed || reconnectionJob?.isActive == true) return
        heartbeatJob?.cancel()
        connected = false
        reconnectionJob = launch {
            try {
                delay(currentReconnectDelay)
                if (!scopeJob.isActive) return@launch
                logger.info("Attempting to reconnect...")
                connect()
                currentReconnectDelay = (currentReconnectDelay * 2).coerceAtMost(MAX_RECONNECT_DELAY)
            } catch (_: CancellationException) {
            }
        }
    }

    private suspend fun handleClose() {
        heartbeatJob?.cancel()
        connected = false
        sessionReady.value = false
        awaitingAck = false
        lastExternalStatus = null
        val close = try {
            websocket?.closeReason?.await()
        } catch (_: Exception) {
            null
        }
        val code = close?.code?.toInt()
        logger.warning("Gateway closed with code: $code, reason: ${close?.message}")
        when (code) {
            4004, in 4010..4014 -> {
                if (code == 4004) authFailed = true
                lastGatewayError = "Discord Gateway rejected connection ($code: ${close?.message ?: "Authentication failed"}). Try logging out and back in."
                logger.severe("Gateway fatal close code $code (${close?.message}); stopping reconnects.")
            }
            4000 -> {
                delay(200.milliseconds)
                connect()
            }
            else -> scheduleReconnection()
        }
    }

    private suspend fun onMessage(payload: Payload) {
        logger.info("Gateway received: op=${payload.op}, seq=${payload.s}, event=${payload.t}")
        payload.s?.let { sequence = it }
        when (payload.op) {
            OpCode.DISPATCH -> handleDispatch(payload)
            OpCode.HEARTBEAT -> sendHeartBeat()
            OpCode.HEARTBEAT_ACK -> awaitingAck = false
            OpCode.RECONNECT -> reconnectWebSocket()
            OpCode.INVALID_SESSION -> handleInvalidSession()
            OpCode.HELLO -> handleHello(payload)
            else -> {}
        }
    }

    private fun handleDispatch(payload: Payload) {
        when (payload.t) {
            "READY" -> {
                val ready = json.decodeFromJsonElement<Ready>(payload.d!!)
                sessionId = ready.sessionId
                resumeGatewayUrl = ready.resumeGatewayUrl?.let { "$it/?v=9&encoding=json" }
                currentReconnectDelay = INITIAL_RECONNECT_DELAY
                lastGatewayError = null
                connected = true
                sessionReady.value = true
                logger.info("Gateway READY: session_id=$sessionId")
                lastPresence?.let { presence ->
                    launch { send(OpCode.PRESENCE_UPDATE, presence) }
                }
            }
            "RESUMED" -> {
                currentReconnectDelay = INITIAL_RECONNECT_DELAY
                lastGatewayError = null
                connected = true
                sessionReady.value = true
                logger.info("Gateway: Session Resumed")
                lastPresence?.let { presence ->
                    launch { send(OpCode.PRESENCE_UPDATE, presence) }
                }
            }
            "SESSIONS_REPLACE" -> {
                val externalStatus = extractExternalSessionStatus(payload.d, sessionId, json)
                if (externalStatus != null && externalStatus != lastExternalStatus) {
                    val previous = lastExternalStatus
                    lastExternalStatus = externalStatus
                    if (previous != null) {
                        onExternalStatusChanged?.invoke(externalStatus)
                    }
                }
            }
        }
    }

    private suspend fun handleInvalidSession() {
        logger.warning("Gateway: Invalid Session, re-identifying")
        connected = false
        sessionReady.value = false
        sessionId = null
        sequence = 0
        resumeGatewayUrl = null
        delay(150)
        sendIdentify()
    }

    private suspend fun handleHello(payload: Payload) {
        if (sequence > 0 && !sessionId.isNullOrBlank()) {
            sendResume()
        } else {
            sendIdentify()
        }
        val interval = json.decodeFromJsonElement<Heartbeat>(payload.d!!).heartbeatInterval
        startHeartbeatJob(interval)
    }

    private suspend fun sendHeartBeat() {
        send(OpCode.HEARTBEAT, if (sequence == 0) null else sequence)
    }

    private suspend fun reconnectWebSocket() {
        try {
            websocket?.close(CloseReason(code = 4000, message = "Attempting to reconnect"))
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Error during websocket reconnect", e)
        }
    }

    private suspend fun sendIdentify() {
        val cleanToken = token.trim().removeSurrounding("\"")
        logger.info("Gateway: Sending IDENTIFY (token len=${cleanToken.length}, parts=${cleanToken.split('.').size})")
        send(
            OpCode.IDENTIFY,
            Identify(properties = properties, token = cleanToken),
        )
    }

    private suspend fun sendResume() {
        logger.info("Gateway: Sending RESUME")
        send(
            OpCode.RESUME,
            Resume(seq = sequence, sessionId = sessionId, token = token.trim().removeSurrounding("\"")),
        )
    }

    private fun startHeartbeatJob(interval: Long) {
        heartbeatJob?.cancel()
        awaitingAck = false
        heartbeatJob = launch {
            try {
                while (isActive) {
                    if (awaitingAck) {
                        logger.warning("Gateway: Missed HEARTBEAT_ACK; closing zombie socket")
                        websocket?.close(CloseReason(code = 4000, message = "Heartbeat ACK timeout"))
                        break
                    }
                    awaitingAck = true
                    sendHeartBeat()
                    delay(interval)
                }
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                logger.log(Level.WARNING, "Heartbeat error: ${e.message}")
            }
        }
    }

    fun isWebSocketConnected(): Boolean {
        return websocket?.incoming != null && websocket?.outgoing?.isClosedForSend == false
    }

    private suspend inline fun <reified T> send(op: OpCode, d: T?) {
        try {
            if (websocket?.isActive == true) {
                val payload = json.encodeToString(Payload(op = op, d = json.encodeToJsonElement(d)))
                if (op == OpCode.IDENTIFY) {
                    logger.info("Gateway sending payload: [REDACTED IDENTIFY PAYLOAD]")
                } else {
                    logger.info("Gateway sending payload: $payload")
                }
                websocket?.send(Frame.Text(payload))
            }
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Gateway error sending payload $op: ${e.message}")
        }
    }

    suspend fun clearActivity(status: String = "online") {
        val empty = Presence(
            activities = emptyList(),
            afk = status == "idle",
            since = if (status == "idle") System.currentTimeMillis() else 0L,
            status = status,
        )
        lastPresence = empty
        sendActivity(empty)
    }

    suspend fun sendActivity(presence: Presence) {
        if (authFailed) return
        lastPresence = presence
        val ready = withTimeoutOrNull(5.seconds) {
            sessionReady.first { it || authFailed }
        } == true
        if (!ready || authFailed) {
            if (!authFailed) {
                logger.warning("Gateway: Timeout waiting for socket connection to send activity")
            }
            return
        }
        send(OpCode.PRESENCE_UPDATE, presence)
    }

    fun close() {
        reconnectionJob?.cancel()
        heartbeatJob?.cancel()
        heartbeatJob = null
        resumeGatewayUrl = null
        sessionId = null
        connected = false
        sessionReady.value = false
        awaitingAck = false
        lastExternalStatus = null
        scopeJob.cancelChildren()
        try {
            runBlocking {
                websocket?.close()
                websocket = null
            }
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Error closing websocket", e)
        }
    }

    companion object {
        private val INITIAL_RECONNECT_DELAY = 1.seconds
        private val MAX_RECONNECT_DELAY = 60.seconds
        @Volatile
        var lastGatewayError: String? = null
    }
}

