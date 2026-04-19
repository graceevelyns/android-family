package com.example.nimons360.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.nimons360.R
import com.example.nimons360.data.api.dto.DiscoverFamilyResponse
import com.example.nimons360.data.api.dto.MyFamilyResponse
import com.example.nimons360.ui.components.InitialAvatar
import com.example.nimons360.ui.theme.*
import com.example.nimons360.viewmodel.HomeState
import com.example.nimons360.viewmodel.HomeViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onProfileClick: () -> Unit = {},
    onFamilyClick: (Int) -> Unit = {},
    onAddFamilyClick: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val myFamiliesState by viewModel.myFamiliesState.collectAsState()
    val discoverFamiliesState by viewModel.discoverFamiliesState.collectAsState()
    val profileState by viewModel.profileState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = Color(0xFFF6F5F8),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    },
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    actions = {
                        val profileLabel = stringResource(id = R.string.open_profile)
                        IconButton(
                            onClick = onProfileClick,
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = profileLabel
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1967D2)),
                                contentAlignment = Alignment.Center
                            ) {
                                val initial = when (val state = profileState) {
                                    is HomeState.Success -> state.data.fullName.firstOrNull()?.toString()?.uppercase() ?: ""
                                    else -> ""
                                }
                                Text(
                                    text = initial,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFFFFFBFE),
                        titleContentColor = Color.Black
                    )
                )
                HorizontalDivider(color = Color(0xFFCAC4D0), thickness = 1.dp)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                HomeSectionLabel(text = stringResource(id = R.string.my_families))
                Spacer(modifier = Modifier.height(16.dp))

                when (val state = myFamiliesState) {
                    is HomeState.Loading -> HomeLoadingState()
                    is HomeState.Success -> MyFamiliesList(
                        families = state.data,
                        onFamilyClick = onFamilyClick
                    )
                    is HomeState.Error -> HomeErrorState(message = state.message)
                }

                Spacer(modifier = Modifier.height(32.dp))
                HomeSectionLabel(text = stringResource(id = R.string.discover_families))
                Spacer(modifier = Modifier.height(16.dp))

                when (val state = discoverFamiliesState) {
                    is HomeState.Loading -> HomeLoadingState()
                    is HomeState.Success -> DiscoverFamiliesList(
                        families = state.data,
                        onFamilyClick = onFamilyClick
                    )
                    is HomeState.Error -> HomeErrorState(message = state.message)
                }

                Spacer(modifier = Modifier.height(80.dp))
            }

            FloatingActionButton(
                onClick = onAddFamilyClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(56.dp)
            ) {
                PlusIcon(
                    modifier = Modifier
                        .size(24.dp)
                        .semantics { contentDescription = "Add Family" }
                )
            }
        }
    }
}

@Composable
private fun HomeSectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.labelLarge,
        color = Color(0xFF49454F),
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
}

@Composable
private fun MyFamiliesList(
    families: List<MyFamilyResponse>,
    onFamilyClick: (Int) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        families.forEach { family ->
            item {
                MyFamilyCard(
                    family = family,
                    onClick = { onFamilyClick(family.id) }
                )
            }
        }
    }
}

@Composable
private fun MyFamilyCard(
    family: MyFamilyResponse,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(170.dp)
            .clickable(
                onClick = onClick,
                onClickLabel = "View ${family.name} details"
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBFE)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(getFamilyAccentColor(family.id)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = family.iconUrl.toFamilyIconRes(family.id)),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = family.name,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                maxLines = 1,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.members_count, family.members.size),
                fontSize = 15.sp,
                color = Color(0xFF49454F)
            )
            Spacer(modifier = Modifier.height(16.dp))
            MemberAvatars(members = family.members.map { it.fullName })
        }
    }
}

@Composable
private fun DiscoverFamiliesList(
    families: List<DiscoverFamilyResponse>,
    onFamilyClick: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBFE)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            families.take(5).forEachIndexed { index, family ->
                DiscoverFamilyItem(
                    family = family,
                    onClick = { onFamilyClick(family.id) }
                )
                if (index < families.size - 1 && index < 4) {
                    HorizontalDivider(color = Color(0xFFF0ECF4), thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun DiscoverFamilyItem(
    family: DiscoverFamilyResponse,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                onClick = onClick,
                onClickLabel = "View ${family.name} details"
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(getFamilyAccentColor(family.id)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = family.iconUrl.toFamilyIconRes(family.id)),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = family.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color.Black
            )
        }

        MemberAvatars(members = family.members.map { it.fullName }, maxVisible = 3)

        Spacer(modifier = Modifier.width(16.dp))

        Button(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE3EEFF),
                contentColor = Color(0xFF1565C0)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .height(48.dp)
                .semantics {
                    contentDescription = "Join ${family.name} family"
                }
        ) {
            Text(text = stringResource(id = R.string.join), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HomeLoadingState() {
    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color(0xFF1967D2))
    }
}

@Composable
private fun HomeErrorState(message: String) {
    Text(text = message, modifier = Modifier.padding(24.dp), color = MaterialTheme.colorScheme.error)
}

@Composable
fun MemberAvatars(members: List<String>, maxVisible: Int = 3) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Family members: ${members.joinToString(", ")}"
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val visibleMembers = members.take(maxVisible)
        visibleMembers.forEachIndexed { index, name ->
            InitialAvatar(
                name = name,
                index = index,
                sizeDp = 26,
                textSize = 11.sp,
                contentDescription = null
            )
            if (index < visibleMembers.size - 1 || (members.size > maxVisible)) {
                Spacer(modifier = Modifier.width(4.dp))
            }
        }
        if (members.size > maxVisible) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEEEEEE)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+${members.size - maxVisible}",
                    fontSize = 11.sp,
                    color = Color(0xFF49454F),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PlusIcon(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.12f
        drawLine(color = tint, start = Offset(size.width / 2f, size.height * 0.22f), end = Offset(size.width / 2f, size.height * 0.78f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(color = tint, start = Offset(size.width * 0.22f, size.height / 2f), end = Offset(size.width * 0.78f, size.height / 2f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
}

@Composable
private fun getFamilyAccentColor(id: Int): Color {
    val darkTheme = isSystemInDarkTheme()
    val accents = if (darkTheme) {
        listOf(
            FamilyAccentCoralDark,
            FamilyAccentSkyDark,
            FamilyAccentMintDark,
            FamilyAccentGoldDark,
            FamilyAccentLavenderDark,
            FamilyAccentTealDark
        )
    } else {
        listOf(
            FamilyAccentCoral,
            FamilyAccentSky,
            FamilyAccentMint,
            FamilyAccentGold,
            FamilyAccentLavender,
            FamilyAccentTeal
        )
    }
    return accents[id % accents.size]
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