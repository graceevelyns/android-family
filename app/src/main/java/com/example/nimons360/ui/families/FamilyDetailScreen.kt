package com.example.nimons360.ui.families

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.nimons360.R
import com.example.nimons360.ui.families.components.FamilyCodeCard
import com.example.nimons360.ui.families.components.FamilyDetailHeader
import com.example.nimons360.ui.families.components.JoinFamilyDialog
import com.example.nimons360.ui.families.components.LeaveFamilyDialog
import com.example.nimons360.ui.families.components.LockedMembersCard
import com.example.nimons360.ui.families.components.MemberLockNotice
import com.example.nimons360.ui.families.components.MembersCard
import com.example.nimons360.ui.families.components.SectionTitle
import com.example.nimons360.ui.theme.Nimons360Theme
import java.util.Locale

@Composable
fun FamilyDetailScreen(familyId: Int) {
    val family = remember(familyId) {
        detailFamilyDemoData.firstOrNull { it.id == familyId } ?: detailFamilyDemoData.first()
    }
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
                    color = MaterialTheme.colorScheme.error,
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
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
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
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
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
