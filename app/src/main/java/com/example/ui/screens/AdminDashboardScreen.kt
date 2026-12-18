package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SereneCard

@Composable
fun AdminDashboardScreen(
    users: List<UserEntity>,
    inviteCodes: List<InviteCodeEntity>,
    attempts: List<ExamAttemptEntity>,
    onCreateInviteCode: (String, Int) -> Unit,
    onRevokeInviteCode: (String, Boolean) -> Unit,
    onApproveUser: (String) -> Unit,
    onRejectUser: (String) -> Unit,
    onClearFlaggedAttempt: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var labelInput by remember { mutableStateOf("") }
    var maxUsesInput by remember { mutableStateOf("1") }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    val pendingUsers = remember(users) { users.filter { it.approvalStatus == ApprovalStatus.PENDING.name } }
    val approvedUsers = remember(users) { users.filter { it.approvalStatus == ApprovalStatus.APPROVED.name } }
    val flaggedAttempts = remember(attempts) { attempts.filter { it.status == AttemptStatus.BLOCKED_VIOLATION.name } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = strings.adminTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        // 1. Flagged Proctoring Violations
        item {
            Text(
                text = "${strings.flaggedAttemptsTitle} (${flaggedAttempts.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (flaggedAttempts.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
            )
        }

        if (flaggedAttempts.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Outlined.VerifiedUser, message = strings.noFlaggedAttempts)
            }
        } else {
            items(flaggedAttempts, key = { "flag_${it.id}" }) { att ->
                SereneCard(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)) {
                    Text(
                        text = att.studentName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (lang == AppLanguage.AM) att.examTitleAm else att.examTitleEn,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${strings.statusBlocked}: ${att.violationReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onClearFlaggedAttempt(att.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.clearFlagBtn)
                    }
                }
            }
        }

        // 2. Pending Approval Queue
        item {
            Text(
                text = "${strings.approvalQueueTitle} (${pendingUsers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (pendingUsers.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Outlined.HowToReg, message = strings.noPendingApprovals)
            }
        } else {
            items(pendingUsers, key = { "pend_${it.id}" }) { user ->
                SereneCard {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${user.email} · ${user.invitedByCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onApproveUser(user.id) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("approve_user_${user.id}")
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.approveBtn)
                        }
                        OutlinedButton(
                            onClick = { onRejectUser(user.id) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reject_user_${user.id}")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.rejectBtn)
                        }
                    }
                }
            }
        }

        // 3. Invite Code Generator
        item {
            SereneCard {
                Text(
                    text = strings.inviteGeneratorTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text(strings.inviteLabelHint) },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = maxUsesInput,
                        onValueChange = { maxUsesInput = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.maxUsesLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onCreateInviteCode(labelInput, maxUsesInput.toIntOrNull() ?: 1)
                        labelInput = ""
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_invite_btn")
                ) {
                    Icon(Icons.Outlined.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.generateCodeBtn)
                }
                if (copiedMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = copiedMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        items(inviteCodes, key = { it.id }) { invite ->
            SereneCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = invite.code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (invite.isRevoked) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${invite.label} · ${invite.usedCount}/${invite.maxUses} ${strings.usesRemaining}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (invite.isRevoked) {
                            Text(
                                text = strings.revokedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Invite Code", invite.code))
                                copiedMessage = "${strings.copiedNotice}: ${invite.code}"
                            }
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copyCode)
                        }
                        IconButton(onClick = { onRevokeInviteCode(invite.id, !invite.isRevoked) }) {
                            Icon(
                                imageVector = if (invite.isRevoked) Icons.Outlined.Restore else Icons.Outlined.Block,
                                contentDescription = strings.revokeCode
                            )
                        }
                    }
                }
            }
        }

        // 4. Approved Members Summary
        item {
            Text(
                text = "${strings.approvedMembersTitle} (${approvedUsers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(approvedUsers, key = { "mem_${it.id}" }) { member ->
            SereneCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(member.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(if (member.role == UserRole.ADMIN.name) strings.roleAdmin else strings.roleStudent)
                        }
                    )
                }
            }
        }
    }
}
