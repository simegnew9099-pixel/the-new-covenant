package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioTeachingEntity
import com.example.data.model.DocumentEntity
import com.example.data.model.StudyNoteEntity
import com.example.data.model.TopicEntity
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.audio.CovenantAudioPlayer
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SereneCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(
    topic: TopicEntity,
    documents: List<DocumentEntity>,
    audios: List<AudioTeachingEntity>,
    existingNote: StudyNoteEntity?,
    isAdminView: Boolean,
    audioPlayer: CovenantAudioPlayer,
    onBack: () -> Unit,
    onOpenDocument: (DocumentEntity) -> Unit,
    onAddDocument: (String, String, String, String, String, Uri?) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onToggleDocCompleted: (String, Boolean) -> Unit,
    onPublishRecordedAudio: (String, String, Int, String) -> Unit,
    onImportAudioUri: (String, String, Uri, Int) -> Unit,
    onMarkAudioListened: (String, Boolean) -> Unit,
    onDeleteAudio: (String) -> Unit,
    onSaveNote: (String) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddGuideDialog by remember { mutableStateOf(false) }
    var pendingPdfUri by remember { mutableStateOf<Uri?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingPdfUri = uri
            showAddGuideDialog = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("topic_detail_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = strings.backToGate)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (lang == AppLanguage.AM) topic.titleAm else topic.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (lang == AppLanguage.AM) topic.descriptionAm else topic.descriptionEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.documentsTab, maxLines = 1) },
                    modifier = Modifier.testTag("topic_tab_docs")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.audioTab, maxLines = 1) },
                    modifier = Modifier.testTag("topic_tab_audio")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.notesTab, maxLines = 1) },
                    modifier = Modifier.testTag("topic_tab_notes")
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (isAdminView) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { pendingPdfUri = null; showAddGuideDialog = true },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("add_study_guide_btn")
                                ) {
                                    Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.addStudyGuide)
                                }
                                OutlinedButton(
                                    onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("upload_pdf_btn")
                                ) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.uploadPdf)
                                }
                            }
                        }

                        if (documents.isEmpty()) {
                            EmptyStateCard(icon = Icons.Outlined.Description, message = strings.emptyDocs)
                        } else {
                            documents.forEach { doc ->
                                SereneCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (doc.pdfFilePath != null) Icons.Outlined.PictureAsPdf else Icons.Outlined.Article,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (lang == AppLanguage.AM) doc.titleAm else doc.titleEn,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = doc.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (doc.isCompleted) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = strings.completedBadge,
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                        if (isAdminView) {
                                            IconButton(onClick = { onDeleteDocument(doc.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteLabel)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onOpenDocument(doc) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_doc_${doc.id}")
                                        ) {
                                            Text(strings.openReader)
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleDocCompleted(doc.id, !doc.isCompleted) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (doc.isCompleted) strings.completedBadge else strings.markCompleted)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        AudioModuleSection(
                            audios = audios,
                            isAdminView = isAdminView,
                            player = audioPlayer,
                            onPublishRecorded = onPublishRecordedAudio,
                            onImportAudioUri = onImportAudioUri,
                            onMarkListened = onMarkAudioListened,
                            onDeleteAudio = onDeleteAudio
                        )
                    }

                    2 -> {
                        PersonalNotesSection(
                            existingContent = existingNote?.content ?: "",
                            onSaveNote = onSaveNote
                        )
                    }
                }
            }
        }
    }

    if (showAddGuideDialog) {
        AddDocumentDialog(
            isPdf = pendingPdfUri != null,
            onDismiss = { showAddGuideDialog = false; pendingPdfUri = null },
            onSave = { titleEn, titleAm, category, bodyEn, bodyAm ->
                onAddDocument(titleEn, titleAm, category, bodyEn, bodyAm, pendingPdfUri)
                showAddGuideDialog = false
                pendingPdfUri = null
            }
        )
    }
}

@Composable
private fun PersonalNotesSection(
    existingContent: String,
    onSaveNote: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var draft by remember(existingContent) { mutableStateOf(existingContent) }
    var showSavedBanner by remember { mutableStateOf(false) }

    SereneCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
                text = strings.personalNotesTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it; showSavedBanner = false },
            placeholder = { Text(strings.personalNotesHint) },
            minLines = 7,
            modifier = Modifier.fillMaxWidth().testTag("personal_notes_input")
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSavedBanner) {
                Text(
                    text = strings.notesSaved,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
            Button(
                onClick = {
                    onSaveNote(draft)
                    showSavedBanner = true
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_notes_button")
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.saveNotes)
            }
        }
    }
}

@Composable
private fun AddDocumentDialog(
    isPdf: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var titleEn by remember { mutableStateOf("") }
    var titleAm by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (isPdf) "PDF Document" else "Study Guide") }
    var bodyEn by remember { mutableStateOf("") }
    var bodyAm by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPdf) strings.uploadPdf else strings.addStudyGuide) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN)") })
                OutlinedTextField(value = titleAm, onValueChange = { titleAm = it }, label = { Text("Title (AM)") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                if (!isPdf) {
                    OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text("Content (EN)") }, minLines = 3)
                    OutlinedTextField(value = bodyAm, onValueChange = { bodyAm = it }, label = { Text("Content (AM)") }, minLines = 3)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(titleEn, titleAm, category, bodyEn, bodyAm) },
                enabled = titleEn.isNotBlank() && (isPdf || bodyEn.isNotBlank())
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}
