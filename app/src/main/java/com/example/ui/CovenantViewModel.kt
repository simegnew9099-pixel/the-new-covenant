package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.*
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.AppPreferences
import com.example.data.repository.CovenantRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

data class StudyProgressSummary(
    val completedDocs: Int = 0,
    val totalDocs: Int = 0,
    val listenedAudio: Int = 0,
    val totalAudio: Int = 0,
    val passedExams: Int = 0,
    val totalExams: Int = 0
)

class CovenantViewModel(
    private val repository: CovenantRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    val language: StateFlow<AppLanguage> = preferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.EN)

    private val _demoRoleOverride = MutableStateFlow<UserRole?>(null)
    val demoRoleOverride: StateFlow<UserRole?> = _demoRoleOverride.asStateFlow()

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val currentUser: StateFlow<UserEntity?> = preferences.activeUserIdFlow
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) flowOf(null)
            else repository.observeUser(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val effectiveRole: StateFlow<UserRole> = combine(currentUser, _demoRoleOverride) { user, override ->
        override ?: when (user?.role) {
            UserRole.ADMIN.name -> UserRole.ADMIN
            else -> UserRole.STUDENT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserRole.STUDENT)

    val isAdminView: StateFlow<Boolean> = effectiveRole
        .map { it == UserRole.ADMIN }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val dailyDevotional: StateFlow<DevotionalEntity?> = repository.dailyDevotional
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val topics: StateFlow<List<TopicEntity>> = repository.topics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<DocumentEntity>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioTeachings: StateFlow<List<AudioTeachingEntity>> = repository.audioTeachings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val studyNotes: StateFlow<List<StudyNoteEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList())
            else repository.observeStudyNotes(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inviteCodes: StateFlow<List<InviteCodeEntity>> = repository.inviteCodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveParticipants: StateFlow<List<LiveParticipantEntity>> = repository.liveParticipants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveQaMessages: StateFlow<List<LiveQaMessageEntity>> = repository.liveQaMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prayerRequests: StateFlow<List<PrayerRequestEntity>> = repository.prayerRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.exams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuestions: StateFlow<List<ExamQuestionEntity>> = repository.allQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttempts: StateFlow<List<ExamAttemptEntity>> = repository.allAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressSummary: StateFlow<StudyProgressSummary> = combine(
        documents, audioTeachings, exams, allAttempts, currentUser
    ) { docs, audios, examList, attempts, user ->
        val passedIds = attempts
            .filter { (user == null || it.studentId == user.id) && it.passed }
            .map { it.examId }
            .toSet()
        StudyProgressSummary(
            completedDocs = docs.count { it.isCompleted },
            totalDocs = docs.size,
            listenedAudio = audios.count { it.isListened },
            totalAudio = audios.size,
            passedExams = passedIds.size,
            totalExams = examList.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudyProgressSummary())

    private val _gateErrorKey = MutableStateFlow<String?>(null)
    val gateErrorKey: StateFlow<String?> = _gateErrorKey.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch { preferences.toggleLanguage() }
    }

    fun toggleDemoRole() {
        val next = if (effectiveRole.value == UserRole.ADMIN) UserRole.STUDENT else UserRole.ADMIN
        _demoRoleOverride.value = next
    }

    fun enterDemoAs(role: UserRole) {
        viewModelScope.launch {
            _gateErrorKey.value = null
            _demoRoleOverride.value = role
            val targetId = if (role == UserRole.ADMIN) "admin_teacher" else "student_hanna"
            preferences.setActiveUserId(targetId)
        }
    }

    fun clearGateError() {
        _gateErrorKey.value = null
    }

    fun registerWithInviteCode(fullName: String, email: String, code: String) {
        viewModelScope.launch {
            _gateErrorKey.value = null
            _demoRoleOverride.value = null
            val res = repository.registerWithInviteCode(fullName, email, code)
            res.onSuccess { user ->
                preferences.setActiveUserId(user.id)
            }.onFailure { err ->
                _gateErrorKey.value = err.message ?: "INVALID_CODE"
            }
        }
    }

    fun signInByEmail(email: String) {
        viewModelScope.launch {
            _gateErrorKey.value = null
            _demoRoleOverride.value = null
            val res = repository.signInByEmail(email)
            res.onSuccess { user ->
                preferences.setActiveUserId(user.id)
            }.onFailure { err ->
                _gateErrorKey.value = err.message ?: "USER_NOT_FOUND"
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _demoRoleOverride.value = null
            _gateErrorKey.value = null
            preferences.setActiveUserId(null)
        }
    }

    // Admin actions
    fun createInviteCode(label: String, maxUses: Int) {
        viewModelScope.launch { repository.createInviteCode(label, maxUses) }
    }

    fun revokeInviteCode(id: String, revoked: Boolean) {
        viewModelScope.launch { repository.revokeInviteCode(id, revoked) }
    }

    fun approveUser(userId: String) {
        viewModelScope.launch { repository.approveUser(userId) }
    }

    fun rejectUser(userId: String) {
        viewModelScope.launch { repository.rejectUser(userId) }
    }

    fun updateDevotional(
        verseRefEn: String,
        verseRefAm: String,
        verseTextEn: String,
        verseTextAm: String,
        reflectionEn: String,
        reflectionAm: String
    ) {
        viewModelScope.launch {
            repository.updateDevotional(verseRefEn, verseRefAm, verseTextEn, verseTextAm, reflectionEn, reflectionAm)
        }
    }

    // Curriculum actions
    fun createTopic(titleEn: String, titleAm: String, descEn: String, descAm: String) {
        viewModelScope.launch { repository.createTopic(titleEn, titleAm, descEn, descAm) }
    }

    fun addStudyDocument(
        topicId: String,
        titleEn: String,
        titleAm: String,
        category: String,
        contentEn: String,
        contentAm: String,
        sourcePdfUri: Uri? = null
    ) {
        viewModelScope.launch {
            repository.addStudyDocument(topicId, titleEn, titleAm, category, contentEn, contentAm, sourcePdfUri)
        }
    }

    fun toggleDocumentCompleted(docId: String, completed: Boolean) {
        viewModelScope.launch { repository.toggleDocumentCompleted(docId, completed) }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch { repository.deleteDocument(docId) }
    }

    fun publishRecordedAudio(
        topicId: String,
        titleEn: String,
        titleAm: String,
        durationSec: Int,
        filePath: String
    ) {
        val speaker = currentUser.value?.fullName ?: "Pastor Dawit Tesfaye"
        viewModelScope.launch {
            repository.publishAudioTeaching(topicId, titleEn, titleAm, speaker, durationSec, filePath)
        }
    }

    fun importAndPublishAudio(
        topicId: String,
        titleEn: String,
        titleAm: String,
        uri: Uri,
        durationSec: Int
    ) {
        val speaker = currentUser.value?.fullName ?: "Pastor Dawit Tesfaye"
        viewModelScope.launch {
            val file: File? = repository.importAudioFromUri(uri)
            if (file != null) {
                repository.publishAudioTeaching(topicId, titleEn, titleAm, speaker, durationSec, file.absolutePath)
            }
        }
    }

    fun setAudioListened(audioId: String, listened: Boolean) {
        viewModelScope.launch { repository.setAudioListened(audioId, listened) }
    }

    fun deleteAudioTeaching(audioId: String) {
        viewModelScope.launch { repository.deleteAudioTeaching(audioId) }
    }

    fun saveStudyNote(topicId: String, content: String) {
        val uid = currentUser.value?.id ?: return
        viewModelScope.launch { repository.saveStudyNote(topicId, uid, content) }
    }

    // Community & Live Voice Room actions
    fun sendChatMessage(channelId: String, text: String) {
        val user = currentUser.value ?: return
        val roleAdjusted = user.copy(role = effectiveRole.value.name)
        viewModelScope.launch { repository.sendChatMessage(channelId, roleAdjusted, text) }
    }

    fun togglePinMessage(id: String, pinned: Boolean) {
        viewModelScope.launch { repository.togglePinMessage(id, pinned) }
    }

    fun deleteChatMessage(id: String) {
        viewModelScope.launch { repository.deleteChatMessage(id) }
    }

    fun joinLiveRoom() {
        val user = currentUser.value ?: return
        val roleAdjusted = user.copy(role = effectiveRole.value.name)
        viewModelScope.launch { repository.joinLiveRoom(roleAdjusted) }
    }

    fun leaveLiveRoom() {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.leaveLiveRoom(user.id) }
    }

    fun setParticipantMuted(id: String, muted: Boolean) {
        viewModelScope.launch { repository.setParticipantMuted(id, muted) }
    }

    fun muteAllStudents() {
        viewModelScope.launch { repository.muteAllStudents() }
    }

    fun setHandRaised(id: String, raised: Boolean) {
        viewModelScope.launch { repository.setHandRaised(id, raised) }
    }

    fun promoteToSpeaker(id: String, isSpeaker: Boolean) {
        viewModelScope.launch { repository.promoteToSpeaker(id, isSpeaker) }
    }

    fun postLiveQa(text: String, isQuestion: Boolean) {
        val user = currentUser.value ?: return
        val roleAdjusted = user.copy(role = effectiveRole.value.name)
        viewModelScope.launch { repository.postLiveQa(roleAdjusted, text, isQuestion) }
    }

    fun answerLiveQa(id: String, answerText: String) {
        viewModelScope.launch { repository.answerLiveQa(id, answerText) }
    }

    fun postPrayerRequest(text: String, isAnonymous: Boolean) {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.postPrayerRequest(user, text, isAnonymous) }
    }

    fun prayForRequest(id: String) {
        viewModelScope.launch { repository.prayForRequest(id) }
    }

    fun markPrayerAnswered(id: String, praiseNote: String) {
        viewModelScope.launch { repository.markPrayerAnswered(id, praiseNote) }
    }

    // Exams
    fun createExamWithQuestions(
        topicId: String,
        titleEn: String,
        titleAm: String,
        durationMinutes: Int,
        passingPercent: Int,
        questions: List<ExamQuestionEntity>
    ) {
        viewModelScope.launch {
            repository.createExamWithQuestions(topicId, titleEn, titleAm, durationMinutes, passingPercent, questions)
        }
    }

    fun submitExamAttempt(attempt: ExamAttemptEntity) {
        viewModelScope.launch { repository.submitExamAttempt(attempt) }
    }

    fun clearFlaggedAttempt(attemptId: String) {
        viewModelScope.launch { repository.clearFlaggedAttempt(attemptId) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appCtx = context.applicationContext
                val db = AppDatabase.getInstance(appCtx)
                val repo = CovenantRepository(appCtx, db)
                val prefs = AppPreferences(appCtx)
                return CovenantViewModel(repo, prefs) as T
            }
        }
    }
}
