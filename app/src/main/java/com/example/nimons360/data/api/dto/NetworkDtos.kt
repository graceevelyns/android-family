package com.example.nimons360.data.api.dto

import com.google.gson.annotations.SerializedName

// Generic API envelope: { "data": ... }
data class BaseResponse<T>(
    @SerializedName("data")
    val data: T
)

// Auth DTOs
data class LoginRequest(
    @SerializedName("email")
    val email: String,
    @SerializedName("password")
    val password: String
)

data class LoginData(
    @SerializedName("token")
    val token: String,
    @SerializedName("expiresAt")
    val expiresAt: String,
    @SerializedName("user")
    val user: AuthUser
)

data class AuthUser(
    @SerializedName("id")
    val id: Int,
    @SerializedName("nim")
    val nim: String,
    @SerializedName("email")
    val email: String,
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String? = null
)

// Profile DTOs
data class UpdateProfileRequest(
    @SerializedName("fullName")
    val fullName: String
)

data class ProfileResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("nim")
    val nim: String,
    @SerializedName("email")
    val email: String,
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String? = null,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("updatedAt")
    val updatedAt: String
)

// Family list DTOs
data class FamilySummaryResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("iconUrl")
    val iconUrl: String
)

data class FamilyMemberBasicResponse(
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("email")
    val email: String,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String? = null
)

data class FamilyMemberMyFamilyResponse(
    @SerializedName("id")val id: Int,
    @SerializedName("fullName")
    val fullName: String,
    @SerializedName("email")
    val email: String,
    @SerializedName("profileImageUrl")
    val profileImageUrl: String? = null,
    @SerializedName("joinedAt")
    val joinedAt: String
)

data class MyFamilyResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("iconUrl")
    val iconUrl: String,
    @SerializedName("familyCode")
    val familyCode: String,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("updatedAt")
    val updatedAt: String,
    @SerializedName("members")
    val members: List<FamilyMemberMyFamilyResponse>
)

data class DiscoverFamilyResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("iconUrl")
    val iconUrl: String,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("members")
    val members: List<FamilyMemberBasicResponse>
)

data class FamilyDetailResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("iconUrl")
    val iconUrl: String,
    @SerializedName("isMember")
    val isMember: Boolean,
    @SerializedName("familyCode")
    val familyCode: String?,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("updatedAt")
    val updatedAt: String,
    @SerializedName("members")
    val members: List<FamilyMemberBasicResponse>
)

// Family action DTOs
data class CreateFamilyRequest(
    @SerializedName("name")
    val name: String,
    @SerializedName("iconUrl")
    val iconUrl: String
)

data class JoinFamilyRequest(
    @SerializedName("familyId")
    val familyId: Int,
    @SerializedName("familyCode")
    val familyCode: String
)

data class JoinFamilyResponse(
    @SerializedName("joined")
    val joined: Boolean
)

data class LeaveFamilyRequest(
    @SerializedName("familyId")
    val familyId: Int
)

data class LeaveFamilyResponse(
    @SerializedName("left")
    val left: Boolean
)

