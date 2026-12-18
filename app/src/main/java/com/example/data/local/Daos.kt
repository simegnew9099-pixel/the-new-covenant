package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY joinedAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("UPDATE users SET approvalStatus = :status WHERE id = :userId")
    suspend fun updateApprovalStatus(userId: String, status: String)

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun updateUserRole(userId: String, role: String)
}

@Dao
interface InviteCodeDao {
    @Query("SELECT * FROM invite_codes ORDER BY createdAt DESC")
    fun observeInviteCodes(): Flow<List<InviteCodeEntity>>

    @Query("SELECT * FROM invite_codes WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun findByCode(code: String): InviteCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInviteCode(inviteCode: InviteCodeEntity)

    @Query("UPDATE invite_codes SET usedCount = usedCount + 1 WHERE id = :id")
    suspend fun incrementUsedCount(id: String)

    @Query("UPDATE invite_codes SET isRevoked = :revoked WHERE id = :id")
    suspend fun setRevoked(id: String, revoked: Boolean)
}

@Dao
interface DevotionalDao {
    @Query("SELECT * FROM devotionals WHERE id = 'daily_devotional' LIMIT 1")
    fun observeDailyDevotional(): Flow<DevotionalEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevotional(devotional: DevotionalEntity)
}

@Dao
interface CurriculumDao {
    @Query("SELECT * FROM topics ORDER BY sortOrder ASC, createdAt ASC")
    fun observeTopics(): Flow<List<TopicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopic(topic: TopicEntity)

    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: DocumentEntity)

    @Query("UPDATE documents SET isCompleted = :completed WHERE id = :docId")
    suspend fun setDocumentCompleted(docId: String, completed: Boolean)

    @Query("DELETE FROM documents WHERE id = :docId")
    suspend fun deleteDocument(docId: String)

    @Query("SELECT * FROM audio_teachings ORDER BY createdAt DESC")
    fun observeAllAudioTeachings(): Flow<List<AudioTeachingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioTeaching(audio: AudioTeachingEntity)

    @Query("UPDATE audio_teachings SET isListened = :listened WHERE id = :audioId")
    suspend fun setAudioListened(audioId: String, listened: Boolean)

    @Query("DELETE FROM audio_teachings WHERE id = :audioId")
    suspend fun deleteAudioTeaching(audioId: String)

    @Query("SELECT * FROM study_notes WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeStudyNotesForUser(userId: String): Flow<List<StudyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyNote(note: StudyNoteEntity)
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeAllChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET isPinned = :pinned WHERE id = :messageId")
    suspend fun setMessagePinned(messageId: String, pinned: Boolean)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteChatMessage(messageId: String)

    @Query("SELECT * FROM live_participants ORDER BY isSpeaker DESC, handRaised DESC, displayName ASC")
    fun observeLiveParticipants(): Flow<List<LiveParticipantEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveParticipant(participant: LiveParticipantEntity)

    @Query("UPDATE live_participants SET isMuted = :muted WHERE id = :id")
    suspend fun setParticipantMuted(id: String, muted: Boolean)

    @Query("UPDATE live_participants SET isMuted = 1 WHERE role != 'ADMIN'")
    suspend fun muteAllStudents()

    @Query("UPDATE live_participants SET handRaised = :raised WHERE id = :id")
    suspend fun setHandRaised(id: String, raised: Boolean)

    @Query("UPDATE live_participants SET isSpeaker = :isSpeaker, handRaised = 0 WHERE id = :id")
    suspend fun setParticipantSpeaker(id: String, isSpeaker: Boolean)

    @Query("DELETE FROM live_participants WHERE id = :id")
    suspend fun removeLiveParticipant(id: String)

    @Query("SELECT * FROM live_qa_messages ORDER BY createdAt ASC")
    fun observeLiveQaMessages(): Flow<List<LiveQaMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveQaMessage(msg: LiveQaMessageEntity)

    @Query("UPDATE live_qa_messages SET isAnswered = 1, answerText = :answerText WHERE id = :id")
    suspend fun markQaAnswered(id: String, answerText: String)

    @Query("SELECT * FROM prayer_requests ORDER BY createdAt DESC")
    fun observePrayerRequests(): Flow<List<PrayerRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerRequest(prayer: PrayerRequestEntity)

    @Query("UPDATE prayer_requests SET prayCount = prayCount + 1 WHERE id = :id")
    suspend fun incrementPrayCount(id: String)

    @Query("UPDATE prayer_requests SET isAnswered = 1, praiseNote = :praiseNote WHERE id = :id")
    suspend fun markPrayerAnswered(id: String, praiseNote: String)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY createdAt DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: ExamEntity)

    @Query("SELECT * FROM exam_questions ORDER BY sortOrder ASC")
    fun observeAllQuestions(): Flow<List<ExamQuestionEntity>>

    @Query("SELECT * FROM exam_questions WHERE examId = :examId ORDER BY sortOrder ASC")
    suspend fun getQuestionsForExam(examId: String): List<ExamQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<ExamQuestionEntity>)

    @Query("SELECT * FROM exam_attempts ORDER BY submittedAt DESC")
    fun observeAllAttempts(): Flow<List<ExamAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: ExamAttemptEntity)

    @Query("DELETE FROM exam_attempts WHERE id = :attemptId")
    suspend fun deleteAttempt(attemptId: String)
}
