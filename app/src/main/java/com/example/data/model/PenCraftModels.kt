package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CefrLevel(val code: String, val labelEn: String, val labelAr: String, val ieltsRange: String) {
    PRE_A1("PRE_A1", "Pre-A1", "ما قبل المبتدئ", "Starter"),
    A1("A1", "A1", "مبتدئ", "Band 2.5–3.0"),
    A2("A2", "A2", "ابتدائي", "Band 3.5–4.0"),
    B1("B1", "B1", "متوسط", "Band 4.5–5.0"),
    B2("B2", "B2", "فوق المتوسط", "Band 5.5–6.5"),
    C1("C1", "C1", "متقدم", "Band 7.0–8.0"),
    C2("C2", "C2", "إتقان", "Band 8.5–9.0");

    companion object {
        fun fromRaw(raw: String): CefrLevel =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: A1
    }
}

enum class AgeTrack(val labelAr: String, val labelEn: String, val ageRange: String) {
    KIDS_3_9("الأطفال (٣–٩ سنوات)", "Kids (3–9 yrs)", "3–9"),
    TEENS_10_14("اليافعون (١٠–١٤ سنة)", "Juniors (10–14 yrs)", "10–14"),
    YOUTH_15_18("المراهقون (١٥–١٨ سنة)", "Teens (15–18 yrs)", "15–18"),
    ADULT_PRO("البالغون والمهنيون (+١٩)", "Adults & Pros (19+)", "19+");

    companion object {
        fun fromRaw(raw: String): AgeTrack =
            entries.firstOrNull { it.name == raw } ?: ADULT_PRO
    }
}

enum class SkillSource(val labelAr: String, val labelEn: String) {
    SPELLING("الإملاء", "Spelling"),
    GRAMMAR("الصياغة", "Grammar"),
    WRITING("الكتابة", "Writing"),
    VOCAB("المفردات", "Vocabulary");

    companion object {
        fun fromRaw(raw: String): SkillSource =
            entries.firstOrNull { it.name == raw } ?: SPELLING
    }
}

enum class WritingMode(val labelAr: String, val labelEn: String, val targetWords: Int, val timerMinutes: Int) {
    JOURNAL("يوميات الكتابة", "Daily Journal", 60, 10),
    FORMAL_EMAIL("إيميل ورسالة رسمية", "Formal Email / Letter", 120, 15),
    DESCRIPTIVE_ESSAY("مقال وصفي وسردي", "Descriptive / Narrative", 180, 25),
    ACADEMIC_ESSAY("مقال تحليلي / جدلي", "Argumentative Essay", 250, 35),
    REPORT_CV("تقرير / سيرة ذاتية", "Report / Cover Letter", 200, 25),
    ACADEMIC_RESEARCH("بحث أكاديمي وتوثيق", "Academic Research & Citation", 300, 40),
    CREATIVE_STORY("قصة ورواية إبداعية", "Creative Story / Novel", 220, 30),
    IELTS_TASK1("IELTS Task 1", "IELTS Task 1", 150, 20),
    IELTS_TASK2("IELTS Task 2", "IELTS Task 2", 250, 40),
    TOEFL_INTEGRATED("TOEFL Integrated", "TOEFL Integrated", 225, 20),
    TOEFL_DISCUSSION("TOEFL Discussion", "TOEFL Academic Discussion", 120, 10);

    companion object {
        fun fromRaw(raw: String): WritingMode =
            entries.firstOrNull { it.name == raw } ?: JOURNAL
    }
}

enum class AppLanguage { AR, EN }

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val ageTrack: String = AgeTrack.ADULT_PRO.name,
    val cefrLevel: String = CefrLevel.A1.name,
    val masteryScore: Long = 0L,
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val dailyGoalMinutes: Long = 15L,
    val parentalConsentGranted: Boolean = false,
    val placementCompleted: Boolean = false,
    val completedLessonIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val term: String = "",
    val phoneticBreakdown: String = "",
    val meaningAr: String = "",
    val exampleSentence: String = "",
    val sourceSkill: String = SkillSource.SPELLING.name,
    val cefrLevel: String = CefrLevel.A1.name,
    val easeFactor: Double = 2.5,
    val intervalDays: Long = 0L,
    val repetitions: Long = 0L,
    val lapses: Long = 0L,
    val weak: Boolean = true,
    val nextReviewEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WritingEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = WritingMode.JOURNAL.name,
    val planNotes: String = "",
    val draftText: String = "",
    val aiSummary: String = "",
    val estimatedBand: String = "",
    val spellingScore: Long = 0L,
    val grammarScore: Long = 0L,
    val cohesionScore: Long = 0L,
    val wordCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChildProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Hero",
    val ageYears: Long = 6L,
    val stars: Long = 0L,
    val masteredLetters: List<String> = emptyList(),
    val sessionLimitMinutes: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WritingIssue(
    val category: String, // SPELLING, GRAMMAR, STYLE, COHESION
    val originalSnippet: String,
    val explanation: String,
    val suggestion: String
)

data class SuggestedWeakWord(
    val term: String,
    val phoneticBreakdown: String,
    val meaningAr: String,
    val exampleSentence: String,
    val sourceSkill: String
)

data class AiWritingAnalysis(
    val overallScore: Int,
    val estimatedBand: String,
    val spellingScore: Int,
    val grammarScore: Int,
    val cohesionScore: Int,
    val summary: String,
    val nextFocusTip: String,
    val issues: List<WritingIssue>,
    val suggestedWeakWords: List<SuggestedWeakWord>
)
