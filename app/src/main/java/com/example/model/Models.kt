package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.serialization.Serializable

enum class Language(val code: String) {
    HI("hi"),
    EN("en");

    companion object {
        fun fromCode(raw: String?): Language =
            entries.firstOrNull { it.code == raw } ?: HI
    }
}

enum class ClassLevel(val value: String) {
    TEN("10th"),
    TWELVE("12th");

    companion object {
        fun fromValue(raw: String?): ClassLevel =
            entries.firstOrNull { it.value == raw } ?: TEN
    }
}

enum class QuizMode(val value: String) {
    LIVE("live"),
    PRACTICE("practice");

    companion object {
        fun fromValue(raw: String?): QuizMode =
            entries.firstOrNull { it.value == raw } ?: LIVE
    }
}

enum class QuizStatus {
    UPCOMING,
    LIVE,
    COMPLETED
}

enum class ArenaTab {
    CHAPTERS,
    NCERT,
    MODEL_PAPERS
}

enum class AdminTab {
    ROOMS,
    QUESTION_BANK,
    BULK_JSON
}

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
@Serializable
data class QuizQuestion(
    val id: String = "",
    val question_hi: String = "",
    val question_en: String = "",
    val options_hi: List<String> = listOf("", "", "", ""),
    val options_en: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val explanation_hi: String = "",
    val explanation_en: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> {
        val optsHi = (0 until 4).map { idx ->
            options_hi.getOrNull(idx)?.trim().orEmpty().take(240).ifEmpty { "विकल्प ${idx + 1}" }
        }
        val optsEn = (0 until 4).map { idx ->
            options_en.getOrNull(idx)?.trim().orEmpty().take(240).ifEmpty { "Option ${idx + 1}" }
        }
        return mapOf(
            "id" to id.ifBlank { "q_1" }.take(64),
            "question_hi" to question_hi.trim().ifBlank { question_en.trim() }.take(600),
            "question_en" to question_en.trim().ifBlank { question_hi.trim() }.take(600),
            "options_hi" to optsHi,
            "options_en" to optsEn,
            "correctIndex" to correctIndex.coerceIn(0, 3),
            "explanation_hi" to explanation_hi.trim().take(800),
            "explanation_en" to explanation_en.trim().take(800)
        )
    }
}

