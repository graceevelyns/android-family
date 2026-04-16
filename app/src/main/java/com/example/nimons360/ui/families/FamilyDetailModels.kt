package com.example.nimons360.ui.families

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.nimons360.R
import com.example.nimons360.ui.theme.FamilyAccentCoral
import com.example.nimons360.ui.theme.FamilyAccentGold
import com.example.nimons360.ui.theme.FamilyAccentLavender
import com.example.nimons360.ui.theme.FamilyAccentMint
import com.example.nimons360.ui.theme.FamilyAccentSky

internal data class FamilyDetailMemberUiModel(
    val name: String,
    val email: String,
    val accentColor: Color,
    val isCurrentUser: Boolean = false
)

internal data class FamilyDetailUiModel(
    val id: Int,
    val name: String,
    @DrawableRes val iconRes: Int,
    val createdAt: String,
    val familyCode: String,
    val isMember: Boolean,
    val members: List<FamilyDetailMemberUiModel>
)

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
