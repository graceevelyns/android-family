package com.example.nimons360.ui.families

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.nimons360.R
import com.example.nimons360.data.model.FamilyListItem
import com.example.nimons360.ui.components.AppFilterChip
import com.example.nimons360.ui.components.AppSearchField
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
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.ui.theme.SurfaceTintDividerDark
import com.example.nimons360.ui.theme.SurfaceTintDividerLight
import com.example.nimons360.viewmodel.FamiliesScreenState
import com.example.nimons360.viewmodel.FamiliesViewModel
import java.util.Locale

internal enum class FamilyFilter {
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
    val id: Int,
    val name: String,
    @DrawableRes val iconRes: Int,
    val accent: FamilyAccent,
    val isPinned: Boolean,
    val isMine: Boolean
)

@Composable
fun FamiliesScreen(
    onFamilyClick: (Int) -> Unit = {},
    onAddFamilyClick: () -> Unit = {},
    viewModel: FamiliesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        viewModel.loadFamilies()
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadFamilies(forceRefresh = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    FamiliesContent(
        uiState = uiState,
        onRetryClick = { viewModel.loadFamilies(forceRefresh = true) },
        onPinClick = viewModel::togglePinned,
        onFamilyClick = onFamilyClick,
        onAddFamilyClick = onAddFamilyClick
    )
}

@Composable
private fun FamiliesContent(
    uiState: FamiliesScreenState,
    onRetryClick: () -> Unit,
    onPinClick: (Int) -> Unit,
    onFamilyClick: (Int) -> Unit,
    onAddFamilyClick: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(FamilyFilter.ALL) }

    val families = uiState.allFamilies.map { family ->
        family.toUiModel(
            isMine = family.id in uiState.myFamilyIds,
            isPinned = family.id in uiState.pinnedFamilyIds
        )
    }

    val searchResults = families.filter { family ->
        query.isBlank() || family.name.contains(query, ignoreCase = true)
    }
    val visibleFamilies = when (selectedFilter) {
        FamilyFilter.ALL -> searchResults
        FamilyFilter.MINE -> searchResults.filter { it.isMine }
    }
    val pinnedFamilies = visibleFamilies.filter { it.isPinned }
    val allFamilies = visibleFamilies.filterNot { it.isPinned }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            uiState.isLoading && uiState.allFamilies.isEmpty() -> FamiliesLoadingState()
            uiState.errorMessage != null && uiState.allFamilies.isEmpty() -> FamiliesErrorState(
                message = uiState.errorMessage,
                onRetryClick = onRetryClick
            )
            else -> {
                Column(
                    modifier = Modifier.fillMaxSize()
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
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .semantics { 
                                    contentDescription = "Families screen title"
                                }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 10.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        item {
                            AppSearchField(
                                value = query,
                                placeholder = stringResource(id = R.string.search_families_hint),
                                onValueChange = { query = it }
                            )
                        }

                        item {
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
                        }

                        if (pinnedFamilies.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                                SectionLabel(text = stringResource(id = R.string.pinned))
                                Spacer(modifier = Modifier.height(8.dp))
                                FamiliesCard(
                                    families = pinnedFamilies,
                                    onPinClick = onPinClick,
                                    onFamilyClick = onFamilyClick
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(14.dp))
                            SectionLabel(text = stringResource(id = R.string.all_families))
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        item {
                            when {
                                allFamilies.isNotEmpty() -> FamiliesCard(
                                    families = allFamilies,
                                    onPinClick = onPinClick,
                                    onFamilyClick = onFamilyClick
                                )
                                visibleFamilies.isEmpty() -> EmptyFamiliesState()
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddFamilyClick,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(15.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp)
                .size(56.dp)
                .semantics { 
                    contentDescription = "Add new family"
                }
        ) {
            PlusIcon(modifier = Modifier.size(24.dp))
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
    onPinClick: (Int) -> Unit,
    onFamilyClick: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.dp
    ) {
        Column {
            families.forEachIndexed { index, family ->
                FamilyRow(
                    family = family,
                    onPinClick = { onPinClick(family.id) },
                    onClick = { onFamilyClick(family.id) }
                )
                if (index != families.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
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
    onPinClick: () -> Unit,
    onClick: () -> Unit
) {
    val accentColor = familyAccentColor(family.accent)
    val pinIconRes = if (family.isPinned) R.drawable.ic_pin_angle_fill else R.drawable.ic_pin_angle
    val pinTint = if (family.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val pinActionLabel = if (family.isPinned) "Unpin ${family.name}" else "Pin ${family.name}"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
                onClickLabel = "View ${family.name} details"
            )
            .padding(horizontal = 16.dp, vertical = 23.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accentColor),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = family.iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = family.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp
            ),
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .size(40.dp)
                .clickable(
                    onClick = onPinClick,
                    onClickLabel = pinActionLabel
                )
                .semantics { 
                    contentDescription = pinActionLabel
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = pinIconRes),
                contentDescription = null,
                tint = pinTint,
                modifier = Modifier
                    .size(20.dp)
            )
        }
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
private fun FamiliesLoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(id = R.string.families_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun FamiliesErrorState(
    message: String,
    onRetryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.families_error_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetryClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(text = stringResource(id = R.string.retry))
            }
        }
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
    Canvas(modifier = modifier) {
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

private fun FamilyListItem.toUiModel(
    isMine: Boolean,
    isPinned: Boolean
): FamilyUiModel {
    return FamilyUiModel(
        id = id,
        name = name,
        iconRes = iconUrl.toFamilyIconRes(fallbackId = id),
        accent = FamilyAccent.entries[id % FamilyAccent.entries.size],
        isPinned = isPinned,
        isMine = isMine
    )
}

@DrawableRes
private fun String.toFamilyIconRes(fallbackId: Int): Int {
    return when (substringAfterLast('/').lowercase(Locale.ENGLISH)) {
        "family_icon_1.png" -> R.drawable.family_icon_1
        "family_icon_2.png" -> R.drawable.family_icon_2
        "family_icon_3.png" -> R.drawable.family_icon_3
        "family_icon_4.png" -> R.drawable.family_icon_4
        "family_icon_5.png" -> R.drawable.family_icon_5
        "family_icon_6.png" -> R.drawable.family_icon_6
        "family_icon_7.png" -> R.drawable.family_icon_7
        "family_icon_8.png" -> R.drawable.family_icon_8
        else -> fallbackFamilyIconRes(fallbackId)
    }
}

@DrawableRes
private fun fallbackFamilyIconRes(fallbackId: Int): Int {
    return when ((fallbackId % 8).let { if (it == 0) 8 else it }) {
        1 -> R.drawable.family_icon_1
        2 -> R.drawable.family_icon_2
        3 -> R.drawable.family_icon_3
        4 -> R.drawable.family_icon_4
        5 -> R.drawable.family_icon_5
        6 -> R.drawable.family_icon_6
        7 -> R.drawable.family_icon_7
        else -> R.drawable.family_icon_8
    }
}

@Preview(showBackground = true)
@Composable
private fun FamiliesScreenPreview() {
    Nimons360Theme {
        FamiliesContent(
            uiState = FamiliesScreenState(
                isLoading = false,
                allFamilies = listOf(
                    FamilyListItem(1, "Maulana Family", "https://mad.labpro.hmif.dev/assets/family_icon_1.png"),
                    FamilyListItem(2, "Study Group", "https://mad.labpro.hmif.dev/assets/family_icon_2.png"),
                    FamilyListItem(3, "Camping Trip", "https://mad.labpro.hmif.dev/assets/family_icon_3.png"),
                    FamilyListItem(4, "Neighborhood Watch", "https://mad.labpro.hmif.dev/assets/family_icon_4.png"),
                    FamilyListItem(5, "ITB 2022 Batch", "https://mad.labpro.hmif.dev/assets/family_icon_5.png")
                ),
                myFamilyIds = setOf(1, 2, 3, 5),
                pinnedFamilyIds = setOf(1, 2)
            ),
            onRetryClick = {},
            onPinClick = {},
            onFamilyClick = {},
            onAddFamilyClick = {}
        )
    }
}
