package com.example.nimons360.ui.families

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nimons360.R
import com.example.nimons360.ui.components.AppFilterChip
import com.example.nimons360.ui.components.AppSearchField
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.ui.theme.FamilyAccentCoral
import com.example.nimons360.ui.theme.FamilyAccentCoralDark
import com.example.nimons360.ui.theme.FamilyAccentGold
import com.example.nimons360.ui.theme.FamilyAccentGoldDark
import com.example.nimons360.ui.theme.FamilyAccentLavender
import com.example.nimons360.ui.theme.FamilyAccentLavenderDark
import com.example.nimons360.ui.theme.FamilyAccentMint
import com.example.nimons360.ui.theme.FamilyAccentMintDark
import com.example.nimons360.ui.theme.FamilyAccentSky
import com.example.nimons360.ui.theme.FamilyAccentSkyDark
import com.example.nimons360.ui.theme.FamilyAccentTeal
import com.example.nimons360.ui.theme.FamilyAccentTealDark
import com.example.nimons360.ui.theme.SurfaceTintDividerDark
import com.example.nimons360.ui.theme.SurfaceTintDividerLight

private enum class FamilyFilter {
    ALL,
    MINE
}

private enum class FamilyAccent {
    CORAL,
    SKY,
    MINT,
    GOLD,
    LAVENDER,
    TEAL
}

private data class FamilyUiModel(
    val name: String,
    @DrawableRes val iconRes: Int,
    val accent: FamilyAccent,
    val isPinned: Boolean,
    val isMine: Boolean
)

private val demoFamilies = listOf(
    FamilyUiModel(
        name = "Maulana Family",
        iconRes = R.drawable.family_icon_1,
        accent = FamilyAccent.CORAL,
        isPinned = true,
        isMine = true
    ),
    FamilyUiModel(
        name = "Study Group",
        iconRes = R.drawable.family_icon_2,
        accent = FamilyAccent.SKY,
        isPinned = true,
        isMine = true
    ),
    FamilyUiModel(
        name = "Camping Trip",
        iconRes = R.drawable.family_icon_3,
        accent = FamilyAccent.MINT,
        isPinned = false,
        isMine = true
    ),
    FamilyUiModel(
        name = "Neighborhood Watch",
        iconRes = R.drawable.family_icon_4,
        accent = FamilyAccent.GOLD,
        isPinned = false,
        isMine = false
    ),
    FamilyUiModel(
        name = "ITB 2022 Batch",
        iconRes = R.drawable.family_icon_5,
        accent = FamilyAccent.LAVENDER,
        isPinned = false,
        isMine = true
    ),
    FamilyUiModel(
        name = "Weekend Riders",
        iconRes = R.drawable.family_icon_6,
        accent = FamilyAccent.TEAL,
        isPinned = false,
        isMine = false
    )
)

@Composable
fun FamiliesScreen() {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(FamilyFilter.ALL) }

    val searchResults = demoFamilies.filter { family ->
        query.isBlank() || family.name.contains(query, ignoreCase = true)
    }
    val visibleFamilies = when (selectedFilter) {
        FamilyFilter.ALL -> searchResults
        FamilyFilter.MINE -> searchResults.filter { it.isMine }
    }
    val pinnedFamilies = visibleFamilies.filter { it.isPinned }
    val allFamilies = visibleFamilies.filterNot { it.isPinned }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {},
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
            ) {
                PlusIcon()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
            ) {
                Text(
                    text = stringResource(id = R.string.families),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                AppSearchField(
                    value = query,
                    placeholder = stringResource(id = R.string.search_families_hint),
                    onValueChange = { query = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFilterChip(
                        text = stringResource(id = R.string.filter_all),
                        selected = selectedFilter == FamilyFilter.ALL,
                        onClick = { selectedFilter = FamilyFilter.ALL }
                    )
                    AppFilterChip(
                        text = stringResource(id = R.string.filter_my_families),
                        selected = selectedFilter == FamilyFilter.MINE,
                        onClick = { selectedFilter = FamilyFilter.MINE }
                    )
                }

                if (pinnedFamilies.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionLabel(text = stringResource(id = R.string.pinned))
                    Spacer(modifier = Modifier.height(8.dp))
                    FamiliesCard(
                        families = pinnedFamilies,
                        activePin = true
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                SectionLabel(text = stringResource(id = R.string.all_families))
                Spacer(modifier = Modifier.height(8.dp))

                if (allFamilies.isEmpty()) {
                    EmptyFamiliesState()
                } else {
                    FamiliesCard(
                        families = allFamilies,
                        activePin = false
                    )
                }

                Spacer(modifier = Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.secondary
    )
}

@Composable
private fun FamiliesCard(
    families: List<FamilyUiModel>,
    activePin: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column {
            families.forEachIndexed { index, family ->
                FamilyRow(
                    family = family,
                    pinTint = if (activePin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
                if (index != families.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = if (isSystemInDarkTheme()) SurfaceTintDividerDark else SurfaceTintDividerLight
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyRow(
    family: FamilyUiModel,
    pinTint: Color
) {
    val accentColor = familyAccentColor(family.accent)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = family.iconRes),
                contentDescription = family.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = family.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f)
        )

        PinIcon(
            tint = pinTint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun EmptyFamiliesState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Text(
            text = stringResource(id = R.string.no_families_found),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
        )
    }
}

@Composable
private fun familyAccentColor(accent: FamilyAccent): Color {
    val darkTheme = isSystemInDarkTheme()
    return when (accent) {
        FamilyAccent.CORAL -> if (darkTheme) FamilyAccentCoralDark else FamilyAccentCoral
        FamilyAccent.SKY -> if (darkTheme) FamilyAccentSkyDark else FamilyAccentSky
        FamilyAccent.MINT -> if (darkTheme) FamilyAccentMintDark else FamilyAccentMint
        FamilyAccent.GOLD -> if (darkTheme) FamilyAccentGoldDark else FamilyAccentGold
        FamilyAccent.LAVENDER -> if (darkTheme) FamilyAccentLavenderDark else FamilyAccentLavender
        FamilyAccent.TEAL -> if (darkTheme) FamilyAccentTealDark else FamilyAccentTeal
    }
}

@Composable
private fun PlusIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val strokeWidth = size.minDimension * 0.12f
        drawLine(
            color = tint,
            start = Offset(size.width / 2f, size.height * 0.22f),
            end = Offset(size.width / 2f, size.height * 0.78f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.22f, size.height / 2f),
            end = Offset(size.width * 0.78f, size.height / 2f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PinIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        rotate(degrees = 35f, pivot = center) {
            drawRoundRect(
                color = tint,
                topLeft = Offset(size.width * 0.20f, size.height * 0.15f),
                size = Size(size.width * 0.42f, size.height * 0.28f),
                cornerRadius = CornerRadius(size.minDimension * 0.10f, size.minDimension * 0.10f),
                style = Fill
            )

            val bodyPath = Path().apply {
                moveTo(size.width * 0.24f, size.height * 0.40f)
                lineTo(size.width * 0.58f, size.height * 0.40f)
                lineTo(size.width * 0.44f, size.height * 0.66f)
                lineTo(size.width * 0.38f, size.height * 0.66f)
                close()
            }
            drawPath(color = tint, path = bodyPath)

            drawLine(
                color = tint,
                start = Offset(size.width * 0.41f, size.height * 0.62f),
                end = Offset(size.width * 0.41f, size.height * 0.94f),
                strokeWidth = size.minDimension * 0.11f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FamiliesScreenPreview() {
    Nimons360Theme {
        FamiliesScreen()
    }
}
