package com.example.nimons360.data.ws

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LiveTrackingSocketEvent {
    data object Opened : LiveTrackingSocketEvent
    data class Message(val text: String) : LiveTrackingSocketEvent
    data class Closing(val code: Int, val reason: String) : LiveTrackingSocketEvent
    data class Closed(val code: Int, val reason: String) : LiveTrackingSocketEvent
    data class Failure(val throwable: Throwable) : LiveTrackingSocketEvent
}

interface ILiveTrackingWebSocketClient {
    fun connect(token: String): Flow<LiveTrackingSocketEvent>
    fun send(text: String): Boolean
    fun disconnect(code: Int = NORMAL_CLOSURE_CODE, reason: String = "Client closed")

    companion object {
        const val NORMAL_CLOSURE_CODE = 1000
    }
}

@Singleton
class LiveTrackingWebSocketClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) : ILiveTrackingWebSocketClient {

    @Volatile
    private var webSocket: WebSocket? = null

    override fun connect(token: String): Flow<LiveTrackingSocketEvent> = callbackFlow {
        val normalizedToken = token.removePrefix("Bearer ").trim()

        val request = Request.Builder()
            .url(LIVE_TRACKING_ENDPOINT)
            .header("Authorization", "Bearer $normalizedToken")
            .build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                trySend(LiveTrackingSocketEvent.Opened)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                trySend(LiveTrackingSocketEvent.Message(text))
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                trySend(LiveTrackingSocketEvent.Message(bytes.utf8()))
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                trySend(LiveTrackingSocketEvent.Closing(code, reason))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                trySend(LiveTrackingSocketEvent.Closed(code, reason))
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(LiveTrackingSocketEvent.Failure(t))
                close()
            }
        }

        val socket = okHttpClient.newWebSocket(request, listener)
        webSocket = socket

        awaitClose {
            if (webSocket === socket) {
                webSocket = null
            }
            runCatching {
                socket.close(ILiveTrackingWebSocketClient.NORMAL_CLOSURE_CODE, "Flow collector cancelled")
            }
        }
    }

    override fun send(text: String): Boolean {
        return runCatching { webSocket?.send(text) == true }
            .getOrDefault(false)
    }

    override fun disconnect(code: Int, reason: String) {
        runCatching {
            webSocket?.close(code, reason)
        }
        webSocket = null
    }

    companion object {
        private const val LIVE_TRACKING_ENDPOINT = "wss://mad.labpro.hmif.dev/ws/live"
    }
}

