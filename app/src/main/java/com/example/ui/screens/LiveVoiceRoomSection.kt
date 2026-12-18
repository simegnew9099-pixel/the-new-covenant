package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.LiveParticipantEntity
import com.example.data.model.LiveQaMessageEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.i18n.LocalAppStrings
import com.example.ui.components.SereneCard

@Composable
fun LiveVoiceRoomSection(
    currentUser: UserEntity,
    isAdminView: Boolean,
    participants: List<LiveParticipantEntity>,
    qaMessages: List<LiveQaMessageEntity>,
    onJoinRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onSetMuted: (String, Boolean) -> Unit,
    onMuteAllStudents: () -> Unit,
    onSetHandRaised: (String, Boolean) -> Unit,
    onPromoteSpeaker: (String, Boolean) -> Unit,
    onPostQa: (String, Boolean) -> Unit,
    onAnswerQa: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val selfId = "self_${currentUser.id}"
    val selfParticipant = participants.find { it.id == selfId }
    val isJoined = selfParticipant != null

    var showQaDrawerMobile by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && selfParticipant != null) {
            onSetMuted(selfId, false)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                VoiceStageColumn(
                    modifier = Modifier.weight(1.1f).fillMaxHeight(),
                    isAdminView = isAdminView,
                    isJoined = isJoined,
                    selfId = selfId,
                    selfParticipant = selfParticipant,
                    participants = participants,
                    onJoinRoom = onJoinRoom,
                    onLeaveRoom = onLeaveRoom,
                    onToggleSelfMute = {
                        if (selfParticipant != null) {
                            if (selfParticipant.isMuted) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onSetMuted(selfId, false)
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                onSetMuted(selfId, true)
                            }
                        }
                    },
                    onSetMuted = onSetMuted,
                    onMuteAllStudents = onMuteAllStudents,
                    onSetHandRaised = onSetHandRaised,
                    onPromoteSpeaker = onPromoteSpeaker,
                    onOpenQaDrawer = null,
                    qaCount = qaMessages.size
                )

                SereneCard(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                    LiveQaBoard(
                        qaMessages = qaMessages,
                        isAdminView = isAdminView,
                        onPostQa = onPostQa,
                        onAnswerQa = onAnswerQa
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                VoiceStageColumn(
                    modifier = Modifier.fillMaxSize(),
                    isAdminView = isAdminView,
                    isJoined = isJoined,
                    selfId = selfId,
                    selfParticipant = selfParticipant,
                    participants = participants,
                    onJoinRoom = onJoinRoom,
                    onLeaveRoom = onLeaveRoom,
                    onToggleSelfMute = {
                        if (selfParticipant != null) {
                            if (selfParticipant.isMuted) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onSetMuted(selfId, false)
                                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                onSetMuted(selfId, true)
                            }
                        }
                    },
                    onSetMuted = onSetMuted,
                    onMuteAllStudents = onMuteAllStudents,
                    onSetHandRaised = onSetHandRaised,
                    onPromoteSpeaker = onPromoteSpeaker,
                    onOpenQaDrawer = { showQaDrawerMobile = true },
                    qaCount = qaMessages.size
                )
            }
        }
    }

    if (showQaDrawerMobile) {
        AlertDialog(
            onDismissRequest = { showQaDrawerMobile = false },
            title = { Text(strings.liveQaTitle) },
            text = {
                Box(modifier = Modifier.height(420.dp).fillMaxWidth()) {
                    LiveQaBoard(
                        qaMessages = qaMessages,
                        isAdminView = isAdminView,
                        onPostQa = onPostQa,
                        onAnswerQa = onAnswerQa
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQaDrawerMobile = false }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}

@Composable
private fun VoiceStageColumn(
    modifier: Modifier = Modifier,
    isAdminView: Boolean,
    isJoined: Boolean,
    selfId: String,
    selfParticipant: LiveParticipantEntity?,
    participants: List<LiveParticipantEntity>,
    onJoinRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onToggleSelfMute: () -> Unit,
    onSetMuted: (String, Boolean) -> Unit,
    onMuteAllStudents: () -> Unit,
    onSetHandRaised: (String, Boolean) -> Unit,
    onPromoteSpeaker: (String, Boolean) -> Unit,
    onOpenQaDrawer: (() -> Unit)?,
    qaCount: Int
) {
    val strings = LocalAppStrings.current
    val speakers = participants.filter { it.isSpeaker }
    val listeners = participants.filter { !it.isSpeaker }
    val raisedHands = participants.filter { it.handRaised }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fellowship_room_1797577153697),
                    contentDescription = strings.liveSessionActive,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x66162B47), Color(0xD9162B47))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF5CE09B))
                        )
                        Text(
                            text = "${strings.liveSessionActive} · ${participants.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = strings.unlimitedFellowship,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEBE6DA)
                    )
                }
            }
        }

        // Room Controls
        item {
            SereneCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isJoined) {
                        Button(
                            onClick = onJoinRoom,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("join_voice_room_btn")
                        ) {
                            Icon(Icons.Outlined.HeadsetMic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.joinVoiceRoom)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onToggleSelfMute,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("toggle_mic_btn")
                        ) {
                            Icon(
                                imageVector = if (selfParticipant?.isMuted == false) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (selfParticipant?.isMuted == false) strings.muteMic else strings.unmuteMic)
                        }

                        FilledTonalButton(
                            onClick = { onSetHandRaised(selfId, !(selfParticipant?.handRaised ?: false)) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("raise_hand_btn")
                        ) {
                            Icon(Icons.Outlined.FrontHand, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (selfParticipant?.handRaised == true) strings.lowerHand else strings.raiseHand)
                        }

                        IconButton(
                            onClick = onLeaveRoom,
                            modifier = Modifier.testTag("leave_voice_room_btn")
                        ) {
                            Icon(
                                Icons.Outlined.CallEnd,
                                contentDescription = strings.leaveVoiceRoom,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                if (onOpenQaDrawer != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenQaDrawer,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_live_qa_btn")
                    ) {
                        Icon(Icons.Outlined.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.liveQaTitle} ($qaCount)")
                    }
                }

                if (isAdminView) {
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onMuteAllStudents,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("mute_all_students_btn")
                    ) {
                        Icon(Icons.Outlined.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.muteAllStudents)
                    }
                }
            }
        }

        // Raised Hands Queue
        if (raisedHands.isNotEmpty()) {
            item {
                Text(
                    text = "${strings.raisedHandsLabel} (${raisedHands.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(raisedHands, key = { "rh_${it.id}" }) { person ->
                ParticipantRow(
                    participant = person,
                    isAdminView = isAdminView,
                    onSetMuted = { onSetMuted(person.id, it) },
                    onPromoteSpeaker = { onPromoteSpeaker(person.id, it) }
                )
            }
        }

        // Speakers Stage
        item {
            Text(
                text = "${strings.speakersLabel} (${speakers.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        items(speakers, key = { "spk_${it.id}" }) { speaker ->
            ParticipantRow(
                participant = speaker,
                isAdminView = isAdminView,
                onSetMuted = { onSetMuted(speaker.id, it) },
                onPromoteSpeaker = { onPromoteSpeaker(speaker.id, it) }
            )
        }

        // Listeners
        item {
            Text(
                text = "${strings.listenersLabel} (${listeners.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
        items(listeners, key = { "lst_${it.id}" }) { listener ->
            ParticipantRow(
                participant = listener,
                isAdminView = isAdminView,
                onSetMuted = { onSetMuted(listener.id, it) },
                onPromoteSpeaker = { onPromoteSpeaker(listener.id, it) }
            )
        }
    }
}

@Composable
private fun ParticipantRow(
    participant: LiveParticipantEntity,
    isAdminView: Boolean,
    onSetMuted: (Boolean) -> Unit,
    onPromoteSpeaker: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (!participant.isMuted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (participant.role == UserRole.ADMIN.name) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = participant.displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = participant.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (participant.role == UserRole.ADMIN.name) strings.roleAdmin else strings.roleStudent,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (participant.handRaised) {
                Icon(
                    imageVector = Icons.Outlined.FrontHand,
                    contentDescription = strings.raisedHandsLabel,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                imageVector = if (participant.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                contentDescription = null,
                tint = if (participant.isMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp)
            )
            if (isAdminView) {
                IconButton(onClick = { onSetMuted(!participant.isMuted) }) {
                    Icon(
                        imageVector = if (participant.isMuted) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                        contentDescription = if (participant.isMuted) strings.unmuteMic else strings.muteMic
                    )
                }
                IconButton(onClick = { onPromoteSpeaker(!participant.isSpeaker) }) {
                    Icon(
                        imageVector = if (participant.isSpeaker) Icons.Outlined.ArrowDownward else Icons.Outlined.Campaign,
                        contentDescription = if (participant.isSpeaker) strings.moveToListeners else strings.makeSpeaker
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveQaBoard(
    qaMessages: List<LiveQaMessageEntity>,
    isAdminView: Boolean,
    onPostQa: (String, Boolean) -> Unit,
    onAnswerQa: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var qaOnlyFilter by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var markAsQuestion by remember { mutableStateOf(true) }
    var replyingToId by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf("") }

    val filtered = remember(qaMessages, qaOnlyFilter) {
        if (qaOnlyFilter) qaMessages.filter { it.isQuestion } else qaMessages
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.liveQaTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !qaOnlyFilter,
                    onClick = { qaOnlyFilter = false },
                    label = { Text(strings.allMessages) }
                )
                FilterChip(
                    selected = qaOnlyFilter,
                    onClick = { qaOnlyFilter = true },
                    label = { Text(strings.qaOnly) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (item.isQuestion) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.isAnswered) {
                                Text(
                                    text = strings.answeredBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Text(
                            text = if (item.isQuestion) "? ${item.text}" else item.text,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (item.answerText.isNotBlank()) {
                            HorizontalDivider()
                            Text(
                                text = item.answerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (item.isQuestion && !item.isAnswered && (isAdminView || true)) {
                            TextButton(
                                onClick = { replyingToId = item.id; replyDraft = "" },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(strings.answerPrompt, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = markAsQuestion,
                onCheckedChange = { markAsQuestion = it }
            )
            Text(strings.askQuestionToggle, style = MaterialTheme.typography.labelMedium)
        }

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
                modifier = Modifier.weight(1f).testTag("live_qa_input")
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onPostQa(draft, markAsQuestion)
                        draft = ""
                    }
                },
                modifier = Modifier.testTag("live_qa_send_btn")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = strings.postMessageHint)
            }
        }
    }

    if (replyingToId != null) {
        val targetId = replyingToId!!
        AlertDialog(
            onDismissRequest = { replyingToId = null },
            title = { Text(strings.answerPrompt) },
            text = {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAnswerQa(targetId, replyDraft)
                        replyingToId = null
                    },
                    enabled = replyDraft.isNotBlank()
                ) {
                    Text(strings.saveLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingToId = null }) { Text(strings.cancelLabel) }
            }
        )
    }
}
