package com.example.nimons360.ui.families

import android.widget.Toast
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nimons360.R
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
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.ui.theme.SurfaceTintDividerDark
import com.example.nimons360.ui.theme.SurfaceTintDividerLight
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class FamilyDetailMemberUiModel(
    val name: String,
    val email: String,
    val accentColor: Color,
    val isCurrentUser: Boolean = false
)

private data class FamilyDetailUiModel(
    val id: Int,
    val name: String,
    @DrawableRes val iconRes: Int,
    val createdAt: String,
    val familyCode: String,
    val isMember: Boolean,
    val members: List<FamilyDetailMemberUiModel>
)

private val detailFamilyDemoData = listOf(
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

@Composable
fun FamilyDetailScreen(familyId: Int) {
    val family = remember(familyId) { detailFamilyDemoData.firstOrNull { it.id == familyId } ?: detailFamilyDemoData.first() }
    var isMember by rememberSaveable(familyId) { mutableStateOf(family.isMember) }
    var showJoinDialog by rememberSaveable(familyId) { mutableStateOf(false) }
    var showLeaveDialog by rememberSaveable(familyId) { mutableStateOf(false) }
    var joinCode by rememberSaveable(familyId) { mutableStateOf("") }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    if (showJoinDialog) {
        JoinFamilyDialog(
            familyCode = joinCode,
            onCodeChange = { joinCode = it.uppercase(Locale.ENGLISH) },
            onDismiss = {
                showJoinDialog = false
                joinCode = ""
            },
            onJoinClick = {
                if (joinCode.trim() == family.familyCode) {
                    isMember = true
                    showJoinDialog = false
                    joinCode = ""
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.invalid_family_code),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showLeaveDialog) {
        LeaveFamilyDialog(
            familyName = family.name,
            onDismiss = { showLeaveDialog = false },
            onLeaveClick = {
                isMember = false
                showLeaveDialog = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        FamilyDetailHeader(
            name = family.name,
            iconRes = family.iconRes,
            memberCount = family.members.size,
            createdAt = family.createdAt,
            isMember = isMember
        )

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (isMember) {
                FamilyCodeCard(
                    familyCode = family.familyCode,
                    onCopyClick = {
                        clipboardManager.setText(AnnotatedString(family.familyCode))
                        Toast.makeText(
                            context,
                            context.getString(R.string.family_code_copied),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                SectionTitle(text = stringResource(id = R.string.members))
                Spacer(modifier = Modifier.height(8.dp))
                MembersCard(members = family.members)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(id = R.string.leave_family),
                    color = Color(0xFFD64646),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLeaveDialog = true }
                        .padding(vertical = 10.dp)
                        .wrapContentWidth(Alignment.CenterHorizontally)
                )
            } else {
                SectionTitle(text = stringResource(id = R.string.members))
                Spacer(modifier = Modifier.height(8.dp))
                LockedMembersCard(memberCount = family.members.size)
                Spacer(modifier = Modifier.height(12.dp))
                MemberLockNotice()
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { showJoinDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.join_family),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(id = R.string.join_family_hint),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun JoinFamilyDialog(
    familyCode: String,
    onCodeChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onJoinClick: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_groups_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(id = R.string.join_family_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(id = R.string.join_family_dialog_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = familyCode,
                    onValueChange = onCodeChange,
                    singleLine = true,
                    label = {
                        Text(
                            text = stringResource(id = R.string.family_code_input_label),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    placeholder = { Text(text = "MFA287") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.ask_family_code_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.cancel),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    Button(
                        onClick = onJoinClick,
                        enabled = familyCode.isNotBlank(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.width(98.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.join_family),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaveFamilyDialog(
    familyName: String,
    onDismiss: () -> Unit,
    onLeaveClick: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = FamilyAccentCoral.copy(alpha = 0.42f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_groups_24),
                            contentDescription = null,
                            tint = Color(0xFFB8322A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(id = R.string.leave_family_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(id = R.string.leave_family_dialog_message, familyName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(id = R.string.cancel),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    Button(
                        onClick = onLeaveClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC73229),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.width(98.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.leave_family),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyDetailHeader(
    name: String,
    @DrawableRes iconRes: Int,
    memberCount: Int,
    createdAt: String,
    isMember: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(23.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$memberCount members · ${formatCreatedLabel(createdAt)}",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                )
                if (!isMember) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_info_circle_24),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.not_a_member),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyCodeCard(
    familyCode: String,
    onCopyClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isSystemInDarkTheme()) 0.28f else 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.family_code),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = familyCode,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(id = R.string.share_family_code_hint),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                onClick = onCopyClick,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_copy_24),
                        contentDescription = stringResource(id = R.string.copy_family_code),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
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
private fun MembersCard(members: List<FamilyDetailMemberUiModel>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            members.forEachIndexed { index, member ->
                MemberRow(member = member)
                if (index != members.lastIndex) {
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
private fun MemberRow(member: FamilyDetailMemberUiModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(member.accentColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.name.firstOrNull()?.uppercase() ?: "",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = member.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = member.email,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (member.isCurrentUser) {
            Surface(
                color = FamilyAccentGold,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.you),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun LockedMembersCard(memberCount: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            repeat(memberCount.coerceAtMost(4)) { index ->
                LockedMemberRow(index = index)
                if (index != memberCount.coerceAtMost(4) - 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun LockedMemberRow(index: Int) {
    val avatarColors = if (isSystemInDarkTheme()) {
        listOf(FamilyAccentSkyDark, FamilyAccentCoralDark, FamilyAccentMintDark, FamilyAccentGoldDark)
    } else {
        listOf(FamilyAccentSky, FamilyAccentCoral, FamilyAccentMint, FamilyAccentGold)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(avatarColors[index % avatarColors.size]),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.32f))
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

@Composable
private fun MemberLockNotice() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isSystemInDarkTheme()) FamilyAccentGoldDark else FamilyAccentGold
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_info_circle_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(id = R.string.member_details_locked),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

private fun formatCreatedLabel(createdAt: String): String {
    return try {
        val date = OffsetDateTime.parse(createdAt)
        val formatter = DateTimeFormatter.ofPattern("'Created' MMM yyyy", Locale.ENGLISH)
        date.format(formatter)
    } catch (_: Exception) {
        "Created Mar 2024"
    }
}

@Preview(showBackground = true)
@Composable
private fun FamilyDetailMemberPreview() {
    Nimons360Theme {
        FamilyDetailScreen(familyId = 1)
    }
}

@Preview(showBackground = true)
@Composable
private fun FamilyDetailNonMemberPreview() {
    Nimons360Theme {
        FamilyDetailScreen(familyId = 4)
    }
}
