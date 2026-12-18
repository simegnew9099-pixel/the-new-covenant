package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SereneCard

@Composable
fun AccessGateScreen(
    errorKey: String?,
    onClearError: () -> Unit,
    onRegisterWithInvite: (String, String, String) -> Unit,
    onSignInByEmail: (String) -> Unit,
    onEnterDemoAs: (UserRole) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Register, 1 = Sign In
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    val errorMessage = when (errorKey) {
        "ALL_FIELDS_REQUIRED" -> strings.errorAllFields
        "INVALID_CODE" -> strings.errorInvalidCode
        "CODE_EXHAUSTED" -> strings.errorCodeExhausted
        "EMAIL_EXISTS" -> strings.errorEmailExists
        "USER_NOT_FOUND" -> strings.errorUserNotFound
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Serene Sanctuary Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sanctuary_banner_1797577149926),
                    contentDescription = strings.gateHeadline,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC152844))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = strings.gateHeadline,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.gateSubheadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEBE6DA)
                    )
                }
            }

            // Invite-Only Registration / Sign In Card
            SereneCard {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0; onClearError() },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_register_invite")
                    ) {
                        Text(strings.tabRegisterWithInvite, maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1; onClearError() },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_sign_in")
                    ) {
                        Text(strings.tabSignIn, maxLines = 1)
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; onClearError() },
                        label = { Text(strings.fullNameLabel) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; onClearError() },
                    label = { Text(strings.emailLabel) },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                )

                if (selectedTab == 0) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it.uppercase(); onClearError() },
                        label = { Text(strings.inviteCodeLabel) },
                        supportingText = { Text(strings.inviteCodeHint) },
                        leadingIcon = { Icon(Icons.Outlined.VpnKey, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invite_code_input")
                    )
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (selectedTab == 0) onRegisterWithInvite(fullName, email, inviteCode)
                        else onSignInByEmail(email)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("auth_submit_button")
                ) {
                    Text(if (selectedTab == 0) strings.registerSubmitBtn else strings.signInBtn)
                }
            }

            // Immediate Testing Demo Role Access
            SereneCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = strings.quickDemoSection,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onEnterDemoAs(UserRole.ADMIN) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("demo_admin_button")
                    ) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.enterAsAdminDemo, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onEnterDemoAs(UserRole.STUDENT) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("demo_student_button")
                    ) {
                        Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.enterAsStudentDemo, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun PendingApprovalScreen(
    user: UserEntity,
    onSignOut: () -> Unit,
    onDemoApproveNow: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isRejected = user.approvalStatus == ApprovalStatus.REJECTED.name

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SereneCard(modifier = Modifier.widthIn(max = 480.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = if (isRejected) Icons.Outlined.Block else Icons.Outlined.HourglassTop,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = if (isRejected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = if (isRejected) strings.rejectedTitle else strings.pendingTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${user.fullName} (${user.email})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isRejected) strings.rejectedMessage else strings.pendingMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                if (!isRejected) {
                    FilledTonalButton(
                        onClick = onDemoApproveNow,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("demo_switch_admin_from_pending")
                    ) {
                        Text(strings.enterAsAdminDemo)
                    }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pending_back_to_gate")
                ) {
                    Text(strings.backToGate)
                }
            }
        }
    }
}
