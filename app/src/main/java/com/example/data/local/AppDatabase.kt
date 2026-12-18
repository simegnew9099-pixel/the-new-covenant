package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*

@Database(
    entities = [
        UserEntity::class,
        InviteCodeEntity::class,
        DevotionalEntity::class,
        TopicEntity::class,
        DocumentEntity::class,
        AudioTeachingEntity::class,
        StudyNoteEntity::class,
        ChatMessageEntity::class,
        LiveParticipantEntity::class,
        LiveQaMessageEntity::class,
        PrayerRequestEntity::class,
        ExamEntity::class,
        ExamQuestionEntity::class,
        ExamAttemptEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun inviteCodeDao(): InviteCodeDao
    abstract fun devotionalDao(): DevotionalDao
    abstract fun curriculumDao(): CurriculumDao
    abstract fun communityDao(): CommunityDao
    abstract fun examDao(): ExamDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "the_new_covenant_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
