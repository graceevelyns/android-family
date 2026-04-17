package com.example.nimons360.ui.families

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.nimons360.R
import com.example.nimons360.data.model.FamilyDetail
import com.example.nimons360.ui.theme.FamilyAccentCoral
import com.example.nimons360.ui.theme.FamilyAccentGold
import com.example.nimons360.ui.theme.FamilyAccentLavender
import com.example.nimons360.ui.theme.FamilyAccentMint
import com.example.nimons360.ui.theme.FamilyAccentSky
import java.util.Locale

data class FamilyDetailMemberUiModel(
    val name: String,
    val email: String,
    val accentColor: Color,
    val isCurrentUser: Boolean = false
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
                accentColor = accentColorForIndex(index),
                isCurrentUser = member.matchesCurrentUser(
                    currentUserEmail = currentUserEmail,
                    currentUserFullName = currentUserFullName
                )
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
            FamilyDetailMemberUiModel("Labpro ITB", "labpro@std.stei.itb.ac.id", FamilyAccentSky, true),
            FamilyDetailMemberUiModel("Rafi Naufal", "rafi.naufal@example.com", FamilyAccentCoral),
            FamilyDetailMemberUiModel("Anisa Putri", "anisa@example.com", FamilyAccentMint),
            FamilyDetailMemberUiModel("Bagas Wibowo", "bagas@example.com", FamilyAccentGold)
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
            FamilyDetailMemberUiModel("Dina Pratiwi", "dina@example.com", FamilyAccentLavender),
            FamilyDetailMemberUiModel("Fikri Ramadhan", "fikri@example.com", FamilyAccentCoral),
            FamilyDetailMemberUiModel("Rania Putra", "rania@example.com", FamilyAccentMint),
            FamilyDetailMemberUiModel("Nadya Lestari", "nadya@example.com", FamilyAccentSky)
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
            FamilyDetailMemberUiModel("Fauzan Akbar", "fauzan@example.com", FamilyAccentGold, true),
            FamilyDetailMemberUiModel("Lukman Hakim", "lukman@example.com", FamilyAccentCoral),
            FamilyDetailMemberUiModel("Salsa Putri", "salsa@example.com", FamilyAccentSky)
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
            FamilyDetailMemberUiModel("Ari Saputra", "ari@example.com", FamilyAccentSky),
            FamilyDetailMemberUiModel("Bunga Kartika", "bunga@example.com", FamilyAccentCoral),
            FamilyDetailMemberUiModel("Candra Wijaya", "candra@example.com", FamilyAccentMint)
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
            FamilyDetailMemberUiModel("Labpro ITB", "labpro@std.stei.itb.ac.id", FamilyAccentSky, true),
            FamilyDetailMemberUiModel("Kezia Maharani", "kezia@example.com", FamilyAccentLavender),
            FamilyDetailMemberUiModel("Rizky Aditya", "rizky@example.com", FamilyAccentMint)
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
            FamilyDetailMemberUiModel("Gilang Prasetyo", "gilang@example.com", FamilyAccentGold),
            FamilyDetailMemberUiModel("Mira Kencana", "mira@example.com", FamilyAccentCoral),
            FamilyDetailMemberUiModel("Yoga Saputro", "yoga@example.com", FamilyAccentMint)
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

private fun accentColorForIndex(index: Int): Color {
    return when (index % 5) {
        0 -> FamilyAccentSky
        1 -> FamilyAccentCoral
        2 -> FamilyAccentMint
        3 -> FamilyAccentGold
        else -> FamilyAccentLavender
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
