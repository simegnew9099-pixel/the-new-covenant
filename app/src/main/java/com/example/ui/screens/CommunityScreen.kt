package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun CommunityScreen(
    currentUser: UserEntity,
    isAdminView: Boolean,
    topics: List<TopicEntity>,
    chatMessages: List<ChatMessageEntity>,
    liveParticipants: List<LiveParticipantEntity>,
    liveQaMessages: List<LiveQaMessageEntity>,
    prayerRequests: List<PrayerRequestEntity>,
    onSendChatMessage: (String, String) -> Unit,
    onTogglePinChat: (String, Boolean) -> Unit,
    onDeleteChat: (String) -> Unit,
    onJoinLiveRoom: () -> Unit,
    onLeaveLiveRoom: () -> Unit,
    onSetParticipantMuted: (String, Boolean) -> Unit,
    onMuteAllStudents: () -> Unit,
    onSetHandRaised: (String, Boolean) -> Unit,
    onPromoteSpeaker: (String, Boolean) -> Unit,
    onPostLiveQa: (String, Boolean) -> Unit,
    onAnswerLiveQa: (String, String) -> Unit,
    onPostPrayer: (String, Boolean) -> Unit,
    onPrayForRequest: (String) -> Unit,
    onMarkPrayerAnswered: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Live Voice, 1=Chat, 2=Prayer Wall

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text(strings.liveRoomTab, maxLines = 1) },
                modifier = Modifier.testTag("community_tab_live")
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text(strings.chatRoomTab, maxLines = 1) },
                modifier = Modifier.testTag("community_tab_chat")
            )
            Tab(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                text = { Text(strings.prayerWallTab, maxLines = 1) },
                modifier = Modifier.testTag("community_tab_prayer")
            )
        }

        when (selectedSubTab) {
            0 -> LiveVoiceRoomSection(
                currentUser = currentUser,
                isAdminView = isAdminView,
                participants = liveParticipants,
                qaMessages = liveQaMessages,
                onJoinRoom = onJoinLiveRoom,
                onLeaveRoom = onLeaveLiveRoom,
                onSetMuted = onSetParticipantMuted,
                onMuteAllStudents = onMuteAllStudents,
                onSetHandRaised = onSetHandRaised,
                onPromoteSpeaker = onPromoteSpeaker,
                onPostQa = onPostLiveQa,
                onAnswerQa = onAnswerLiveQa
            )

            1 -> FellowshipChatSection(
                isAdminView = isAdminView,
                topics = topics,
                messages = chatMessages,
                onSendMessage = onSendChatMessage,
                onTogglePin = onTogglePinChat,
                onDelete = onDeleteChat
            )

            2 -> PrayerWallSection(
                prayers = prayerRequests,
                onPostPrayer = onPostPrayer,
                onPray = onPrayForRequest,
                onMarkAnswered = onMarkPrayerAnswered
            )
        }
    }
}

@Composable
private fun FellowshipChatSection(
    isAdminView: Boolean,
    topics: List<TopicEntity>,
    messages: List<ChatMessageEntity>,
    onSendMessage: (String, String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var selectedChannel by remember { mutableStateOf("general") }
    var draft by remember { mutableStateOf("") }

    val channelMessages = remember(messages, selectedChannel) {
        messages.filter { it.channelId == selectedChannel }
            .sortedWith(compareByDescending<ChatMessageEntity> { it.isPinned }.thenBy { it.createdAt })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Channel chips (General + Topic Threads)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedChannel == "general",
                onClick = { selectedChannel = "general" },
                label = { Text(strings.channelGeneral) }
            )
            topics.forEach { topic ->
                FilterChip(
                    selected = selectedChannel == topic.id,
                    onClick = { selectedChannel = topic.id },
                    label = { Text(if (lang == AppLanguage.AM) topic.titleAm else topic.titleEn) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (channelMessages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Forum,
                        message = strings.postMessageHint
                    )
                }
            } else {
                items(channelMessages, key = { it.id }) { msg ->
                    SereneCard(
                        containerColor = if (msg.isPinned) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (msg.senderRole == UserRole.ADMIN.name) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.isPinned) {
                                    Icon(
                                        imageVector = Icons.Outlined.PushPin,
                                        contentDescription = strings.pinMessage,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            if (isAdminView) {
                                Row {
                                    IconButton(onClick = { onTogglePin(msg.id, !msg.isPinned) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = strings.pinMessage,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDelete(msg.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = strings.deleteLabel,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(text = msg.messageText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(strings.postMessageHint) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("fellowship_chat_input")
            )
            FilledIconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(selectedChannel, draft)
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("fellowship_chat_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = strings.postMessageHint)
            }
        }
    }
}

@Composable
private fun PrayerWallSection(
    prayers: List<PrayerRequestEntity>,
    onPostPrayer: (String, Boolean) -> Unit,
    onPray: (String) -> Unit,
    onMarkAnswered: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var draft by remember { mutableStateOf("") }
    var anonymous by remember { mutableStateOf(false) }
    var answeringId by remember { mutableStateOf<String?>(null) }
    var praiseInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SereneCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                Text(
                    text = strings.prayerWallTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(strings.prayerInputHint) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("prayer_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
                        Text(strings.postAnonymously, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onPostPrayer(draft, anonymous)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("share_prayer_button")
                    ) {
                        Text(strings.sharePrayerBtn)
                    }
                }
            }
        }

        items(prayers, key = { it.id }) { prayer ->
            SereneCard(
                containerColor = if (prayer.isAnswered) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = prayer.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (prayer.isAnswered) {
                        AssistChip(
                            onClick = {},
                            label = { Text(strings.answeredPraiseBadge) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Celebration, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(text = prayer.requestText, style = MaterialTheme.typography.bodyMedium)

                if (prayer.isAnswered && prayer.praiseNote.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = prayer.praiseNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onPray(prayer.id) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pray_btn_${prayer.id}")
                    ) {
                        Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.prayingCountLabel} (${prayer.prayCount})")
                    }
                    if (!prayer.isAnswered) {
                        TextButton(
                            onClick = { answeringId = prayer.id; praiseInput = "" },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(strings.markAnswered)
                        }
                    }
                }
            }
        }
    }

    if (answeringId != null) {
        val targetId = answeringId!!
        AlertDialog(
            onDismissRequest = { answeringId = null },
            title = { Text(strings.markAnswered) },
            text = {
                OutlinedTextField(
                    value = praiseInput,
                    onValueChange = { praiseInput = it },
                    placeholder = { Text(strings.praiseNoteHint) },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    onMarkAnswered(targetId, praiseInput)
                    answeringId = null
                }) {
                    Text(strings.saveLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { answeringId = null }) { Text(strings.cancelLabel) }
            }
        )
    }
}
