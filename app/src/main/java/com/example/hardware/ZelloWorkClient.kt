package com.example.hardware

import android.content.Context
import com.example.data.EmergencyRepository
import com.example.util.ZelloHelpers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class ZelloWorkStatus(val label: String) {
    DISCONNECTED("Desconectado"),
    CONNECTING("Conectando…"),
    CONNECTED("Conectado"),
    ERROR("Error de conexión"),
}

data class ZelloWorkState(
    val status: ZelloWorkStatus = ZelloWorkStatus.DISCONNECTED,
    val statusMessage: String = "Ingresa tu red Zello Work, canal y credenciales.",
    val connectedChannel: String = "",
    val onlineUsers: Int = 0,
)

/**
 * Lightweight Zello Work Channel API WebSocket client built on top of OkHttp.
 * Handles logon, inbound on_text_message / on_location / on_stream_start / on_channel_status,
 * and outbound send_text_message without storing plaintext passwords in Room or disk.
 */
class ZelloWorkClient(
    private val appContext: Context,
    private val repository: EmergencyRepository,
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seqCounter = AtomicInteger(1)
    private var webSocket: WebSocket? = null
    private var activeChannel: String = ""

    private val _state = MutableStateFlow(ZelloWorkState())
    val state: StateFlow<ZelloWorkState> = _state.asStateFlow()

    fun connect(
        networkOrUrl: String,
        channel: String,
        username: String,
        passwordOrToken: String,
        useAuthToken: Boolean = false,
    ) {
        val cleanChannel = channel.trim()
        val wsUrl = buildWebSocketUrl(networkOrUrl, cleanChannel)
        if (wsUrl == null || cleanChannel.isEmpty()) {
            _state.update {
                it.copy(
                    status = ZelloWorkStatus.ERROR,
                    statusMessage = "Verifica el nombre de red/URL y el canal.",
                )
            }
            return
        }

        disconnect()
        activeChannel = cleanChannel
        _state.update {
            ZelloWorkState(
                status = ZelloWorkStatus.CONNECTING,
                statusMessage = "Conectando a $cleanChannel…",
            )
        }

        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(ws: WebSocket, response: Response) {
                    val logon = buildLogonJson(
                        seq = seqCounter.getAndIncrement(),
                        username = username.trim(),
                        passwordOrToken = passwordOrToken.trim(),
                        channel = cleanChannel,
                        useAuthToken = useAuthToken,
                    )
                    ws.send(logon)
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    handleInboundJson(text)
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    _state.update {
                        it.copy(
                            status = ZelloWorkStatus.ERROR,
                            statusMessage = t.localizedMessage?.takeIf { m -> m.isNotBlank() }
                                ?: "No se pudo conectar al servidor Zello Work.",
                        )
                    }
                    webSocket = null
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    _state.update {
                        if (it.status == ZelloWorkStatus.ERROR) it
                        else ZelloWorkState(
                            status = ZelloWorkStatus.DISCONNECTED,
                            statusMessage = reason.ifBlank { "Conexión cerrada." },
                        )
                    }
                    webSocket = null
                }
            },
        )
    }

    fun disconnect() {
        webSocket?.let { ws ->
            runCatching { ws.close(1000, "Desconectado por usuario") }
        }
        webSocket = null
        activeChannel = ""
        _state.update {
            ZelloWorkState(
                status = ZelloWorkStatus.DISCONNECTED,
                statusMessage = "Desconectado de Zello Work.",
            )
        }
    }

    fun sendChannelMessage(text: String): Boolean {
        val ws = webSocket ?: return false
        if (_state.value.status != ZelloWorkStatus.CONNECTED || activeChannel.isEmpty()) return false
        val payload = buildSendTextJson(
            seq = seqCounter.getAndIncrement(),
            channel = activeChannel,
            text = text.trim().take(2000),
        )
        return runCatching { ws.send(payload) }.getOrDefault(false)
    }

    private fun handleInboundJson(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val command = json.optString("command")

        if (command.isEmpty() && json.has("seq")) {
            val ok = json.optBoolean("success", false)
            val err = json.optString("error")
            if (json.optInt("seq") == 1) {
                if (ok) {
                    _state.update {
                        it.copy(
                            status = ZelloWorkStatus.CONNECTED,
                            connectedChannel = activeChannel,
                            statusMessage = "Conectado al canal '$activeChannel'.",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            status = ZelloWorkStatus.ERROR,
                            statusMessage = "Acceso rechazado: ${err.ifBlank { "verifica credenciales" }}",
                        )
                    }
                    webSocket?.close(1000, "Logon failed")
                    webSocket = null
                }
            }
            return
        }

        when (command) {
            "on_channel_status" -> {
                val users = json.optInt("users_online", _state.value.onlineUsers)
                val statusStr = json.optString("status")
                _state.update {
                    it.copy(
                        onlineUsers = users,
                        status = if (statusStr == "online" || it.status == ZelloWorkStatus.CONNECTED) ZelloWorkStatus.CONNECTED else it.status,
                    )
                }
            }
            "on_text_message" -> {
                val channel = json.optString("channel", activeChannel)
                val from = json.optString("from", "Despacho")
                val msg = json.optString("text")
                if (msg.isNotBlank()) recordAndMaybeNotify(channel, from, msg)
            }
            "on_location" -> {
                val channel = json.optString("channel", activeChannel)
                val from = json.optString("from", "Unidad")
                val lat = json.optDouble("latitude", Double.NaN)
                val lng = json.optDouble("longitude", Double.NaN)
                val addr = json.optString("formatted_address")
                val msg = if (!lat.isNaN() && !lng.isNaN()) {
                    "Ubicación compartida: ${addr.ifBlank { "$lat, $lng" }} https://maps.google.com/?q=$lat,$lng"
                } else {
                    "Ubicación recibida: $addr"
                }
                recordAndMaybeNotify(channel, from, msg)
            }
            "on_stream_start" -> {
                val channel = json.optString("channel", activeChannel)
                val from = json.optString("from", "Canal")
                recordAndMaybeNotify(channel, from, "Transmisión de voz en vivo iniciada")
            }
        }
    }

    private fun recordAndMaybeNotify(channel: String, sender: String, message: String) {
        scope.launch {
            val isUrgent = ZelloHelpers.isUrgentDispatchText("$channel $sender $message")
            repository.recordZelloAlert(
                source = "WORK_WS",
                channel = channel.ifBlank { activeChannel },
                sender = sender.ifBlank { "Zello Work" },
                message = message,
                isUrgent = isUrgent,
            )
            if (isUrgent) {
                EarthquakeNotifier(appContext).notifyZelloUrgentAlert(
                    channel = channel,
                    sender = sender,
                    message = message,
                )
            }
        }
    }

    companion object {
        fun buildWebSocketUrl(networkOrUrl: String, channel: String): String? {
            val trimmed = networkOrUrl.trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.startsWith("wss://") || trimmed.startsWith("ws://")) return trimmed
            val cleanNet = trimmed
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore('/')
                .trim()
            if (cleanNet.isEmpty()) return null
            val host = if (cleanNet.contains('.')) cleanNet else "$cleanNet.zellowork.io"
            val encodedChannel = java.net.URLEncoder.encode(channel, "UTF-8").replace("+", "%20")
            return "wss://$host/ws/$encodedChannel"
        }

        fun buildLogonJson(
            seq: Int,
            username: String,
            passwordOrToken: String,
            channel: String,
            useAuthToken: Boolean,
        ): String = JSONObject().apply {
            put("command", "logon")
            put("seq", seq)
            if (useAuthToken && passwordOrToken.isNotEmpty()) {
                put("auth_token", passwordOrToken)
            } else {
                if (username.isNotEmpty()) put("username", username)
                if (passwordOrToken.isNotEmpty()) put("password", passwordOrToken)
            }
            put("channels", JSONArray().put(channel))
        }.toString()

        fun buildSendTextJson(
            seq: Int,
            channel: String,
            text: String,
        ): String = JSONObject().apply {
            put("command", "send_text_message")
            put("seq", seq)
            put("channel", channel)
            put("text", text)
        }.toString()
    }
}
