package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseSeeder
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class CovenantRepository(private val context: Context, private val db: AppDatabase) {

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(context, db)
    }

    // Users & Invite Gate
    val allUsers: Flow<List<UserEntity>> = db.userDao().observeAllUsers()
    val inviteCodes: Flow<List<InviteCodeEntity>> = db.inviteCodeDao().observeInviteCodes()
    fun observeUser(id: String): Flow<UserEntity?> = db.userDao().observeUser(id)

    suspend fun registerWithInviteCode(
        fullName: String,
        email: String,
        code: String
    ): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanCode = code.trim().uppercase()
        if (cleanName.isBlank() || cleanEmail.isBlank() || cleanCode.isBlank()) {
            return Result.failure(IllegalArgumentException("ALL_FIELDS_REQUIRED"))
        }
        val existing = db.userDao().getUserByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalStateException("EMAIL_EXISTS"))
        }
        val invite = db.inviteCodeDao().findByCode(cleanCode)
            ?: return Result.failure(IllegalArgumentException("INVALID_CODE"))
        if (invite.isRevoked || invite.usedCount >= invite.maxUses) {
            return Result.failure(IllegalStateException("CODE_EXHAUSTED"))
        }
        db.inviteCodeDao().incrementUsedCount(invite.id)
        val user = UserEntity(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            fullName = cleanName,
            email = cleanEmail,
            role = UserRole.STUDENT.name,
            approvalStatus = ApprovalStatus.PENDING.name,
            invitedByCode = invite.code
        )
        db.userDao().upsertUser(user)
        return Result.success(user)
    }

    suspend fun signInByEmail(email: String): Result<UserEntity> {
        val user = db.userDao().getUserByEmail(email.trim())
            ?: return Result.failure(IllegalArgumentException("USER_NOT_FOUND"))
        return Result.success(user)
    }

    suspend fun getUserById(id: String): UserEntity? = db.userDao().getUserById(id)

    suspend fun createInviteCode(label: String, maxUses: Int): InviteCodeEntity {
        val suffix = UUID.randomUUID().toString().take(4).uppercase()
        val code = "NC-$suffix-${(100..999).random()}"
        val entity = InviteCodeEntity(
            id = "inv_${UUID.randomUUID().toString().take(8)}",
            code = code,
            label = label.ifBlank { "Student Invite" },
            maxUses = maxUses.coerceIn(1, 500)
        )
        db.inviteCodeDao().upsertInviteCode(entity)
        return entity
    }

    suspend fun revokeInviteCode(id: String, revoked: Boolean) = db.inviteCodeDao().setRevoked(id, revoked)

    suspend fun approveUser(userId: String) = db.userDao().updateApprovalStatus(userId, ApprovalStatus.APPROVED.name)

    suspend fun rejectUser(userId: String) = db.userDao().updateApprovalStatus(userId, ApprovalStatus.REJECTED.name)

    // Devotional
    val dailyDevotional: Flow<DevotionalEntity?> = db.devotionalDao().observeDailyDevotional()

    suspend fun updateDevotional(
        verseRefEn: String,
        verseRefAm: String,
        verseTextEn: String,
        verseTextAm: String,
        reflectionEn: String,
        reflectionAm: String
    ) {
        db.devotionalDao().upsertDevotional(
            DevotionalEntity(
                verseRefEn = verseRefEn,
                verseRefAm = verseRefAm,
                verseTextEn = verseTextEn,
                verseTextAm = verseTextAm,
                reflectionEn = reflectionEn,
                reflectionAm = reflectionAm,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Curriculum
    val topics: Flow<List<TopicEntity>> = db.curriculumDao().observeTopics()
    val documents: Flow<List<DocumentEntity>> = db.curriculumDao().observeAllDocuments()
    val audioTeachings: Flow<List<AudioTeachingEntity>> = db.curriculumDao().observeAllAudioTeachings()
    fun observeStudyNotes(userId: String): Flow<List<StudyNoteEntity>> =
        db.curriculumDao().observeStudyNotesForUser(userId)

    suspend fun createTopic(titleEn: String, titleAm: String, descEn: String, descAm: String) {
        db.curriculumDao().upsertTopic(
            TopicEntity(
                id = "topic_${UUID.randomUUID().toString().take(8)}",
                titleEn = titleEn.trim(),
                titleAm = titleAm.trim().ifBlank { titleEn.trim() },
                descriptionEn = descEn.trim(),
                descriptionAm = descAm.trim().ifBlank { descEn.trim() },
                iconKey = "book",
                sortOrder = 99
            )
        )
    }

    suspend fun addStudyDocument(
        topicId: String,
        titleEn: String,
        titleAm: String,
        category: String,
        contentEn: String,
        contentAm: String,
        sourcePdfUri: Uri? = null
    ) = withContext(Dispatchers.IO) {
        var storedPdfPath: String? = null
        if (sourcePdfUri != null) {
            val docsDir = File(context.filesDir, "documents").apply { mkdirs() }
            val dest = File(docsDir, "doc_${UUID.randomUUID().toString().take(8)}.pdf")
            context.contentResolver.openInputStream(sourcePdfUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0) {
                storedPdfPath = dest.absolutePath
            }
        }
        db.curriculumDao().upsertDocument(
            DocumentEntity(
                id = "doc_${UUID.randomUUID().toString().take(8)}",
                topicId = topicId,
                titleEn = titleEn.trim(),
                titleAm = titleAm.trim().ifBlank { titleEn.trim() },
                category = category.ifBlank { if (storedPdfPath != null) "PDF" else "Study Guide" },
                contentEn = contentEn,
                contentAm = contentAm.ifBlank { contentEn },
                pdfFilePath = storedPdfPath
            )
        )
    }

    suspend fun toggleDocumentCompleted(docId: String, completed: Boolean) =
        db.curriculumDao().setDocumentCompleted(docId, completed)

    suspend fun deleteDocument(docId: String) = db.curriculumDao().deleteDocument(docId)

    suspend fun publishAudioTeaching(
        topicId: String,
        titleEn: String,
        titleAm: String,
        speaker: String,
        durationSec: Int,
        sourceFilePath: String
    ) {
        db.curriculumDao().upsertAudioTeaching(
            AudioTeachingEntity(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                topicId = topicId,
                titleEn = titleEn.trim(),
                titleAm = titleAm.trim().ifBlank { titleEn.trim() },
                speaker = speaker,
                durationSec = durationSec.coerceAtLeast(1),
                filePath = sourceFilePath
            )
        )
    }

    suspend fun importAudioFromUri(uri: Uri): File? = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "teachings").apply { mkdirs() }
        val dest = File(dir, "upload_${UUID.randomUUID().toString().take(8)}.m4a")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        if (dest.exists() && dest.length() > 0) dest else null
    }

    suspend fun setAudioListened(audioId: String, listened: Boolean) =
        db.curriculumDao().setAudioListened(audioId, listened)

    suspend fun deleteAudioTeaching(audioId: String) = db.curriculumDao().deleteAudioTeaching(audioId)

    suspend fun saveStudyNote(topicId: String, userId: String, content: String) {
        db.curriculumDao().upsertStudyNote(
            StudyNoteEntity(
                id = "note_${userId}_${topicId}",
                topicId = topicId,
                userId = userId,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // Community & Live Room
    val chatMessages: Flow<List<ChatMessageEntity>> = db.communityDao().observeAllChatMessages()
    val liveParticipants: Flow<List<LiveParticipantEntity>> = db.communityDao().observeLiveParticipants()
    val liveQaMessages: Flow<List<LiveQaMessageEntity>> = db.communityDao().observeLiveQaMessages()
    val prayerRequests: Flow<List<PrayerRequestEntity>> = db.communityDao().observePrayerRequests()

    suspend fun sendChatMessage(channelId: String, user: UserEntity, text: String) {
        if (text.isBlank()) return
        db.communityDao().insertChatMessage(
            ChatMessageEntity(
                id = "chat_${UUID.randomUUID().toString().take(8)}",
                channelId = channelId,
                senderId = user.id,
                senderName = user.fullName,
                senderRole = user.role,
                messageText = text.trim()
            )
        )
    }

    suspend fun togglePinMessage(id: String, pinned: Boolean) = db.communityDao().setMessagePinned(id, pinned)
    suspend fun deleteChatMessage(id: String) = db.communityDao().deleteChatMessage(id)

    suspend fun joinLiveRoom(user: UserEntity) {
        db.communityDao().upsertLiveParticipant(
            LiveParticipantEntity(
                id = "self_${user.id}",
                displayName = user.fullName,
                role = user.role,
                isSpeaker = user.role == UserRole.ADMIN.name,
                isMuted = user.role != UserRole.ADMIN.name,
                handRaised = false,
                isSpeakingNow = false
            )
        )
    }

    suspend fun leaveLiveRoom(userId: String) = db.communityDao().removeLiveParticipant("self_$userId")
    suspend fun setParticipantMuted(id: String, muted: Boolean) = db.communityDao().setParticipantMuted(id, muted)
    suspend fun muteAllStudents() = db.communityDao().muteAllStudents()
    suspend fun setHandRaised(id: String, raised: Boolean) = db.communityDao().setHandRaised(id, raised)
    suspend fun promoteToSpeaker(id: String, isSpeaker: Boolean) = db.communityDao().setParticipantSpeaker(id, isSpeaker)

    suspend fun postLiveQa(user: UserEntity, text: String, isQuestion: Boolean) {
        if (text.isBlank()) return
        db.communityDao().upsertLiveQaMessage(
            LiveQaMessageEntity(
                id = "qa_${UUID.randomUUID().toString().take(8)}",
                senderName = user.fullName,
                senderRole = user.role,
                text = text.trim(),
                isQuestion = isQuestion
            )
        )
    }

    suspend fun answerLiveQa(id: String, answerText: String) {
        if (answerText.isBlank()) return
        db.communityDao().markQaAnswered(id, answerText.trim())
    }

    suspend fun postPrayerRequest(user: UserEntity, text: String, isAnonymous: Boolean) {
        if (text.isBlank()) return
        db.communityDao().upsertPrayerRequest(
            PrayerRequestEntity(
                id = "pray_${UUID.randomUUID().toString().take(8)}",
                authorId = user.id,
                authorName = if (isAnonymous) "Anonymous / ስም አልተገለጸም" else user.fullName,
                isAnonymous = isAnonymous,
                requestText = text.trim()
            )
        )
    }

    suspend fun prayForRequest(id: String) = db.communityDao().incrementPrayCount(id)
    suspend fun markPrayerAnswered(id: String, praiseNote: String) =
        db.communityDao().markPrayerAnswered(id, praiseNote.trim())

    // Exams
    val exams: Flow<List<ExamEntity>> = db.examDao().observeExams()
    val allQuestions: Flow<List<ExamQuestionEntity>> = db.examDao().observeAllQuestions()
    val allAttempts: Flow<List<ExamAttemptEntity>> = db.examDao().observeAllAttempts()

    suspend fun createExamWithQuestions(
        topicId: String,
        titleEn: String,
        titleAm: String,
        durationMinutes: Int,
        passingPercent: Int,
        questions: List<ExamQuestionEntity>
    ) {
        val examId = "exam_${UUID.randomUUID().toString().take(8)}"
        db.examDao().upsertExam(
            ExamEntity(
                id = examId,
                topicId = topicId,
                titleEn = titleEn.trim(),
                titleAm = titleAm.trim().ifBlank { titleEn.trim() },
                durationMinutes = durationMinutes.coerceIn(1, 180),
                passingPercent = passingPercent.coerceIn(1, 100)
            )
        )
        db.examDao().upsertQuestions(
            questions.mapIndexed { idx, q ->
                q.copy(id = "q_${UUID.randomUUID().toString().take(8)}", examId = examId, sortOrder = idx + 1)
            }
        )
    }

    suspend fun submitExamAttempt(attempt: ExamAttemptEntity) = db.examDao().insertAttempt(attempt)
    suspend fun clearFlaggedAttempt(attemptId: String) = db.examDao().deleteAttempt(attemptId)
}
