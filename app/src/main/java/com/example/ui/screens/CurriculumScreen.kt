package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import com.example.data.model.TopicEntity
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SereneCard

@Composable
fun CurriculumScreen(
    topics: List<TopicEntity>,
    documents: List<DocumentEntity>,
    audioTeachings: List<AudioTeachingEntity>,
    isAdminView: Boolean,
    onOpenTopic: (TopicEntity) -> Unit,
    onCreateTopic: (String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.topicsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (isAdminView) {
                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("create_topic_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.createTopic)
                    }
                }
            }
        }

        if (topics.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    message = strings.emptyDocs
                )
            }
        } else {
            items(topics, key = { it.id }) { topic ->
                val topicDocs = documents.filter { it.topicId == topic.id }
                val topicAudio = audioTeachings.filter { it.topicId == topic.id }
                val completedDocs = topicDocs.count { it.isCompleted }
                val listenedAudio = topicAudio.count { it.isListened }

                SereneCard(
                    modifier = Modifier
                        .clickable { onOpenTopic(topic) }
                        .testTag("curriculum_topic_${topic.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = topicIcon(topic.iconKey),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AM) topic.titleAm else topic.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (lang == AppLanguage.AM) topic.descriptionAm else topic.descriptionEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AssistChip(
                                    onClick = { onOpenTopic(topic) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("$completedDocs/${topicDocs.size}") }
                                )
                                AssistChip(
                                    onClick = { onOpenTopic(topic) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Headphones, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("$listenedAudio/${topicAudio.size}") }
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTopicDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { tEn, tAm, dEn, dAm ->
                onCreateTopic(tEn, tAm, dEn, dAm)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateTopicDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var titleEn by remember { mutableStateOf("") }
    var titleAm by remember { mutableStateOf("") }
    var descEn by remember { mutableStateOf("") }
    var descAm by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createTopic) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it },
                    label = { Text(strings.topicTitleEn) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = titleAm,
                    onValueChange = { titleAm = it },
                    label = { Text(strings.topicTitleAm) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = descEn,
                    onValueChange = { descEn = it },
                    label = { Text(strings.topicDescEn) }
                )
                OutlinedTextField(
                    value = descAm,
                    onValueChange = { descAm = it },
                    label = { Text(strings.topicDescAm) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(titleEn, titleAm, descEn, descAm) },
                enabled = titleEn.isNotBlank()
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}
