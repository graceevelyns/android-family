package com.example.nimons360.ui.families

import androidx.annotation.DrawableRes
import com.example.nimons360.R
import com.example.nimons360.data.model.FamilyDetail
import java.util.Locale

data class FamilyDetailMemberUiModel(
    val name: String,
    val email: String,
    val avatarIndex: Int,
    val isCurrentUser: Boolean = false,
    val profileImageUrl: String? = null
)

data class FamilyDetailUiModel(
    val id: Int,
    val name: String,
    @DrawableRes val iconRes: Int,
    val createdAt: String,
    val familyCode: String,
    val isMember: Boolean,
    val members: List<FamilyDetailMemberUiModel>
)

internal fun FamilyDetail.toUiModel(
    currentUserEmail: String? = null,
    currentUserFullName: String? = null
): FamilyDetailUiModel {
    return FamilyDetailUiModel(
        id = id,
        name = name,
        iconRes = iconUrl.toFamilyIconRes(fallbackId = id),
        createdAt = createdAt,
        familyCode = familyCode.orEmpty(),
        isMember = isMember,
        members = members.mapIndexed { index, member ->
            FamilyDetailMemberUiModel(
                name = member.fullName,
                email = member.email,
                avatarIndex = index,
                isCurrentUser = member.matchesCurrentUser(
                    currentUserEmail = currentUserEmail,
                    currentUserFullName = currentUserFullName
                ),
                profileImageUrl = member.profileImageUrl
            )
        }
    )
}

internal val detailFamilyDemoData = listOf(
    FamilyDetailUiModel(
        id = 1,
        name = "Maulana Family",
        iconRes = R.drawable.family_icon_1,
        createdAt = "2024-03-07T00:00:00Z",
        familyCode = "MFA287",
        isMember = true,
        members = listOf(
            FamilyDetailMemberUiModel("Labpro ITB", "labpro@std.stei.itb.ac.id", 0, true),
            FamilyDetailMemberUiModel("Rafi Naufal", "rafi.naufal@example.com", 1),
            FamilyDetailMemberUiModel("Anisa Putri", "anisa@example.com", 2),
            FamilyDetailMemberUiModel("Bagas Wibowo", "bagas@example.com", 3)
        )
    ),
    FamilyDetailUiModel(
        id = 2,
        name = "Study Group",
        iconRes = R.drawable.family_icon_2,
        createdAt = "2024-02-14T00:00:00Z",
        familyCode = "STU482",
        isMember = true,
        members = listOf(
            FamilyDetailMemberUiModel("Dina Pratiwi", "dina@example.com", 0),
            FamilyDetailMemberUiModel("Fikri Ramadhan", "fikri@example.com", 1),
            FamilyDetailMemberUiModel("Rania Putra", "rania@example.com", 2),
            FamilyDetailMemberUiModel("Nadya Lestari", "nadya@example.com", 3)
        )
    ),
    FamilyDetailUiModel(
        id = 3,
        name = "Camping Trip",
        iconRes = R.drawable.family_icon_3,
        createdAt = "2024-01-21T00:00:00Z",
        familyCode = "CMP613",
        isMember = true,
        members = listOf(
            FamilyDetailMemberUiModel("Fauzan Akbar", "fauzan@example.com", 0, true),
            FamilyDetailMemberUiModel("Lukman Hakim", "lukman@example.com", 1),
            FamilyDetailMemberUiModel("Salsa Putri", "salsa@example.com", 2)
        )
    ),
    FamilyDetailUiModel(
        id = 4,
        name = "Neighborhood Watch",
        iconRes = R.drawable.family_icon_4,
        createdAt = "2024-03-02T00:00:00Z",
        familyCode = "NBR905",
        isMember = false,
        members = listOf(
            FamilyDetailMemberUiModel("Ari Saputra", "ari@example.com", 0),
            FamilyDetailMemberUiModel("Bunga Kartika", "bunga@example.com", 1),
            FamilyDetailMemberUiModel("Candra Wijaya", "candra@example.com", 2)
        )
    ),
    FamilyDetailUiModel(
        id = 5,
        name = "ITB 2022 Batch",
        iconRes = R.drawable.family_icon_5,
        createdAt = "2024-03-16T00:00:00Z",
        familyCode = "ITB220",
        isMember = true,
        members = listOf(
            FamilyDetailMemberUiModel("Labpro ITB", "labpro@std.stei.itb.ac.id", 0, true),
            FamilyDetailMemberUiModel("Kezia Maharani", "kezia@example.com", 1),
            FamilyDetailMemberUiModel("Rizky Aditya", "rizky@example.com", 2)
        )
    ),
    FamilyDetailUiModel(
        id = 6,
        name = "Weekend Riders",
        iconRes = R.drawable.family_icon_6,
        createdAt = "2024-03-09T00:00:00Z",
        familyCode = "RIDE47",
        isMember = false,
        members = listOf(
            FamilyDetailMemberUiModel("Gilang Prasetyo", "gilang@example.com", 0),
            FamilyDetailMemberUiModel("Mira Kencana", "mira@example.com", 1),
            FamilyDetailMemberUiModel("Yoga Saputro", "yoga@example.com", 2)
        )
    )
)

@DrawableRes
private fun String.toFamilyIconRes(fallbackId: Int): Int {
    return when (substringAfterLast('/').lowercase(Locale.ENGLISH)) {
        "family_icon_1.png" -> R.drawable.family_icon_1
        "family_icon_2.png" -> R.drawable.family_icon_2
        "family_icon_3.png" -> R.drawable.family_icon_3
        "family_icon_4.png" -> R.drawable.family_icon_4
        "family_icon_5.png" -> R.drawable.family_icon_5
        "family_icon_6.png" -> R.drawable.family_icon_6
        else -> fallbackFamilyIconRes(fallbackId)
    }
}

@DrawableRes
private fun fallbackFamilyIconRes(fallbackId: Int): Int {
    return when ((fallbackId % 6).let { if (it == 0) 6 else it }) {
        1 -> R.drawable.family_icon_1
        2 -> R.drawable.family_icon_2
        3 -> R.drawable.family_icon_3
        4 -> R.drawable.family_icon_4
        5 -> R.drawable.family_icon_5
        else -> R.drawable.family_icon_6
    }
}

private fun com.example.nimons360.data.model.FamilyDetailMember.matchesCurrentUser(
    currentUserEmail: String?,
    currentUserFullName: String?
): Boolean {
    if (!currentUserEmail.isNullOrBlank() && email.equals(currentUserEmail, ignoreCase = true)) {
        return true
    }

    return !currentUserFullName.isNullOrBlank() &&
        fullName.trim().equals(currentUserFullName.trim(), ignoreCase = true)
}
