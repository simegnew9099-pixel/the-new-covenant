package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole { ADMIN, STUDENT }

enum class ApprovalStatus { PENDING, APPROVED, REJECTED }

enum class QuestionType { MCQ, TRUE_FALSE, SHORT_ANSWER }

enum class AttemptStatus { COMPLETED, BLOCKED_VIOLATION }

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val role: String = UserRole.STUDENT.name,
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val invitedByCode: String = "",
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "invite_codes")
data class InviteCodeEntity(
    @PrimaryKey val id: String,
    val code: String,
    val label: String,
    val maxUses: Int = 1,
    val usedCount: Int = 0,
    val isRevoked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "devotionals")
data class DevotionalEntity(
    @PrimaryKey val id: String = "daily_devotional",
    val verseRefEn: String,
    val verseRefAm: String,
    val verseTextEn: String,
    val verseTextAm: String,
    val reflectionEn: String,
    val reflectionAm: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAm: String,
    val descriptionEn: String,
    val descriptionAm: String,
    val iconKey: String = "book",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val titleEn: String,
    val titleAm: String,
    val category: String = "Study Guide",
    val contentEn: String,
    val contentAm: String,
    val pdfFilePath: String? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audio_teachings")
data class AudioTeachingEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val titleEn: String,
    val titleAm: String,
    val speaker: String,
    val durationSec: Int,
    val filePath: String,
    val isListened: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNoteEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val userId: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val channelId: String, // "general" or topicId
    val senderId: String,
    val senderName: String,
    val senderRole: String,
    val messageText: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "live_participants")
data class LiveParticipantEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val role: String,
    val isSpeaker: Boolean = false,
    val isMuted: Boolean = true,
    val handRaised: Boolean = false,
    val isSpeakingNow: Boolean = false
)

@Entity(tableName = "live_qa_messages")
data class LiveQaMessageEntity(
    @PrimaryKey val id: String,
    val senderName: String,
    val senderRole: String,
    val text: String,
    val isQuestion: Boolean = false,
    val isAnswered: Boolean = false,
    val answerText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "prayer_requests")
data class PrayerRequestEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val isAnonymous: Boolean = false,
    val requestText: String,
    val prayCount: Int = 0,
    val isAnswered: Boolean = false,
    val praiseNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val titleEn: String,
    val titleAm: String,
    val durationMinutes: Int = 15,
    val passingPercent: Int = 70,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_questions")
data class ExamQuestionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val questionType: String = QuestionType.MCQ.name,
    val promptEn: String,
    val promptAm: String,
    val optionAEn: String = "",
    val optionAAm: String = "",
    val optionBEn: String = "",
    val optionBAm: String = "",
    val optionCEn: String = "",
    val optionCAm: String = "",
    val optionDEn: String = "",
    val optionDAm: String = "",
    val correctAnswer: String, // "A"/"B"/"C"/"D", "TRUE"/"FALSE", or expected short answer keyword(s)
    val sortOrder: Int = 0
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val examTitleEn: String,
    val examTitleAm: String,
    val studentId: String,
    val studentName: String,
    val scorePercent: Int,
    val passed: Boolean,
    val status: String = AttemptStatus.COMPLETED.name,
    val violationCount: Int = 0,
    val violationReason: String = "",
    val submittedAt: Long = System.currentTimeMillis()
)
