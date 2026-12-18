package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.*
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.CovenantViewModel
import com.example.ui.audio.CovenantAudioPlayer
import com.example.ui.components.CovenantTopBar
import com.example.ui.screens.*
import com.example.ui.theme.TheNewCovenantTheme

enum class MainTab { HOME, STUDY, COMMUNITY, EXAMS, ADMIN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val vm: CovenantViewModel = viewModel(factory = CovenantViewModel.factory(context))
            val language by vm.language.collectAsStateWithLifecycle()

            CompositionLocalProvider(
                LocalAppLanguage provides language,
                LocalAppStrings provides stringsFor(language)
            ) {
                TheNewCovenantTheme(language = language) {
                    TheNewCovenantApp(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun TheNewCovenantApp(vm: CovenantViewModel) {
    val strings = LocalAppStrings.current
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val isAdminView by vm.isAdminView.collectAsStateWithLifecycle()
    val gateErrorKey by vm.gateErrorKey.collectAsStateWithLifecycle()

    val devotional by vm.dailyDevotional.collectAsStateWithLifecycle()
    val topics by vm.topics.collectAsStateWithLifecycle()
    val documents by vm.documents.collectAsStateWithLifecycle()
    val audios by vm.audioTeachings.collectAsStateWithLifecycle()
    val notes by vm.studyNotes.collectAsStateWithLifecycle()
    val progress by vm.progressSummary.collectAsStateWithLifecycle()
    val users by vm.allUsers.collectAsStateWithLifecycle()
    val inviteCodes by vm.inviteCodes.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val liveParticipants by vm.liveParticipants.collectAsStateWithLifecycle()
    val liveQa by vm.liveQaMessages.collectAsStateWithLifecycle()
    val prayers by vm.prayerRequests.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val allQuestions by vm.allQuestions.collectAsStateWithLifecycle()
    val allAttempts by vm.allAttempts.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val audioPlayer = remember(scope) { CovenantAudioPlayer(scope) }
    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.stop() }
    }

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var activeTopicId by remember { mutableStateOf<String?>(null) }
    var activeDocumentId by remember { mutableStateOf<String?>(null) }
    var activeProctoredExamId by remember { mutableStateOf<String?>(null) }

    // If user switches to Student role while on Admin tab, redirect to Home
    LaunchedEffect(isAdminView) {
        if (!isAdminView && selectedTab == MainTab.ADMIN) {
            selectedTab = MainTab.HOME
        }
    }

    val user = currentUser
    val isApproved = user?.approvalStatus == ApprovalStatus.APPROVED.name

    // 1. Proctored Full-Screen Exam takes priority over all chrome
    val activeExam = exams.find { it.id == activeProctoredExamId }
    if (user != null && isApproved && activeExam != null) {
        val examQs = allQuestions.filter { it.examId == activeExam.id }
        ProctoredExamScreen(
            exam = activeExam,
            questions = examQs,
            student = user,
            onSubmitAttempt = { attempt -> vm.submitExamAttempt(attempt) },
            onExit = { activeProctoredExamId = null }
        )
        return
    }

    // 2. Integrated Document / PDF Reader Screen
    val activeDoc = documents.find { it.id == activeDocumentId }
    if (user != null && isApproved && activeDoc != null) {
        DocumentViewerScreen(
            document = activeDoc,
            onToggleCompleted = { done -> vm.toggleDocumentCompleted(activeDoc.id, done) },
            onBack = { activeDocumentId = null }
        )
        return
    }

    // 3. Topic Detail Screen (Documents/PDFs, Audio/Voice Recorder, Personal Study Notes)
    val activeTopic = topics.find { it.id == activeTopicId }
    if (user != null && isApproved && activeTopic != null) {
        val topicDocs = documents.filter { it.topicId == activeTopic.id }
        val topicAudios = audios.filter { it.topicId == activeTopic.id }
        val topicNote = notes.find { it.topicId == activeTopic.id }
        TopicDetailScreen(
            topic = activeTopic,
            documents = topicDocs,
            audios = topicAudios,
            existingNote = topicNote,
            isAdminView = isAdminView,
            audioPlayer = audioPlayer,
            onBack = { activeTopicId = null },
            onOpenDocument = { doc -> activeDocumentId = doc.id },
            onAddDocument = { tEn, tAm, cat, bEn, bAm, pdfUri ->
                vm.addStudyDocument(activeTopic.id, tEn, tAm, cat, bEn, bAm, pdfUri)
            },
            onDeleteDocument = { docId -> vm.deleteDocument(docId) },
            onToggleDocCompleted = { docId, done -> vm.toggleDocumentCompleted(docId, done) },
            onPublishRecordedAudio = { tEn, tAm, dur, path ->
                vm.publishRecordedAudio(activeTopic.id, tEn, tAm, dur, path)
            },
            onImportAudioUri = { tEn, tAm, uri, dur ->
                vm.importAndPublishAudio(activeTopic.id, tEn, tAm, uri, dur)
            },
            onMarkAudioListened = { audioId, listened -> vm.setAudioListened(audioId, listened) },
            onDeleteAudio = { audioId -> vm.deleteAudioTeaching(audioId) },
            onSaveNote = { content -> vm.saveStudyNote(activeTopic.id, content) }
        )
        return
    }

    // 4. Main Shell (Access Gate / Pending Approval / Approved App)
    val pendingCount = users.count { it.approvalStatus == ApprovalStatus.PENDING.name }
    val flaggedCount = allAttempts.count { it.status == AttemptStatus.BLOCKED_VIOLATION.name }

    val navItems = buildList {
        add(Triple(MainTab.HOME, strings.navHome, Icons.Outlined.Home))
        add(Triple(MainTab.STUDY, strings.navStudy, Icons.AutoMirrored.Outlined.MenuBook))
        add(Triple(MainTab.COMMUNITY, strings.navCommunity, Icons.Outlined.Forum))
        add(Triple(MainTab.EXAMS, strings.navExams, Icons.Outlined.Quiz))
        if (isAdminView) {
            add(Triple(MainTab.ADMIN, strings.navAdmin, Icons.Outlined.AdminPanelSettings))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp && user != null && isApproved

        Scaffold(
            topBar = {
                CovenantTopBar(
                    isAdminView = isAdminView,
                    showRoleAndSignOut = user != null && isApproved,
                    onToggleLanguage = { vm.toggleLanguage() },
                    onToggleDemoRole = { vm.toggleDemoRole() },
                    onSignOut = {
                        audioPlayer.stop()
                        activeTopicId = null
                        activeDocumentId = null
                        activeProctoredExamId = null
                        selectedTab = MainTab.HOME
                        vm.signOut()
                    }
                )
            },
            bottomBar = {
                if (!useNavRail && user != null && isApproved) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (tab, label, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.height(12.dp))
                        navItems.forEach { (tab, label, icon) ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        user == null -> {
                            AccessGateScreen(
                                errorKey = gateErrorKey,
                                onClearError = { vm.clearGateError() },
                                onRegisterWithInvite = { n, e, c -> vm.registerWithInviteCode(n, e, c) },
                                onSignInByEmail = { e -> vm.signInByEmail(e) },
                                onEnterDemoAs = { role -> vm.enterDemoAs(role) }
                            )
                        }

                        !isApproved -> {
                            PendingApprovalScreen(
                                user = user,
                                onSignOut = { vm.signOut() },
                                onDemoApproveNow = { vm.enterDemoAs(UserRole.ADMIN) }
                            )
                        }

                        else -> {
                            when (selectedTab) {
                                MainTab.HOME -> HomeDashboardScreen(
                                    userName = user.fullName,
                                    isAdminView = isAdminView,
                                    devotional = devotional,
                                    progress = progress,
                                    topics = topics,
                                    pendingCount = pendingCount,
                                    flaggedCount = flaggedCount,
                                    onOpenTopic = { topic -> activeTopicId = topic.id },
                                    onOpenStudyTab = { selectedTab = MainTab.STUDY },
                                    onOpenAdminTab = { selectedTab = MainTab.ADMIN },
                                    onUpdateDevotional = { rEn, rAm, vEn, vAm, fEn, fAm ->
                                        vm.updateDevotional(rEn, rAm, vEn, vAm, fEn, fAm)
                                    }
                                )

                                MainTab.STUDY -> CurriculumScreen(
                                    topics = topics,
                                    documents = documents,
                                    audioTeachings = audios,
                                    isAdminView = isAdminView,
                                    onOpenTopic = { topic -> activeTopicId = topic.id },
                                    onCreateTopic = { tEn, tAm, dEn, dAm ->
                                        vm.createTopic(tEn, tAm, dEn, dAm)
                                    }
                                )

                                MainTab.COMMUNITY -> CommunityScreen(
                                    currentUser = user,
                                    isAdminView = isAdminView,
                                    topics = topics,
                                    chatMessages = chatMessages,
                                    liveParticipants = liveParticipants,
                                    liveQaMessages = liveQa,
                                    prayerRequests = prayers,
                                    onSendChatMessage = { ch, txt -> vm.sendChatMessage(ch, txt) },
                                    onTogglePinChat = { id, pin -> vm.togglePinMessage(id, pin) },
                                    onDeleteChat = { id -> vm.deleteChatMessage(id) },
                                    onJoinLiveRoom = { vm.joinLiveRoom() },
                                    onLeaveLiveRoom = { vm.leaveLiveRoom() },
                                    onSetParticipantMuted = { id, m -> vm.setParticipantMuted(id, m) },
                                    onMuteAllStudents = { vm.muteAllStudents() },
                                    onSetHandRaised = { id, r -> vm.setHandRaised(id, r) },
                                    onPromoteSpeaker = { id, spk -> vm.promoteToSpeaker(id, spk) },
                                    onPostLiveQa = { txt, isQ -> vm.postLiveQa(txt, isQ) },
                                    onAnswerLiveQa = { id, ans -> vm.answerLiveQa(id, ans) },
                                    onPostPrayer = { txt, anon -> vm.postPrayerRequest(txt, anon) },
                                    onPrayForRequest = { id -> vm.prayForRequest(id) },
                                    onMarkPrayerAnswered = { id, note -> vm.markPrayerAnswered(id, note) }
                                )

                                MainTab.EXAMS -> ExamsScreen(
                                    exams = exams,
                                    questions = allQuestions,
                                    attempts = allAttempts,
                                    topics = topics,
                                    currentUser = user,
                                    isAdminView = isAdminView,
                                    onStartProctoredExam = { exam -> activeProctoredExamId = exam.id },
                                    onCreateExam = { tId, tEn, tAm, dur, pass, qs ->
                                        vm.createExamWithQuestions(tId, tEn, tAm, dur, pass, qs)
                                    }
                                )

                                MainTab.ADMIN -> AdminDashboardScreen(
                                    users = users,
                                    inviteCodes = inviteCodes,
                                    attempts = allAttempts,
                                    onCreateInviteCode = { lbl, max -> vm.createInviteCode(lbl, max) },
                                    onRevokeInviteCode = { id, rev -> vm.revokeInviteCode(id, rev) },
                                    onApproveUser = { uid -> vm.approveUser(uid) },
                                    onRejectUser = { uid -> vm.rejectUser(uid) },
                                    onClearFlaggedAttempt = { attId -> vm.clearFlaggedAttempt(attId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
