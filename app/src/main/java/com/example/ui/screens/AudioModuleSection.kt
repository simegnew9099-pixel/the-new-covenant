package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import androidx.core.content.ContextCompat
import com.example.data.model.AudioTeachingEntity
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.audio.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SereneCard
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun AudioModuleSection(
    audios: List<AudioTeachingEntity>,
    isAdminView: Boolean,
    player: CovenantAudioPlayer,
    onPublishRecorded: (String, String, Int, String) -> Unit,
    onImportAudioUri: (String, String, Uri, Int) -> Unit,
    onMarkListened: (String, Boolean) -> Unit,
    onDeleteAudio: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val playerState by player.state.collectAsState()

    val recorder = remember { CovenantVoiceRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var amplitudeLevel by remember { mutableFloatStateOf(0f) }
    var pendingFile by remember { mutableStateOf<Pair<File, Int>?>(null) }
    var titleEn by remember { mutableStateOf("") }
    var titleAm by remember { mutableStateOf("") }
    var showPermissionWarning by remember { mutableStateOf(false) }

    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var uploadTitleEn by remember { mutableStateOf("") }
    var uploadTitleAm by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) recorder.stopRecording()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordedSeconds = 0
            while (isRecording) {
                delay(200L)
                amplitudeLevel = (recorder.maxAmplitude() / 16000f).coerceIn(0.05f, 1f)
                recordedSeconds = (recordedSeconds + 0) // incremented below per second
            }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000L)
                recordedSeconds++
            }
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingFile = null
            if (recorder.startRecording() != null) {
                isRecording = true
                showPermissionWarning = false
            }
        } else {
            showPermissionWarning = true
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingUploadUri = uri
            uploadTitleEn = ""
            uploadTitleAm = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (isAdminView) {
            SereneCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.voiceRecorderTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("upload_audio_button")
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.uploadAudio)
                    }
                }

                if (showPermissionWarning) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.micPermissionRequired,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (isRecording) {
                    LinearProgressIndicator(
                        progress = { amplitudeLevel },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "● REC  ${formatDuration(recordedSeconds)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = {
                                isRecording = false
                                pendingFile = recorder.stopRecording()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("stop_recording_button")
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.stopRecording)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                pendingFile = null
                                if (recorder.startRecording() != null) {
                                    isRecording = true
                                    showPermissionWarning = false
                                }
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_recording_button")
                    ) {
                        Icon(Icons.Outlined.FiberManualRecord, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.startRecording)
                    }
                }

                // Preview & Publish recorded file
                pendingFile?.let { (file, dur) ->
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text("${strings.recordingTitleHint} (EN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = titleAm,
                        onValueChange = { titleAm = it },
                        label = { Text("${strings.recordingTitleHint} (AM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { player.playOrToggle("preview_rec", file.absolutePath) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            val previewPlaying = playerState.activeAudioId == "preview_rec" && playerState.isPlaying
                            Icon(
                                imageVector = if (previewPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${strings.previewRecording} (${formatDuration(dur)})")
                        }
                        Button(
                            onClick = {
                                player.stop()
                                onPublishRecorded(titleEn, titleAm, dur, file.absolutePath)
                                pendingFile = null
                                titleEn = ""
                                titleAm = ""
                            },
                            enabled = titleEn.isNotBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("publish_recording_button")
                        ) {
                            Text(strings.publishTeaching)
                        }
                    }
                }
            }
        }

        if (audios.isEmpty()) {
            EmptyStateCard(icon = Icons.Outlined.Headphones, message = strings.emptyAudio)
        } else {
            audios.forEach { audio ->
                val isActive = playerState.activeAudioId == audio.id
                val isPlaying = isActive && playerState.isPlaying
                val currentSec = if (isActive) playerState.positionMs / 1000 else 0
                val totalSec = if (isActive && playerState.durationMs > 0) playerState.durationMs / 1000 else audio.durationSec

                SereneCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AM) audio.titleAm else audio.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${audio.speaker} · ${formatDuration(audio.durationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (audio.isListened) {
                            AssistChip(
                                onClick = { onMarkListened(audio.id, false) },
                                label = { Text(strings.listenedBadge) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                        if (isAdminView) {
                            IconButton(onClick = { onDeleteAudio(audio.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteLabel)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledIconButton(
                            onClick = {
                                player.playOrToggle(audio.id, audio.filePath) {
                                    onMarkListened(audio.id, true)
                                }
                            },
                            modifier = Modifier.testTag("play_audio_${audio.id}")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play"
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Slider(
                                value = if (isActive && playerState.durationMs > 0) {
                                    playerState.positionMs.toFloat() / playerState.durationMs.toFloat()
                                } else 0f,
                                onValueChange = { frac ->
                                    if (isActive && playerState.durationMs > 0) {
                                        player.seekTo((frac * playerState.durationMs).toInt())
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDuration(currentSec), style = MaterialTheme.typography.labelSmall)
                                Text(formatDuration(totalSec), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Playback Speed Control
                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        Surface(
                            onClick = {
                                val nextIdx = (speeds.indexOfFirst { it == playerState.speed } + 1) % speeds.size
                                player.setSpeed(speeds[nextIdx])
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "${playerState.speed}x",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!audio.isListened) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { onMarkListened(audio.id, true) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.markListened)
                        }
                    }
                }
            }
        }
    }

    if (pendingUploadUri != null) {
        val uri = pendingUploadUri!!
        AlertDialog(
            onDismissRequest = { pendingUploadUri = null },
            title = { Text(strings.uploadAudio) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uploadTitleEn,
                        onValueChange = { uploadTitleEn = it },
                        label = { Text("${strings.recordingTitleHint} (EN)") }
                    )
                    OutlinedTextField(
                        value = uploadTitleAm,
                        onValueChange = { uploadTitleAm = it },
                        label = { Text("${strings.recordingTitleHint} (AM)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dur = getAudioDurationSeconds(context, uri)
                        onImportAudioUri(uploadTitleEn, uploadTitleAm, uri, dur)
                        pendingUploadUri = null
                    },
                    enabled = uploadTitleEn.isNotBlank()
                ) {
                    Text(strings.publishTeaching)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUploadUri = null }) { Text(strings.cancelLabel) }
            }
        )
    }
}
