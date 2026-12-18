package com.example.data.local

import android.content.Context
import com.example.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object DatabaseSeeder {

    suspend fun seedIfEmpty(context: Context, db: AppDatabase) = withContext(Dispatchers.IO) {
        val existingUsers = db.userDao().observeAllUsers().first()
        if (existingUsers.isNotEmpty()) return@withContext

        val now = System.currentTimeMillis()

        // 1. Seed Users (Admin, Approved Student, Pending Student)
        db.userDao().upsertUser(
            UserEntity(
                id = "admin_teacher",
                fullName = "Pastor Dawit Tesfaye",
                email = "dawit@newcovenant.org",
                role = UserRole.ADMIN.name,
                approvalStatus = ApprovalStatus.APPROVED.name,
                invitedByCode = "FOUNDER",
                joinedAt = now - 86_400_000L * 30
            )
        )
        db.userDao().upsertUser(
            UserEntity(
                id = "student_hanna",
                fullName = "Hanna Abebe",
                email = "hanna@newcovenant.org",
                role = UserRole.STUDENT.name,
                approvalStatus = ApprovalStatus.APPROVED.name,
                invitedByCode = "COVENANT-2026",
                joinedAt = now - 86_400_000L * 14
            )
        )
        db.userDao().upsertUser(
            UserEntity(
                id = "student_samuel",
                fullName = "Samuel Bekele",
                email = "samuel@newcovenant.org",
                role = UserRole.STUDENT.name,
                approvalStatus = ApprovalStatus.PENDING.name,
                invitedByCode = "COVENANT-2026",
                joinedAt = now - 3_600_000L * 4
            )
        )

        // 2. Seed Invite Codes
        db.inviteCodeDao().upsertInviteCode(
            InviteCodeEntity(
                id = "inv_1",
                code = "COVENANT-2026",
                label = "Spring Cohort / የጸደይ ክፍል",
                maxUses = 10,
                usedCount = 2,
                createdAt = now - 86_400_000L * 10
            )
        )
        db.inviteCodeDao().upsertInviteCode(
            InviteCodeEntity(
                id = "inv_2",
                code = "GRACE-777",
                label = "Single-Use Invite / የአንድ ጊዜ ጥሪ",
                maxUses = 1,
                usedCount = 0,
                createdAt = now - 86_400_000L * 2
            )
        )

        // 3. Seed Daily Devotional
        db.devotionalDao().upsertDevotional(
            DevotionalEntity(
                id = "daily_devotional",
                verseRefEn = "Hebrews 8:10",
                verseRefAm = "ዕብራውያን 8:10",
                verseTextEn = "\"I will put my laws in their minds and write them on their hearts. I will be their God, and they will be my people.\"",
                verseTextAm = "«ሕጌን በልቡናቸው አኖራለሁ በልባቸውም እጽፈዋለሁ፤ እኔም አምላክ እሆናቸዋለሁ እነርሱም ሕዝብ ይሆኑኛል።»",
                reflectionEn = "The New Covenant transforms obedience from an external checklist into an inward fellowship of grace and quiet renewal.",
                reflectionAm = "አዲሱ ኪዳን መታዘዝን ከውጫዊ ሕግ ወደ ውስጣዊ የጸጋ ሕብረትና የመንፈስ መታደስ ይለውጠዋል።",
                updatedAt = now
            )
        )

        // 4. Seed Topics
        val topics = listOf(
            TopicEntity(
                id = "topic_foundations",
                titleEn = "Foundations of Faith",
                titleAm = "የእምነት መሠረቶች",
                descriptionEn = "Core teachings on grace, the New Covenant, salvation, and life in the Spirit.",
                descriptionAm = "ስለ ጸጋ፣ አዲስ ኪዳን፣ ድነት እና በመንፈስ ስለሚኖር ሕይወት መሠረታዊ ትምህርቶች።",
                iconKey = "foundation",
                sortOrder = 1
            ),
            TopicEntity(
                id = "topic_history",
                titleEn = "Biblical History",
                titleAm = "የመጽሐፍ ቅዱስ ታሪክ",
                descriptionEn = "Tracing God's redemptive covenant from the patriarchs through the early church.",
                descriptionAm = "ከአበው ጀምሮ እስከ ቀዳሚዋ ቤተ ክርስቲያን ድረስ ያለውን የእግዚአብሔርን የመዳን ኪዳን ታሪክ መመርመር።",
                iconKey = "history",
                sortOrder = 2
            ),
            TopicEntity(
                id = "topic_prophetic",
                titleEn = "Prophetic Studies",
                titleAm = "የትንቢት ጥናቶች",
                descriptionEn = "Understanding Messianic promises, covenant fulfillment, and hope.",
                descriptionAm = "ስለ መሲሐዊ ተስፋዎች፣ የኪዳን ፍጻሜ እና ተስፋ ትምህርታዊ ጥናት።",
                iconKey = "prophetic",
                sortOrder = 3
            ),
            TopicEntity(
                id = "topic_prayer",
                titleEn = "Prayer & Devotion",
                titleAm = "ጸሎትና ቅድስና",
                descriptionEn = "Cultivating stillness, contemplative Scripture meditation, and faithful intercession.",
                descriptionAm = "ጸጥታን፣ የቅዱሳት መጻሕፍትን ማሰላሰል እና የጸሎት ሕይወትን ማሳደግ።",
                iconKey = "prayer",
                sortOrder = 4
            )
        )
        topics.forEach { db.curriculumDao().upsertTopic(it) }

        // 5. Seed Documents / Study Guides
        val docs = listOf(
            DocumentEntity(
                id = "doc_1",
                topicId = "topic_foundations",
                titleEn = "Lesson 1: Promise of the New Covenant",
                titleAm = "ትምህርት 1፡ የአዲሱ ኪዳን ተስፋ",
                category = "Study Guide",
                contentEn = """
                    LESSON 1: THE PROMISE OF THE NEW COVENANT
                    Key Scripture: Jeremiah 31:31–34 & Hebrews 8:6–13

                    1. Why a New Covenant?
                    The first covenant revealed God's holy standard, yet human hearts lacked the inward power to fulfill it continually. Through Jeremiah, the Lord promised a covenant not carved on tablets of stone, but written directly on human hearts.

                    2. Three Pillars of the New Covenant
                    • Inward Renewal: God's Word becomes our living desire, not merely an external duty.
                    • Direct Knowledge of God: Every believer—from the least to the greatest—is invited into intimate communion with the Father.
                    • Complete Forgiveness: "For I will forgive their wickedness and will remember their sins no more."

                    Reflection Prompt:
                    Where in your daily walk are you relying on your own strength instead of resting in the grace of the New Covenant?
                """.trimIndent(),
                contentAm = """
                    ትምህርት 1፡ የአዲሱ ኪዳን ተስፋ
                    ዋና ጥቅስ፡ ኤርምያስ 31:31–34 እና ዕብራውያን 8:6–13

                    1. አዲስ ኪዳን ለምን አስፈለገ?
                    የቀድሞው ኪዳን የእግዚአብሔርን ቅድስና ቢገልጥም የሰው ልብ ያለማቋረጥ ሊፈጽመው አልቻለም። እግዚአብሔር በነቢዩ ኤርምያስ በኩል በድንጋይ ጽላት ሳይሆን በልብ ላይ የሚጻፍ አዲስ ኪዳን ቃል ገባ።

                    2. የአዲሱ ኪዳን ሦስት ምሰሶዎች
                    • ውስጣዊ መታደስ፡ የእግዚአብሔር ቃል የውጭ ግዴታ ብቻ ሳይሆን የልብ ፍላጎት ይሆናል።
                    • ቀጥተኛ የእግዚአብሔር እውቀት፡ ከታናሽ እስከ ታላቅ ሁሉም አማኝ እግዚአብሔርን በቅርብ ያውቀዋል።
                    • ፍጹም ይቅርታ፡ «ኃጢአታቸውንም ከእንግዲህ ወዲህ አላስብም።»

                    የማሰላሰያ ጥያቄ፡
                    በዕለት ተዕለት ሕይወትዎ በራስዎ ኃይል ሳይሆን በአዲሱ ኪዳን ጸጋ መደገፍ የሚፈልጉት የትኛው ክፍል ነው?
                """.trimIndent(),
                isCompleted = true,
                createdAt = now - 86_400_000L * 5
            ),
            DocumentEntity(
                id = "doc_2",
                topicId = "topic_foundations",
                titleEn = "Lesson 2: Walking in Grace & Truth",
                titleAm = "ትምህርት 2፡ በጸጋና በእውነት መመላለስ",
                category = "Reading Packet",
                contentEn = """
                    LESSON 2: WALKING IN GRACE AND TRUTH
                    Key Scripture: John 1:14–17 & Titus 2:11–14

                    Grace and truth are never rivals in Christ. Truth illuminates who God is and who we are; grace empowers us to walk in that light without despair.

                    Study Questions:
                    1. How does grace teach us to say "no" to ungodliness?
                    2. Why must truth always be spoken in love?
                """.trimIndent(),
                contentAm = """
                    ትምህርት 2፡ በጸጋና በእውነት መመላለስ
                    ዋና ጥቅስ፡ ዮሐንስ 1:14–17 እና ቲቶ 2:11–14

                    በክርስቶስ ጸጋና እውነት አይቃረኑም። እውነት ማንነታችንን ያሳያል፤ ጸጋ ደግሞ በብርሃን እንድንመላለስ ያስችለናል።

                    የጥናት ጥያቄዎች፡
                    1. ጸጋ ኃጢአትን እንድንክድ እንዴት ያስተምረናል?
                    2. እውነት ሁልጊዜ በፍቅር መነገር ያለበት ለምንድን ነው?
                """.trimIndent(),
                isCompleted = false,
                createdAt = now - 86_400_000L * 3
            ),
            DocumentEntity(
                id = "doc_3",
                topicId = "topic_history",
                titleEn = "Timeline of Covenant History",
                titleAm = "የኪዳን ታሪክ የጊዜ ሰሌዳ",
                category = "Reference PDF",
                contentEn = """
                    COVENANT TIMELINE OVERVIEW
                    1. Noahic Covenant (Creation preservation)
                    2. Abrahamic Covenant (Blessing to all nations)
                    3. Mosaic Covenant (Law and priesthood at Sinai)
                    4. Davidic Covenant (Eternal Kingdom promise)
                    5. The New Covenant (Fulfilled in Christ Jesus)
                """.trimIndent(),
                contentAm = """
                    የኪዳን ታሪክ አጠቃላይ እይታ
                    1. የኖኅ ኪዳን (የፍጥረት ጥበቃ)
                    2. የአብርሃም ኪዳን (ለሕዝቦች ሁሉ በረከት)
                    3. የሙሴ ኪዳን (በሲና የተሰጠ ሕግና ክህነት)
                    4. የዳዊት ኪዳን (ዘላለማዊ የመንግሥት ተስፋ)
                    5. አዲሱ ኪዳን (በኢየሱስ ክርስቶስ የተፈጸመ)
                """.trimIndent(),
                isCompleted = false,
                createdAt = now - 86_400_000L * 2
            ),
            DocumentEntity(
                id = "doc_4",
                topicId = "topic_prayer",
                titleEn = "Guide to Quiet Contemplative Prayer",
                titleAm = "የጸጥታ ጸሎትና ማሰላሰል መመሪያ",
                category = "Devotional Guide",
                contentEn = """
                    A RHYTHM FOR DAILY STILLNESS
                    1. Stillness (Psalm 46:10): Silence distractions for 2 minutes.
                    2. Scripture Reading: Read a brief passage slowly three times.
                    3. Honest Prayer: Bring gratitude, confession, and intercession.
                    4. Rest: Receive the peace of Christ for the day ahead.
                """.trimIndent(),
                contentAm = """
                    የዕለት ተዕለት የጸጥታ ጸሎት ሥርዓት
                    1. ጸጥታ (መዝሙር 46:10)፡ ለ2 ደቂቃ ትኩረትን የሚከፋፍሉ ነገሮችን ማቆም።
                    2. የቃል ንባብ፡ አጭር ምንባብን በዝግታ ሦስት ጊዜ ማንበብ።
                    3. ቅን ጸሎት፡ ምስጋናን፣ ንስሐን እና ምልጃን ማቅረብ።
                    4. እረፍት፡ የክርስቶስን ሰላም ለቀኑ መቀበል።
                """.trimIndent(),
                isCompleted = false,
                createdAt = now - 86_400_000L
            )
        )
        docs.forEach { db.curriculumDao().upsertDocument(it) }

        // 6. Generate real playable calm harmonic WAV files for seeded audio teachings
        val teachingsDir = File(context.filesDir, "teachings").apply { mkdirs() }
        val wav1 = File(teachingsDir, "seed_foundations.wav")
        val wav2 = File(teachingsDir, "seed_history.wav")
        val wav3 = File(teachingsDir, "seed_prayer.wav")
        generateCalmChordWav(wav1, baseFreq = 261.63, durationSec = 18) // C4 chord
        generateCalmChordWav(wav2, baseFreq = 293.66, durationSec = 15) // D4 chord
        generateCalmChordWav(wav3, baseFreq = 220.00, durationSec = 20) // A3 chord

        db.curriculumDao().upsertAudioTeaching(
            AudioTeachingEntity(
                id = "aud_1",
                topicId = "topic_foundations",
                titleEn = "Audio Teaching: Heart of the New Covenant",
                titleAm = "የድምፅ ትምህርት፡ የአዲሱ ኪዳን ልብ",
                speaker = "Pastor Dawit Tesfaye",
                durationSec = 18,
                filePath = wav1.absolutePath,
                isListened = true,
                createdAt = now - 86_400_000L * 4
            )
        )
        db.curriculumDao().upsertAudioTeaching(
            AudioTeachingEntity(
                id = "aud_2",
                topicId = "topic_history",
                titleEn = "Audio Teaching: From Sinai to Zion",
                titleAm = "የድምፅ ትምህርት፡ ከሲና እስከ ጽዮን",
                speaker = "Pastor Dawit Tesfaye",
                durationSec = 15,
                filePath = wav2.absolutePath,
                isListened = false,
                createdAt = now - 86_400_000L * 2
            )
        )
        db.curriculumDao().upsertAudioTeaching(
            AudioTeachingEntity(
                id = "aud_3",
                topicId = "topic_prayer",
                titleEn = "Guided Reflection: Dwelling in Stillness",
                titleAm = "የማሰላሰል መመሪያ፡ በጸጥታ መኖር",
                speaker = "Pastor Dawit Tesfaye",
                durationSec = 20,
                filePath = wav3.absolutePath,
                isListened = false,
                createdAt = now - 86_400_000L
            )
        )

        // 7. Seed Personal Study Note
        db.curriculumDao().upsertStudyNote(
            StudyNoteEntity(
                id = "note_student_hanna_topic_foundations",
                topicId = "topic_foundations",
                userId = "student_hanna",
                content = "Hebrews 8:10 reminds me that God writes His Word within us. Need to memorize Jeremiah 31:33 this week.",
                updatedAt = now - 7_200_000L
            )
        )

        // 8. Seed Community Chat & Live Room
        db.communityDao().insertChatMessage(
            ChatMessageEntity(
                id = "chat_1",
                channelId = "general",
                senderId = "admin_teacher",
                senderName = "Pastor Dawit Tesfaye",
                senderRole = UserRole.ADMIN.name,
                messageText = "Peace be with you all! Please read Lesson 1 under Foundations of Faith before Sunday's live fellowship.",
                isPinned = true,
                createdAt = now - 14_400_000L
            )
        )
        db.communityDao().insertChatMessage(
            ChatMessageEntity(
                id = "chat_2",
                channelId = "general",
                senderId = "student_hanna",
                senderName = "Hanna Abebe",
                senderRole = UserRole.STUDENT.name,
                messageText = "Thank you Pastor! The Amharic and English notes on Hebrews 8 really helped me understand the contrast between covenants.",
                isPinned = false,
                createdAt = now - 10_800_000L
            )
        )

        val liveRoster = listOf(
            LiveParticipantEntity("p_1", "Pastor Dawit Tesfaye", UserRole.ADMIN.name, isSpeaker = true, isMuted = false, handRaised = false, isSpeakingNow = true),
            LiveParticipantEntity("p_2", "Hanna Abebe", UserRole.STUDENT.name, isSpeaker = true, isMuted = true, handRaised = false, isSpeakingNow = false),
            LiveParticipantEntity("p_3", "Yonas Girma", UserRole.STUDENT.name, isSpeaker = false, isMuted = true, handRaised = true, isSpeakingNow = false),
            LiveParticipantEntity("p_4", "Martha Tadesse", UserRole.STUDENT.name, isSpeaker = false, isMuted = true, handRaised = false, isSpeakingNow = false),
            LiveParticipantEntity("p_5", "Bereket Alemu", UserRole.STUDENT.name, isSpeaker = false, isMuted = true, handRaised = false, isSpeakingNow = false)
        )
        liveRoster.forEach { db.communityDao().upsertLiveParticipant(it) }

        db.communityDao().upsertLiveQaMessage(
            LiveQaMessageEntity(
                id = "qa_1",
                senderName = "Yonas Girma",
                senderRole = UserRole.STUDENT.name,
                text = "In Jeremiah 31:34, what does 'they will all know me' mean for new believers?",
                isQuestion = true,
                isAnswered = true,
                answerText = "It emphasizes direct personal fellowship with God through the Holy Spirit without needing an earthly mediator.",
                createdAt = now - 1_800_000L
            )
        )
        db.communityDao().upsertLiveQaMessage(
            LiveQaMessageEntity(
                id = "qa_2",
                senderName = "Martha Tadesse",
                senderRole = UserRole.STUDENT.name,
                text = "Could we review the distinction between the Mosaic and New Covenants next?",
                isQuestion = true,
                isAnswered = false,
                createdAt = now - 600_000L
            )
        )

        // 9. Seed Prayer Requests
        db.communityDao().upsertPrayerRequest(
            PrayerRequestEntity(
                id = "pray_1",
                authorId = "student_hanna",
                authorName = "Hanna Abebe",
                isAnonymous = false,
                requestText = "Praying for peace and wisdom as our family prepares to serve in our local youth ministry this month.",
                prayCount = 12,
                isAnswered = false,
                createdAt = now - 86_400_000L
            )
        )
        db.communityDao().upsertPrayerRequest(
            PrayerRequestEntity(
                id = "pray_2",
                authorId = "admin_teacher",
                authorName = "Anonymous Member",
                isAnonymous = true,
                requestText = "Seeking restoration of health for my mother following surgery.",
                prayCount = 24,
                isAnswered = true,
                praiseNote = "Praise God! She recovered peacefully and returned home this week.",
                createdAt = now - 86_400_000L * 4
            )
        )

        // 10. Seed Exams & Questions
        db.examDao().upsertExam(
            ExamEntity(
                id = "exam_foundations",
                topicId = "topic_foundations",
                titleEn = "Foundations of Faith Assessment",
                titleAm = "የእምነት መሠረቶች ፈተና",
                durationMinutes = 10,
                passingPercent = 70,
                createdAt = now - 86_400_000L * 2
            )
        )
        db.examDao().upsertQuestions(
            listOf(
                ExamQuestionEntity(
                    id = "q_1",
                    examId = "exam_foundations",
                    questionType = QuestionType.MCQ.name,
                    promptEn = "In Hebrews 8:10, where does God promise to write His laws under the New Covenant?",
                    promptAm = "በዕብራውያን 8:10 መሠረት እግዚአብሔር ሕጉን በአዲሱ ኪዳን የት እንደሚጽፍ ቃል ገባ?",
                    optionAEn = "On tablets of stone",
                    optionAAm = "በድንጋይ ጽላት ላይ",
                    optionBEn = "On their minds and hearts",
                    optionBAm = "በልቡናቸውና በልባቸው ላይ",
                    optionCEn = "On temple pillars",
                    optionCAm = "በመቅደስ ምሰሶዎች ላይ",
                    optionDEn = "On brass scrolls",
                    optionDAm = "በናስ ጥቅልሎች ላይ",
                    correctAnswer = "B",
                    sortOrder = 1
                ),
                ExamQuestionEntity(
                    id = "q_2",
                    examId = "exam_foundations",
                    questionType = QuestionType.TRUE_FALSE.name,
                    promptEn = "True or False: The New Covenant relies solely on external rules rather than inward renewal by the Spirit.",
                    promptAm = "እውነት ወይም ሐሰት፡ አዲሱ ኪዳን በመንፈስ ውስጣዊ መታደስ ሳይሆን በውጫዊ ደንቦች ላይ ብቻ የተመሠረተ ነው።",
                    correctAnswer = "FALSE",
                    sortOrder = 2
                ),
                ExamQuestionEntity(
                    id = "q_3",
                    examId = "exam_foundations",
                    questionType = QuestionType.SHORT_ANSWER.name,
                    promptEn = "Which Old Testament prophet recorded the promise of the New Covenant in chapter 31?",
                    promptAm = "በምዕራፍ 31 የአዲሱን ኪዳን ተስፋ የጻፈው የብሉይ ኪዳን ነቢይ ማን ነው?",
                    correctAnswer = "Jeremiah",
                    sortOrder = 3
                )
            )
        )

        db.examDao().upsertExam(
            ExamEntity(
                id = "exam_history",
                topicId = "topic_history",
                titleEn = "Biblical History Checkpoint",
                titleAm = "የመጽሐፍ ቅዱስ ታሪክ ፈተና",
                durationMinutes = 8,
                passingPercent = 70,
                createdAt = now - 86_400_000L
            )
        )
        db.examDao().upsertQuestions(
            listOf(
                ExamQuestionEntity(
                    id = "qh_1",
                    examId = "exam_history",
                    questionType = QuestionType.MCQ.name,
                    promptEn = "At which mountain was the Mosaic Covenant given?",
                    promptAm = "የሙሴ ኪዳን የተሰጠው በየትኛው ተራራ ላይ ነው?",
                    optionAEn = "Mount Carmel",
                    optionAAm = "ቀርሜሎስ ተራራ",
                    optionBEn = "Mount Sinai",
                    optionBAm = "ሲና ተራራ",
                    optionCEn = "Mount Tabor",
                    optionCAm = "ታቦር ተራራ",
                    optionDEn = "Mount Hermon",
                    optionDAm = "ሄርሞን ተራራ",
                    correctAnswer = "B",
                    sortOrder = 1
                ),
                ExamQuestionEntity(
                    id = "qh_2",
                    examId = "exam_history",
                    questionType = QuestionType.TRUE_FALSE.name,
                    promptEn = "True or False: The Abrahamic Covenant included a promise of blessing to all nations.",
                    promptAm = "እውነት ወይም ሐሰት፡ የአብርሃም ኪዳን ለሕዝቦች ሁሉ የበረከት ተስፋን ያካትታል።",
                    correctAnswer = "TRUE",
                    sortOrder = 2
                )
            )
        )
    }

    private fun generateCalmChordWav(targetFile: File, baseFreq: Double, durationSec: Int) {
        if (targetFile.exists()) return
        val sampleRate = 16000
        val totalSamples = sampleRate * durationSec
        val dataSize = totalSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(targetFile).use { out ->
            out.write(header.array())
            val buf = ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val phraseT = t % 3.0
                val envelope = sin(PI * (phraseT / 3.0)).coerceIn(0.0, 1.0) * exp(-phraseT * 0.25)
                val tone = 0.55 * sin(2.0 * PI * baseFreq * t) +
                    0.30 * sin(2.0 * PI * (baseFreq * 1.25) * t) +
                    0.15 * sin(2.0 * PI * (baseFreq * 1.5) * t)
                val sample = (tone * envelope * 6500.0).toInt().coerceIn(-32767, 32767).toShort()
                buf.putShort(sample)
                if (!buf.hasRemaining()) {
                    out.write(buf.array())
                    buf.clear()
                }
            }
            if (buf.position() > 0) {
                out.write(buf.array(), 0, buf.position())
            }
        }
    }
}