@Keep
@IgnoreExtraProperties
@Serializable
data class SeedQuizRoom(
    val roomCode: String = "",
    val classLevel: String = "10th",
    val subject: String = "Science",
    val chapterNumber: Int = 1,
    val title_hi: String = "",
    val title_en: String = "",
    val mode: String = "live",
    val scheduledDate: String = "",
    val scheduledTime: String = "06:00",
    val timePerQuestion: Int = 30,
    val active: Boolean = true,
    val questionCount: Int = 0,
    val createdBy: String = "seed",
    val questions: List<QuizQuestion> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class QuizRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val classLevel: String = "10th",
    val subject: String = "Science",
    val chapterNumber: Int = 1,
    val title_hi: String = "",
    val title_en: String = "",
    val mode: String = "live",
    val scheduledDate: String = "",
    val scheduledTime: String = "06:00",
    val timePerQuestion: Int = 30,
    val active: Boolean = true,
    val questionCount: Int = 0,
    val questions: List<QuizQuestion> = emptyList(),
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun classLevelEnum(): ClassLevel = ClassLevel.fromValue(classLevel)
    fun modeEnum(): QuizMode = QuizMode.fromValue(mode)

    fun toCreateMap(creatorUid: String): Map<String, Any> {
        val cleanQuestions = questions.take(60).map { it.toFirestoreMap() }
        return mapOf(
            "roomCode" to roomCode,
            "classLevel" to classLevel,
            "subject" to subject.trim().take(40),
            "chapterNumber" to chapterNumber.coerceIn(1, 50),
            "title_hi" to title_hi.trim().take(160),
            "title_en" to title_en.trim().take(160),
            "mode" to mode,
            "scheduledDate" to scheduledDate,
            "scheduledTime" to scheduledTime,
            "timePerQuestion" to (if (timePerQuestion in listOf(15, 30, 45, 60)) timePerQuestion else 30),
            "active" to active,
            "questionCount" to cleanQuestions.size,
            "questions" to cleanQuestions,
            "createdBy" to creatorUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val cleanQuestions = questions.take(60).map { it.toFirestoreMap() }
        return mapOf(
            "classLevel" to classLevel,
            "subject" to subject.trim().take(40),
            "chapterNumber" to chapterNumber.coerceIn(1, 50),
            "title_hi" to title_hi.trim().take(160),
            "title_en" to title_en.trim().take(160),
            "mode" to mode,
            "scheduledDate" to scheduledDate,
            "scheduledTime" to scheduledTime,
            "timePerQuestion" to (if (timePerQuestion in listOf(15, 30, 45, 60)) timePerQuestion else 30),
            "active" to active,
            "questionCount" to cleanQuestions.size,
            "questions" to cleanQuestions,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LeaderboardAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val roomCode: String = "",
    val score: Int = 0,
    val baseScore: Int = 0,
    val speedBonus: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 1,
    val accuracy: Int = 0,
    val timeTaken: Int = 0,
    @ServerTimestamp val submittedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Serializable
data class SyllabusChapter(
    val chapterKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val chapterNumber: Int = 1,
    val title_hi: String = "",
    val title_en: String = "",
    val unit_hi: String? = null,
    val unit_en: String? = null
) {
    fun classLevelEnum(): ClassLevel = ClassLevel.fromValue(classLevel)
}

@Keep
@IgnoreExtraProperties
data class ChapterBankDoc(
    @DocumentId val id: String = "",
    val chapterKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val chapterNumber: Int = 1,
    val title_hi: String = "",
    val title_en: String = "",
    val questionCount: Int = 0,
    val questions: List<QuizQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChapterBankMeta(
    @DocumentId val id: String = "",
    val chapterKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val chapterNumber: Int = 1,
    val questionCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Serializable
data class NcertQuestion(
    val id: String = "",
    val label_hi: String = "",
    val label_en: String = "",
    val question_hi: String = "",
    val question_en: String = "",
    val answer_hi: String = "",
    val answer_en: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { "nq_1" }.take(64),
        "label_hi" to label_hi.trim().ifBlank { "NCERT" }.take(80),
        "label_en" to label_en.trim().ifBlank { "NCERT" }.take(80),
        "question_hi" to question_hi.trim().ifBlank { question_en.trim() }.take(2500),
        "question_en" to question_en.trim().ifBlank { question_hi.trim() }.take(2500),
        "answer_hi" to answer_hi.trim().ifBlank { answer_en.trim() }.take(3500),
        "answer_en" to answer_en.trim().ifBlank { answer_hi.trim() }.take(3500)
    )
}

@Serializable
data class PreloadedNcertPayload(
    val intextQuestions: List<NcertQuestion> = emptyList(),
    val exerciseQuestions: List<NcertQuestion> = emptyList()
)

@Serializable
data class NcertIndexMeta(
    val intextCount: Int = 0,
    val exerciseCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class NcertChapterDoc(
    @DocumentId val id: String = "",
    val chapterKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val chapterNumber: Int = 1,
    val title_hi: String = "",
    val title_en: String = "",
    val intextCount: Int = 0,
    val exerciseCount: Int = 0,
    val intextQuestions: List<NcertQuestion> = emptyList(),
    val exerciseQuestions: List<NcertQuestion> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NcertChapterMeta(
    @DocumentId val id: String = "",
    val chapterKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val chapterNumber: Int = 1,
    val intextCount: Int = 0,
    val exerciseCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Serializable
data class ModelPaperCatalogItem(
    val paperKey: String = "",
    val classLevel: String = "10th",
    val subject: String = "",
    val subjectCode: String = "",
    val sessionLabel: String = "2026-27",
    val title_hi: String = "",
    val title_en: String = "",
    val pdfUrl: String = "",
    val durationMinutes: Int = 195,
    val totalMarks: Int = 70,
    val mcqMarks: Int = 20,
    val descriptiveMarks: Int = 50,
    val expectedMcqCount: Int = 20
)

@Keep
@IgnoreExtraProperties
data class StudentHistoryEntry(
    val roomCode: String = "",
    val title_hi: String = "",
    val title_en: String = "",
    val subject: String = "",
    val score: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 1,
    val accuracy: Int = 0,
    val playedAt: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "roomCode" to roomCode.take(96),
        "title_hi" to title_hi.take(160).ifBlank { "Quiz" },
        "title_en" to title_en.take(160).ifBlank { "Quiz" },
        "subject" to subject.take(40).ifBlank { "General" },
        "score" to score.coerceIn(0, 40000),
        "correctCount" to correctCount.coerceIn(0, 200),
        "totalQuestions" to totalQuestions.coerceIn(1, 200),
        "accuracy" to accuracy.coerceIn(0, 100),
        "playedAt" to playedAt.take(40)
    )
}

@Keep
@IgnoreExtraProperties
data class StudentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classLevel: String = "10th",
    val totalQuizzesTaken: Int = 0,
    val totalCorrect: Int = 0,
    val totalQuestions: Int = 0,
    val bestScore: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastStudyDate: String = "",
    val recentHistory: List<StudentHistoryEntry> = emptyList(),
    val bookmarkedChapters: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun classLevelEnum(): ClassLevel = ClassLevel.fromValue(classLevel)
    fun overallAccuracy(): Int =
        if (totalQuestions > 0) ((totalCorrect.toFloat() / totalQuestions.toFloat()) * 100f).toInt()
        else 0
}

data class ActiveQuizSession(
    val quiz: QuizRoom,
    val chapterKey: String? = null,
    val officialAttempt: Boolean = true,
    val studentName: String = "",
    val rollNumber: String = ""
)

data class CompletedQuizResult(
    val session: ActiveQuizSession,
    val score: Int,
    val baseScore: Int,
    val speedBonus: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val accuracy: Int,
    val timeTaken: Int,
    val selectedAnswers: Map<Int, Int>
)
