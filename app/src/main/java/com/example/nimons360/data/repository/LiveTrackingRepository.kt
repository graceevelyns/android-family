package com.example.nimons360.data.repository
import com.example.nimons360.data.model.ActiveMemberPresence
import com.example.nimons360.data.model.IncomingEnvelope
import com.example.nimons360.data.model.IncomingMemberPresencePayload
import com.example.nimons360.data.model.OutgoingPresencePayload
import com.example.nimons360.data.model.PresenceSocketMessage
import com.example.nimons360.data.model.PresenceUpdateInput
import com.example.nimons360.data.storage.DataStoreManager
import com.example.nimons360.data.ws.ILiveTrackingWebSocketClient
import com.example.nimons360.data.ws.LiveTrackingSocketEvent
import com.google.gson.Gson
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ILiveTrackingRepository {
    val activeMembers: StateFlow<List<ActiveMemberPresence>>
    fun startLiveTracking(presenceUpdates: Flow<PresenceUpdateInput>)
    fun stopLiveTracking()
}

@Singleton
class LiveTrackingRepository @Inject constructor(
    private val webSocketClient: ILiveTrackingWebSocketClient,
    private val dataStoreManager: DataStoreManager,
    private val gson: Gson
) : ILiveTrackingRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _activeMembers = MutableStateFlow<List<ActiveMemberPresence>>(emptyList())
    override val activeMembers: StateFlow<List<ActiveMemberPresence>> = _activeMembers.asStateFlow()

    private val activeMemberMap = mutableMapOf<Int, ActiveMemberPresence>()
    private val activeMembersMutex = Mutex()

    private var trackingJob: Job? = null

    override fun startLiveTracking(presenceUpdates: Flow<PresenceUpdateInput>) {
        if (trackingJob != null) return

        trackingJob = repositoryScope.launch {
            val latestPresence = MutableStateFlow<PresenceUpdateInput?>(null)

            coroutineScope {
                launch {
                    presenceUpdates.collect { update ->
                        latestPresence.value = update
                    }
                }

                launch {
                    while (isActive) {
                        val token = dataStoreManager.getToken().firstOrNull().orEmpty()
                            .removePrefix("Bearer ")
                            .trim()
                        if (token.isBlank()) {
                            webSocketClient.disconnect()
                            delay(RECONNECT_DELAY_MS)
                            continue
                        }

                        runCatching {
                            webSocketClient.connect(token).collect { socketEvent ->
                                when (socketEvent) {
                                    is LiveTrackingSocketEvent.Message -> handleIncomingMessage(socketEvent.text)
                                    is LiveTrackingSocketEvent.Failure -> Unit
                                    is LiveTrackingSocketEvent.Opened -> Unit
                                    is LiveTrackingSocketEvent.Closing -> Unit
                                    is LiveTrackingSocketEvent.Closed -> Unit
                                }
                            }
                        }
                        delay(RECONNECT_DELAY_MS)
                    }
                }

                launch {
                    while (isActive) {
                        val currentPresence = latestPresence.value
                        val shareLocation = dataStoreManager.getShareLocation().firstOrNull() ?: true
                        if (shareLocation && currentPresence != null) {
                            safeSend(gson.toJson(currentPresence.toUpdatePresenceMessage()))
                        }
                        delay(HEARTBEAT_INTERVAL_MS)
                    }
                }

                launch {
                    while (isActive) {
                        safeSend(gson.toJson(createPingPongMessage(TYPE_PING)))
                        delay(PING_INTERVAL_MS)
                    }
                }

                launch {
                    while (isActive) {
                        removeExpiredMembers()
                        delay(OFFLINE_CHECK_INTERVAL_MS)
                    }
                }
            }
        }
    }

    override fun stopLiveTracking() {
        trackingJob?.cancel()
        trackingJob = null
        webSocketClient.disconnect()

        repositoryScope.launch {
            activeMembersMutex.withLock {
                activeMemberMap.clear()
                _activeMembers.value = emptyList()
            }
        }
    }

    private suspend fun handleIncomingMessage(rawMessage: String) {
        val envelope = runCatching { gson.fromJson(rawMessage, IncomingEnvelope::class.java) }
            .getOrNull() ?: return

        when (envelope.type) {
            TYPE_MEMBER_PRESENCE_UPDATED -> {
                val payloadJson = gson.toJsonTree(envelope.payload)
                val payload = runCatching {
                    gson.fromJson(payloadJson, IncomingMemberPresencePayload::class.java)
                }.getOrNull() ?: return

                upsertActiveMember(payload, envelope.timestamp)
            }
            TYPE_PING -> {
                safeSend(gson.toJson(createPingPongMessage(TYPE_PONG)))
            }
            TYPE_PONG -> Unit
        }
    }

    private fun safeSend(message: String): Boolean {
        return runCatching { webSocketClient.send(message) }
            .getOrDefault(false)
    }

    private suspend fun upsertActiveMember(
        payload: IncomingMemberPresencePayload,
        timestamp: String?
    ) {
        val lastUpdated = timestamp?.toEpochMillisOrNow() ?: System.currentTimeMillis()

        activeMembersMutex.withLock {
            activeMemberMap[payload.userId] = ActiveMemberPresence(
                userId = payload.userId,
                email = payload.email,
                fullName = payload.fullName,
                latitude = payload.latitude,
                longitude = payload.longitude,
                rotation = payload.rotation.normalizeRotation(),
                batteryLevel = payload.batteryLevel,
                isCharging = payload.isCharging,
                internetStatus = payload.internetStatus,
                profileImageUrl = payload.profileImageUrl,
                metadata = payload.metadata,
                lastUpdatedAtMillis = lastUpdated
            )
            _activeMembers.value = activeMemberMap.values.sortedBy { it.fullName }
        }
    }

    private suspend fun removeExpiredMembers() {
        val now = System.currentTimeMillis()

        activeMembersMutex.withLock {
            val didRemove = activeMemberMap.entries.removeAll { entry ->
                now - entry.value.lastUpdatedAtMillis > OFFLINE_TIMEOUT_MS
            }

            if (didRemove) {
                _activeMembers.value = activeMemberMap.values.sortedBy { it.fullName }
            }
        }
    }

    private fun createPingPongMessage(type: String): PresenceSocketMessage<Map<String, Any?>> {
        return PresenceSocketMessage(
            type = type,
            payload = emptyMap(),
            timestamp = Instant.now().toString()
        )
    }

    private fun PresenceUpdateInput.toUpdatePresenceMessage(): PresenceSocketMessage<OutgoingPresencePayload> {
        return PresenceSocketMessage(
            type = TYPE_UPDATE_PRESENCE,
            payload = OutgoingPresencePayload(
                name = name,
                latitude = latitude,
                longitude = longitude,
                rotation = rotation.normalizeRotation(),
                batteryLevel = batteryLevel.coerceIn(0, 100),
                isCharging = isCharging,
                internetStatus = internetStatus.toSocketInternetStatus(),
                metadata = metadata
            ),
            timestamp = Instant.now().toString()
        )
    }

    private fun String.toSocketInternetStatus(): String {
        return if (equals("wifi", ignoreCase = true)) "wifi" else "mobile"
    }

    private fun Double.normalizeRotation(): Double {
        return ((this % 360.0) + 360.0) % 360.0
    }

    private fun String.toEpochMillisOrNow(): Long {
        return runCatching { Instant.parse(this).toEpochMilli() }
            .getOrElse { System.currentTimeMillis() }
    }

    companion object {
        private const val HEARTBEAT_INTERVAL_MS = 1_000L
        private const val OFFLINE_TIMEOUT_MS = 5_000L
        private const val OFFLINE_CHECK_INTERVAL_MS = 1_000L
        private const val RECONNECT_DELAY_MS = 2_000L
        private const val PING_INTERVAL_MS = 10_000L

        private const val TYPE_UPDATE_PRESENCE = "update_presence"
        private const val TYPE_MEMBER_PRESENCE_UPDATED = "member_presence_updated"
        private const val TYPE_PING = "ping"
        private const val TYPE_PONG = "pong"
    }
}


