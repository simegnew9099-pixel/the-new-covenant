package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.*
import com.example.data.preferences.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.audio.formatDuration
import com.example.ui.components.SereneCard
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.abs

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun ProctoredExamScreen(
    exam: ExamEntity,
    questions: List<ExamQuestionEntity>,
    student: UserEntity,
    onSubmitAttempt: (ExamAttemptEntity) -> Unit,
    onExit: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findHostActivity() }

    val answers = remember { mutableStateMapOf<String, String>() }
    var secondsRemaining by remember(exam.id) { mutableIntStateOf(exam.durationMinutes * 60) }
    var strikeCount by remember { mutableIntStateOf(0) }
    var activeWarningStrike by remember { mutableStateOf<Int?>(null) }
    var lastViolationReason by remember { mutableStateOf("") }
    var isLockedOut by remember { mutableStateOf(false) }
    var isSubmitted by remember { mutableStateOf(false) }
    var baselineSize by remember { mutableStateOf<IntSize?>(null) }
    var lastStrikeTimestamp by remember { mutableLongStateOf(0L) }

    fun submitAttemptInternal(status: AttemptStatus, reason: String) {
        if (isSubmitted) return
        isSubmitted = true
        val score = if (status == AttemptStatus.BLOCKED_VIOLATION || questions.isEmpty()) {
            0
        } else {
            val correct = questions.count { q ->
                val ans = answers[q.id]?.trim() ?: ""
                when (q.questionType) {
                    QuestionType.SHORT_ANSWER.name ->
                        ans.isNotBlank() && ans.contains(q.correctAnswer.trim(), ignoreCase = true)
                    else -> ans.equals(q.correctAnswer.trim(), ignoreCase = true)
                }
            }
            ((correct * 100f) / questions.size).toInt()
        }
        onSubmitAttempt(
            ExamAttemptEntity(
                id = "att_${UUID.randomUUID().toString().take(8)}",
                examId = exam.id,
                examTitleEn = exam.titleEn,
                examTitleAm = exam.titleAm,
                studentId = student.id,
                studentName = student.fullName,
                scorePercent = score,
                passed = status == AttemptStatus.COMPLETED && score >= exam.passingPercent,
                status = status.name,
                violationCount = strikeCount,
                violationReason = reason
            )
        )
    }

    fun registerViolation(reason: String) {
        if (isSubmitted || isLockedOut) return
        val now = System.currentTimeMillis()
        // Debounce simultaneous focus + lifecycle events firing within 900ms
        if (now - lastStrikeTimestamp < 900L) return
        lastStrikeTimestamp = now

        val nextStrike = strikeCount + 1
        strikeCount = nextStrike
        lastViolationReason = reason
        if (nextStrike >= 3) {
            isLockedOut = true
            activeWarningStrike = null
            submitAttemptInternal(AttemptStatus.BLOCKED_VIOLATION, reason)
        } else {
            activeWarningStrike = nextStrike
        }
    }

    // Intercept Back press while in active exam
    BackHandler {
        if (isLockedOut || isSubmitted) {
            onExit()
        } else {
            registerViolation("Attempted to exit full-screen exam")
        }
    }

    // Full-Screen Immersive Lock & FLAG_SECURE Screenshot Blocking
    DisposableEffect(activity, view) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Window Focus Change (catches notification shade, system dialogs, app switch)
    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (!hasFocus) {
                registerViolation("Window focus lost (notification or app switch)")
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose {
            view.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
        }
    }

    // Lifecycle & Multi-Window / Split-Screen Observer
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                val reason = if (activity?.isInMultiWindowMode == true) {
                    "Split-screen / multi-window detected"
                } else {
                    "Left exam screen / app backgrounded"
                }
                registerViolation(reason)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Countdown Timer (pauses during warning modal)
    LaunchedEffect(isLockedOut, isSubmitted, activeWarningStrike) {
        while (!isLockedOut && !isSubmitted && activeWarningStrike == null && secondsRemaining > 0) {
            delay(1000L)
            secondsRemaining--
            if (secondsRemaining <= 0) {
                submitAttemptInternal(AttemptStatus.COMPLETED, "")
                onExit()
            }
        }
    }

    val shouldObscureContent = isLockedOut || activeWarningStrike != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .onSizeChanged { newSize ->
                val base = baselineSize
                if (base == null) {
                    if (newSize.width > 0 && newSize.height > 0) baselineSize = newSize
                } else if (newSize.width > 0 && newSize.height > 0) {
                    val widthDrop = abs(base.width - newSize.width) > base.width * 0.18f
                    val heightDrop = abs(base.height - newSize.height) > base.height * 0.25f
                    if (widthDrop || heightDrop) {
                        registerViolation("Window resize / split-screen detected")
                    }
                }
            }
    ) {
        if (!shouldObscureContent) {
            DisableSelection {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Proctored Header Bar
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang == AppLanguage.AM) exam.titleAm else exam.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${strings.strikeCountLabel}: $strikeCount / 3 · Secure Full-Screen",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = "${strings.timeRemaining}: ${formatDuration(secondsRemaining)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        questions.forEachIndexed { idx, q ->
                            SereneCard {
                                Text(
                                    text = "${idx + 1}. ${if (lang == AppLanguage.AM) q.promptAm else q.promptEn}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(10.dp))
                                when (q.questionType) {
                                    QuestionType.MCQ.name -> {
                                        val opts = listOf(
                                            "A" to (if (lang == AppLanguage.AM) q.optionAAm else q.optionAEn),
                                            "B" to (if (lang == AppLanguage.AM) q.optionBAm else q.optionBEn),
                                            "C" to (if (lang == AppLanguage.AM) q.optionCAm else q.optionCEn),
                                            "D" to (if (lang == AppLanguage.AM) q.optionDAm else q.optionDEn)
                                        ).filter { it.second.isNotBlank() }

                                        opts.forEach { (key, label) ->
                                            val selected = answers[q.id] == key
                                            Surface(
                                                onClick = { answers[q.id] = key },
                                                shape = MaterialTheme.shapes.small,
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp)
                                                    .minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    RadioButton(selected = selected, onClick = null)
                                                    Text("$key. $label", style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                        }
                                    }

                                    QuestionType.TRUE_FALSE.name -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            listOf("TRUE" to strings.trueLabel, "FALSE" to strings.falseLabel).forEach { (key, label) ->
                                                val selected = answers[q.id] == key
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { answers[q.id] = key },
                                                    label = { Text(label) },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        OutlinedTextField(
                                            value = answers[q.id] ?: "",
                                            onValueChange = { answers[q.id] = it },
                                            placeholder = { Text(strings.shortAnswerHint) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                submitAttemptInternal(AttemptStatus.COMPLETED, "")
                                onExit()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_exam_button")
                        ) {
                            Text(strings.submitExam)
                        }
                    }
                }
            }
        } else {
            // Solid Screen-Obscuring Privacy Overlay + Proctoring Strike / Lock Modal
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.96f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                SereneCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isLockedOut) Icons.Outlined.Lock else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (isLockedOut) strings.examLockedTitle else strings.strikeWarningTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        if (!isLockedOut && activeWarningStrike != null) {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text("${strings.strikeCountLabel} $activeWarningStrike / 3")
                                }
                            )
                        }
                        Text(
                            text = if (isLockedOut) strings.examLockedBody else strings.strikeWarningBody,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        if (lastViolationReason.isNotBlank()) {
                            Text(
                                text = lastViolationReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (isLockedOut) {
                            Button(
                                onClick = onExit,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exam_locked_exit_btn")
                            ) {
                                Text(strings.returnToExams)
                            }
                        } else {
                            Button(
                                onClick = {
                                    activeWarningStrike = null
                                    val window = activity?.window
                                    if (window != null) {
                                        WindowCompat.getInsetsController(window, view)
                                            .hide(WindowInsetsCompat.Type.systemBars())
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_exam_button")
                            ) {
                                Text(strings.resumeExam)
                            }
                        }
                    }
                }
            }
        }
    }
}
