package com.example.nimons360.ui.families

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.nimons360.R
import com.example.nimons360.ui.families.components.FamilyCodeCard
import com.example.nimons360.ui.families.components.FamilyDetailHeader
import com.example.nimons360.ui.families.components.JoinFamilyDialog
import com.example.nimons360.ui.families.components.LeaveFamilyDialog
import com.example.nimons360.ui.families.components.LockedMembersCard
import com.example.nimons360.ui.families.components.MemberLockNotice
import com.example.nimons360.ui.families.components.MembersCard
import com.example.nimons360.ui.families.components.SectionTitle
import com.example.nimons360.ui.families.components.SendFamilyMessageBottomSheet
import com.example.nimons360.ui.theme.Nimons360Theme
import com.example.nimons360.viewmodel.FamilyDetailScreenState
import com.example.nimons360.viewmodel.FamilyDetailViewModel
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

@Composable
fun FamilyDetailScreen(
    familyId: Int,
    initialFamilyCode: String? = null,
    onBackClick: () -> Unit,
    viewModel: FamilyDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    var showJoinDialog by rememberSaveable(familyId) { mutableStateOf(false) }
    var showLeaveDialog by rememberSaveable(familyId) { mutableStateOf(false) }
    var joinCode by rememberSaveable(familyId) { mutableStateOf(initialFamilyCode.orEmpty()) }
    var showSendMessageSheet by rememberSaveable(familyId) { mutableStateOf(false) }
    var notificationMessage by rememberSaveable(familyId) { mutableStateOf("") }

    LaunchedEffect(familyId) {
        viewModel.loadFamilyDetail(familyId = familyId)
    }

    LaunchedEffect(familyId, initialFamilyCode) {
        if (!initialFamilyCode.isNullOrBlank()) {
            joinCode = initialFamilyCode.uppercase(Locale.ENGLISH)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.familyNotificationSent.collectLatest {
            showSendMessageSheet = false
            notificationMessage = ""
        }
    }

    LaunchedEffect(uiState.family?.isMember) {
        when (uiState.family?.isMember) {
            true -> {
                showJoinDialog = false
                joinCode = ""
            }
            false -> showLeaveDialog = false
            null -> Unit
        }
    }

    val family = uiState.family

    if (family != null && showJoinDialog) {
        JoinFamilyDialog(
            familyCode = joinCode,
            isSubmitting = uiState.isActionLoading,
            onCodeChange = { joinCode = it.uppercase(Locale.ENGLISH) },
            onDismiss = {
                showJoinDialog = false
                joinCode = ""
            },
            onJoinClick = {
                viewModel.joinFamily(joinCode.trim())
            }
        )
    }

    if (family != null && showLeaveDialog) {
        LeaveFamilyDialog(
            familyName = family.name,
            isSubmitting = uiState.isActionLoading,
            onDismiss = { showLeaveDialog = false },
            onLeaveClick = {
                viewModel.leaveFamily()
            }
        )
    }

    if (family != null && showSendMessageSheet) {
        SendFamilyMessageBottomSheet(
            message = notificationMessage,
            isSubmitting = uiState.isActionLoading,
            onMessageChange = { notificationMessage = it },
            onDismiss = {
                showSendMessageSheet = false
                notificationMessage = ""
            },
            onSendClick = {
                viewModel.sendFamilyNotification(notificationMessage)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(id = R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = family?.name ?: "",
                modifier = Modifier.semantics {
                    contentDescription = "Family name: ${family?.name ?: ""}"
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when {
            uiState.isLoading -> FamilyDetailLoadingState(modifier = Modifier.weight(1f))
            family != null -> FamilyDetailContent(
                modifier = Modifier.weight(1f),
                family = family,
                isActionLoading = uiState.isActionLoading,
                onCopyFamilyCode = {
                    clipboardManager.setText(AnnotatedString(family.familyCode))
                    Toast.makeText(
                        context,
                        context.getString(R.string.family_code_copied),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onShareFamilyLink = {
                    shareFamilyLink(context, family)
                },
                onJoinFamilyClick = { showJoinDialog = true },
                onLeaveFamilyClick = { showLeaveDialog = true },
                onSendMessageClick = { showSendMessageSheet = true }
            )
            else -> FamilyDetailErrorState(
                modifier = Modifier.weight(1f),
                uiState = uiState,
                onRetryClick = { viewModel.loadFamilyDetail(familyId = familyId, forceRefresh = true) }
            )
        }
    }
}

@Composable
private fun FamilyDetailContent(
    family: FamilyDetailUiModel,
    isActionLoading: Boolean,
    onCopyFamilyCode: () -> Unit,
    onShareFamilyLink: () -> Unit,
    onJoinFamilyClick: () -> Unit,
    onLeaveFamilyClick: () -> Unit,
    onSendMessageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        FamilyDetailHeader(
            name = family.name,
            iconRes = family.iconRes,
            memberCount = family.members.size,
            createdAt = family.createdAt,
            isMember = family.isMember
        )

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (family.isMember) {
                if (family.familyCode.isNotBlank()) {
                    FamilyCodeCard(
                        familyCode = family.familyCode,
                        onCopyClick = onCopyFamilyCode
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                SectionTitle(text = stringResource(id = R.string.members))
                Spacer(modifier = Modifier.height(8.dp))
                MembersCard(members = family.members)
                Spacer(modifier = Modifier.height(18.dp))

                if (family.familyCode.isNotBlank()) {
                    SectionTitle(text = stringResource(id = R.string.actions))
                    Spacer(modifier = Modifier.height(8.dp))
                    ShareFamilyLinkAction(
                        enabled = !isActionLoading,
                        onClick = onShareFamilyLink
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }

                SectionTitle(text = stringResource(id = R.string.actions))
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isActionLoading, onClick = onSendMessageClick),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFFE3EEFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "💬",
                                fontSize = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = R.string.send_message),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(id = R.string.leave_family),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isActionLoading, onClick = onLeaveFamilyClick)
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
                    onClick = onJoinFamilyClick,
                    enabled = !isActionLoading,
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
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ShareFamilyLinkAction(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFE8F5E9),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share_24),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = stringResource(id = R.string.share_family_link),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

private fun shareFamilyLink(
    context: android.content.Context,
    family: FamilyDetailUiModel
) {
    val deepLink = Uri.Builder()
        .scheme("nimons360")
        .authority("family")
        .appendPath(family.id.toString())
        .appendQueryParameter("code", family.familyCode)
        .build()
        .toString()

    val message = context.getString(R.string.share_family_link_message, family.name, deepLink)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }

    context.startActivity(
        Intent.createChooser(
            shareIntent,
            context.getString(R.string.share_family_link)
        )
    )
}

@Composable
private fun FamilyDetailLoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(id = R.string.family_detail_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun FamilyDetailErrorState(
    uiState: FamilyDetailScreenState,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.family_detail_error_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.errorMessage ?: stringResource(id = R.string.family_detail_unknown_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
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

@Preview(showBackground = true)
@Composable
private fun FamilyDetailMemberPreview() {
    Nimons360Theme {
        FamilyDetailContent(
            family = detailFamilyDemoData.first(),
            isActionLoading = false,
            onCopyFamilyCode = {},
            onShareFamilyLink = {},
            onJoinFamilyClick = {},
            onLeaveFamilyClick = {},
            onSendMessageClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FamilyDetailNonMemberPreview() {
    Nimons360Theme {
        FamilyDetailContent(
            family = detailFamilyDemoData.first { !it.isMember },
            isActionLoading = false,
            onCopyFamilyCode = {},
            onShareFamilyLink = {},
            onJoinFamilyClick = {},
            onLeaveFamilyClick = {},
            onSendMessageClick = {}
        )
    }
}
