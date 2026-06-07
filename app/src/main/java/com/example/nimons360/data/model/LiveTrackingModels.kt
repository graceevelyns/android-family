package com.example.nimons360.data.model

import com.google.gson.annotations.SerializedName

data class PresenceUpdateInput(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val rotation: Double,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val internetStatus: String,
    val metadata: Map<String, Any?> = emptyMap()
)

data class ActiveMemberPresence(
    val userId: Int,
    val email: String,
    val fullName: String,
    val latitude: Double,
    val longitude: Double,
    val rotation: Double,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val internetStatus: String,
    val profileImageUrl: String?,
    val metadata: Map<String, Any?>,
    val lastUpdatedAtMillis: Long
)

internal data class PresenceSocketMessage<T>(
    @SerializedName("type")
    val type: String,
    @SerializedName("payload")
    val payload: T,
    @SerializedName("timestamp")
    val timestamp: String
)

internal data class OutgoingPresencePayload(
    @SerializedName("name")
    val name: String,
    @SerializedName("latitude")
    val latitude: Double,
    @SerializedName("longitude")
    val longitude: Double,
    @SerializedName("rotation")
    val rotation: Double,
    @SerializedName("batteryLevel")
    val batteryLevel: Int,
    @SerializedName("isCharging")
    val isCharging: Boolean,
    @SerializedName("internetStatus")
    val internetStatus: String,
    @SerializedName("metadata")
    val metadata: Map<String, Any?>
)

internal data class IncomingEnvelope(
    @SerializedName("type")
    val type: String,
    @SerializedName("payload")
    val payload: Any?,
    @SerializedName("timestamp")
    val timestamp: String?
)

internal data class IncomingMemberPresencePayload(
    @SerializedName("userId")
    val userId: Int,
    @SerializedName("email")
    val email: String,
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("latitude")
    val latitude: Double,
    @SerializedName("longitude")
    val longitude: Double,
    @SerializedName("rotation")
    val rotation: Double,
    @SerializedName("batteryLevel")
    val batteryLevel: Int,
    @SerializedName("isCharging")
    val isCharging: Boolean,
    @SerializedName("internetStatus")
    val internetStatus: String,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String? = null,
    @SerializedName("metadata")
    val metadata: Map<String, Any?> = emptyMap()
)

