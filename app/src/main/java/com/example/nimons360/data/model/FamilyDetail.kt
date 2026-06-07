package com.example.nimons360.data.model

data class FamilyDetail(
    val id: Int,
    val name: String,
    val iconUrl: String,
    val isMember: Boolean,
    val familyCode: String?,
    val createdAt: String,
    val updatedAt: String,
    val members: List<FamilyDetailMember>
)

data class FamilyDetailMember(
    val fullName: String,
    val email: String,
    val profileImageUrl: String?
)
