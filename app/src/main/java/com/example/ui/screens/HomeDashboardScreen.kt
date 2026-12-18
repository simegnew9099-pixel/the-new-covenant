package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DevotionalEntity
import com.example.data.model.TopicEntity
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.StudyProgressSummary
import com.example.ui.components.SereneCard

@Composable
fun HomeDashboardScreen(
    userName: String,
    isAdminView: Boolean,
    devotional: DevotionalEntity?,
    progress: StudyProgressSummary,
    topics: List<TopicEntity>,
    pendingCount: Int,
    flaggedCount: Int,
    onOpenTopic: (TopicEntity) -> Unit,
    onOpenStudyTab: () -> Unit,
    onOpenAdminTab: () -> Unit,
    onUpdateDevotional: (String, String, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showEditDevotional by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting & Sanctuary Visual Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sanctuary_banner_1797577149926),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xD9162B47), Color(0x66162B47))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = strings.peaceGreeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFEBD9AD)
                    )
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Admin Alerts Banner if pending approvals or flagged violations exist
        if (isAdminView && (pendingCount > 0 || flaggedCount > 0)) {
            item {
                Surface(
                    onClick = onOpenAdminTab,
                    shape = MaterialTheme.shapes.medium,
                    color = if (flaggedCount > 0) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().testTag("admin_alerts_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (flaggedCount > 0) Icons.Outlined.GppMaybe else Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (flaggedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adminAlertsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (pendingCount > 0) {
                                Text(
                                    text = "$pendingCount · ${strings.pendingApprovalsCount}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (flaggedCount > 0) {
                                Text(
                                    text = "$flaggedCount · ${strings.flaggedExamsCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                    }
                }
            }
        }

        // Daily Scripture & Devotional Banner
        if (devotional != null) {
            item {
                SereneCard(containerColor = MaterialTheme.colorScheme.surface) {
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
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = strings.dailyScriptureTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (isAdminView) {
                            IconButton(
                                onClick = { showEditDevotional = true },
                                modifier = Modifier.testTag("edit_devotional_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = strings.editDevotional,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (lang == AppLanguage.AM) devotional.verseTextAm else devotional.verseTextEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "— ${if (lang == AppLanguage.AM) devotional.verseRefAm else devotional.verseRefEn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (lang == AppLanguage.AM) devotional.reflectionAm else devotional.reflectionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Study Progress Tracker
        item {
            SereneCard {
                Text(
                    text = strings.studyProgressTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(14.dp))
                ProgressMetricRow(
                    label = strings.readingsCompleted,
                    completed = progress.completedDocs,
                    total = progress.totalDocs,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
                ProgressMetricRow(
                    label = strings.audioListened,
                    completed = progress.listenedAudio,
                    total = progress.totalAudio,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(12.dp))
                ProgressMetricRow(
                    label = strings.examsPassed,
                    completed = progress.passedExams,
                    total = progress.totalExams,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        // Curriculum Highlights
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.curriculumHighlights,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onOpenStudyTab) {
                    Text(strings.openCurriculum)
                }
            }
        }

        items(topics, key = { it.id }) { topic ->
            SereneCard(
                modifier = Modifier
                    .clickable { onOpenTopic(topic) }
                    .testTag("home_topic_${topic.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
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
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (lang == AppLanguage.AM) topic.descriptionAm else topic.descriptionEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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

    if (showEditDevotional && devotional != null) {
        EditDevotionalDialog(
            devotional = devotional,
            onDismiss = { showEditDevotional = false },
            onSave = { refEn, refAm, textEn, textAm, reflEn, reflAm ->
                onUpdateDevotional(refEn, refAm, textEn, textAm, reflEn, reflAm)
                showEditDevotional = false
            }
        )
    }
}

@Composable
private fun ProgressMetricRow(
    label: String,
    completed: Int,
    total: Int,
    color: Color
) {
    val ratio = if (total > 0) (completed.toFloat() / total).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$completed / $total",
                style = MaterialTheme.typography.labelLarge,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.small)
        )
    }
}

@Composable
private fun EditDevotionalDialog(
    devotional: DevotionalEntity,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var refEn by remember { mutableStateOf(devotional.verseRefEn) }
    var refAm by remember { mutableStateOf(devotional.verseRefAm) }
    var textEn by remember { mutableStateOf(devotional.verseTextEn) }
    var textAm by remember { mutableStateOf(devotional.verseTextAm) }
    var reflEn by remember { mutableStateOf(devotional.reflectionEn) }
    var reflAm by remember { mutableStateOf(devotional.reflectionAm) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editDevotional) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = refEn, onValueChange = { refEn = it }, label = { Text("Reference (EN)") })
                OutlinedTextField(value = textEn, onValueChange = { textEn = it }, label = { Text("Verse (EN)") })
                OutlinedTextField(value = reflEn, onValueChange = { reflEn = it }, label = { Text("Reflection (EN)") })
                OutlinedTextField(value = refAm, onValueChange = { refAm = it }, label = { Text("Reference (AM)") })
                OutlinedTextField(value = textAm, onValueChange = { textAm = it }, label = { Text("Verse (AM)") })
                OutlinedTextField(value = reflAm, onValueChange = { reflAm = it }, label = { Text("Reflection (AM)") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(refEn, refAm, textEn, textAm, reflEn, reflAm) }) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}

fun topicIcon(key: String) = when (key) {
    "foundation" -> Icons.Outlined.AutoStories
    "history" -> Icons.Outlined.HistoryEdu
    "prophetic" -> Icons.Outlined.WbSunny
    "prayer" -> Icons.Outlined.Spa
    else -> Icons.AutoMirrored.Outlined.MenuBook
}
