package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
fun ExamsScreen(
    exams: List<ExamEntity>,
    questions: List<ExamQuestionEntity>,
    attempts: List<ExamAttemptEntity>,
    topics: List<TopicEntity>,
    currentUser: UserEntity,
    isAdminView: Boolean,
    onStartProctoredExam: (ExamEntity) -> Unit,
    onCreateExam: (String, String, String, Int, Int, List<ExamQuestionEntity>) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var pendingExamToConfirm by remember { mutableStateOf<ExamEntity?>(null) }
    var showExamBuilder by remember { mutableStateOf(false) }

    val visibleAttempts = remember(attempts, currentUser, isAdminView) {
        if (isAdminView) attempts else attempts.filter { it.studentId == currentUser.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.examsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (isAdminView) {
                    FilledTonalButton(
                        onClick = { showExamBuilder = true },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("open_exam_builder_btn")
                    ) {
                        Icon(Icons.Outlined.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.createExam)
                    }
                }
            }
        }

        if (exams.isEmpty()) {
            item { EmptyStateCard(icon = Icons.Outlined.Quiz, message = strings.examsTitle) }
        } else {
            items(exams, key = { it.id }) { exam ->
                val qCount = questions.count { it.examId == exam.id }
                SereneCard {
                    Text(
                        text = if (lang == AppLanguage.AM) exam.titleAm else exam.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "${exam.durationMinutes} ${strings.durationMins}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$qCount ${strings.questionsCountLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${strings.passingScoreLabel}: ${exam.passingPercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { pendingExamToConfirm = exam },
                        enabled = qCount > 0,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("start_exam_${exam.id}")
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.startProctoredExam)
                    }
                }
            }
        }

        if (visibleAttempts.isNotEmpty()) {
            item {
                Text(
                    text = strings.recentAttemptsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(visibleAttempts, key = { it.id }) { att ->
                val isBlocked = att.status == AttemptStatus.BLOCKED_VIOLATION.name
                SereneCard(
                    containerColor = if (isBlocked) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLanguage.AM) att.examTitleAm else att.examTitleEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isAdminView) {
                                Text(
                                    text = att.studentName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isBlocked && att.violationReason.isNotBlank()) {
                                Text(
                                    text = att.violationReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isBlocked) strings.statusBlocked
                                else if (att.passed) "${att.scorePercent}% · ${strings.statusPassed}"
                                else "${att.scorePercent}% · ${strings.statusCompleted}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isBlocked) MaterialTheme.colorScheme.error
                                else if (att.passed) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingExamToConfirm?.let { exam ->
        AlertDialog(
            onDismissRequest = { pendingExamToConfirm = null },
            icon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(strings.proctoringNoticeTitle) },
            text = { Text(strings.proctoringNoticeBody) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExamToConfirm = null
                        onStartProctoredExam(exam)
                    },
                    modifier = Modifier.testTag("confirm_begin_exam_btn")
                ) {
                    Text(strings.beginExamNow)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingExamToConfirm = null }) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showExamBuilder) {
        ExamBuilderDialog(
            topics = topics,
            onDismiss = { showExamBuilder = false },
            onSaveExam = { topicId, tEn, tAm, dur, pass, qs ->
                onCreateExam(topicId, tEn, tAm, dur, pass, qs)
                showExamBuilder = false
            }
        )
    }
}

@Composable
private fun ExamBuilderDialog(
    topics: List<TopicEntity>,
    onDismiss: () -> Unit,
    onSaveExam: (String, String, String, Int, Int, List<ExamQuestionEntity>) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTopicId by remember { mutableStateOf(topics.firstOrNull()?.id ?: "topic_foundations") }
    var titleEn by remember { mutableStateOf("") }
    var titleAm by remember { mutableStateOf("") }
    var durationStr by remember { mutableStateOf("10") }
    var passingStr by remember { mutableStateOf("70") }

    val draftQuestions = remember { mutableStateListOf<ExamQuestionEntity>() }
    var qType by remember { mutableStateOf(QuestionType.MCQ) }
    var qPromptEn by remember { mutableStateOf("") }
    var qPromptAm by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctAns by remember { mutableStateOf("A") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createExam) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text(strings.examTitleEn) })
                OutlinedTextField(value = titleAm, onValueChange = { titleAm = it }, label = { Text(strings.examTitleAm) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.durationMins) },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = passingStr,
                        onValueChange = { passingStr = it.filter { c -> c.isDigit() } },
                        label = { Text("${strings.passingScoreLabel} %") },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()
                Text("${strings.addQuestion} (${draftQuestions.size})", style = MaterialTheme.typography.titleSmall)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(
                            selected = qType == t,
                            onClick = {
                                qType = t
                                correctAns = when (t) {
                                    QuestionType.MCQ -> "A"
                                    QuestionType.TRUE_FALSE -> "TRUE"
                                    QuestionType.SHORT_ANSWER -> ""
                                }
                            },
                            label = { Text(t.name.replace("_", "/"), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(value = qPromptEn, onValueChange = { qPromptEn = it }, label = { Text(strings.questionPromptEn) })
                OutlinedTextField(value = qPromptAm, onValueChange = { qPromptAm = it }, label = { Text(strings.questionPromptAm) })

                if (qType == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A") })
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") })
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") })
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") })
                }

                OutlinedTextField(
                    value = correctAns,
                    onValueChange = { correctAns = it },
                    label = {
                        Text(
                            when (qType) {
                                QuestionType.MCQ -> "${strings.correctAnswerLabel} (A/B/C/D)"
                                QuestionType.TRUE_FALSE -> "${strings.correctAnswerLabel} (TRUE/FALSE)"
                                QuestionType.SHORT_ANSWER -> "${strings.correctAnswerLabel} (Keyword)"
                            }
                        )
                    }
                )

                OutlinedButton(
                    onClick = {
                        if (qPromptEn.isNotBlank() && correctAns.isNotBlank()) {
                            draftQuestions.add(
                                ExamQuestionEntity(
                                    id = "",
                                    examId = "",
                                    questionType = qType.name,
                                    promptEn = qPromptEn.trim(),
                                    promptAm = qPromptAm.trim().ifBlank { qPromptEn.trim() },
                                    optionAEn = optA, optionAAm = optA,
                                    optionBEn = optB, optionBAm = optB,
                                    optionCEn = optC, optionCAm = optC,
                                    optionDEn = optD, optionDAm = optD,
                                    correctAnswer = correctAns.trim()
                                )
                            )
                            qPromptEn = ""; qPromptAm = ""; optA = ""; optB = ""; optC = ""; optD = ""
                        }
                    },
                    enabled = qPromptEn.isNotBlank() && correctAns.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ ${strings.addQuestion}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveExam(
                        selectedTopicId,
                        titleEn,
                        titleAm,
                        durationStr.toIntOrNull() ?: 10,
                        passingStr.toIntOrNull() ?: 70,
                        draftQuestions.toList()
                    )
                },
                enabled = titleEn.isNotBlank() && draftQuestions.isNotEmpty()
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
        }
    )
}
