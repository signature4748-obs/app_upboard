package com.example.repository

import android.util.Log
import com.example.model.NcertQuestion
import com.example.model.PreloadedNcertPayload
import com.example.model.QuizQuestion
import com.example.model.SyllabusChapter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiGenerationRepository {

    companion object {
        private const val TAG = "AiGenerationRepo"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val mcqSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question_hi" to Schema.string(description = "Question in Hindi Devanagari"),
                            "question_en" to Schema.string(description = "Question in English"),
                            "options_hi" to Schema.array(items = Schema.string(), description = "Exactly 4 options in Hindi"),
                            "options_en" to Schema.array(items = Schema.string(), description = "Exactly 4 options in English"),
                            "correctIndex" to Schema.integer(description = "0-based index (0..3) of the correct option"),
                            "explanation_hi" to Schema.string(description = "Short explanation in Hindi"),
                            "explanation_en" to Schema.string(description = "Short explanation in English")
                        )
                    )
                )
            )
        )
    }

    private val ncertSchema by lazy {
        val itemSchema = Schema.obj(
            properties = mapOf(
                "label_hi" to Schema.string(description = "Hindi label e.g. पाठ के भीतर (पृष्ठ 6) · प्र. 1"),
                "label_en" to Schema.string(description = "English label e.g. In-Text (Page 6) · Q1"),
                "question_hi" to Schema.string(description = "Exact NCERT question in Hindi"),
                "question_en" to Schema.string(description = "Exact NCERT question in English"),
                "answer_hi" to Schema.string(description = "Clear UP Board solution in Hindi"),
                "answer_en" to Schema.string(description = "Clear UP Board solution in English")
            )
        )
        Schema.obj(
            properties = mapOf(
                "intextQuestions" to Schema.array(items = itemSchema),
                "exerciseQuestions" to Schema.array(items = itemSchema)
            )
        )
    }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 8192
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryMcqModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, mcqSchema)
    }
    private val fallbackMcqModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, mcqSchema)
    }

    private val primaryNcertModel by lazy {
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, ncertSchema)
    }
    private val fallbackNcertModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, ncertSchema)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        suspend fun execute(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallback) }
    }

    suspend fun generateChapterMcqs(
        chapter: SyllabusChapter,
        count: Int = 35,
        passLabel: String? = null,
        existingPrompts: List<String> = emptyList(),
        isStrictTopic: Boolean = true
    ): Result<List<QuizQuestion>> {
        return try {
            val avoidBlock = if (existingPrompts.isNotEmpty()) {
                val sample = existingPrompts.takeLast(30).joinToString("\n") { "- $it" }
                "\nDO NOT duplicate or paraphrase any of these already-covered questions:\n$sample"
            } else {
                ""
            }
            val focusNote = passLabel?.let { "\nFocus explicitly on PASS SCOPE: $it" }.orEmpty()
            val strictNote = if (isStrictTopic) {
                "Stay 100% aligned with UP Board (UPMSP) NCERT Class ${chapter.classLevel} ${chapter.subject}, Chapter ${chapter.chapterNumber}: ${chapter.title_en} (${chapter.title_hi})."
            } else {
                "Topic: Class ${chapter.classLevel} ${chapter.subject} — ${chapter.title_en} (${chapter.title_hi})."
            }

            val prompt = """
                You are an expert UP Board (UPMSP) NCERT examiner creating authentic bilingual MCQs.
                $strictNote$focusNote
                Generate exactly $count high-yield, exam-accurate bilingual MCQs covering definitions, formulas, derivations, reactions, dates/laws, NCERT In-Text/Exercise points, and UP Board previous-year style questions.
                Each MCQ must have:
                - question_hi (accurate natural Hindi Devanagari)
                - question_en (accurate English)
                - options_hi (4 concise Hindi options)
                - options_en (4 matching English options)
                - correctIndex (integer 0 to 3)
                - explanation_hi (concise 1-2 line solution in Hindi)
                - explanation_en (concise 1-2 line solution in English)$avoidBlock
            """.trimIndent()

            val jsonText = streamWithFallback(primaryMcqModel, fallbackMcqModel, prompt)
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("questions")
                ?: return Result.failure(IllegalStateException("Missing 'questions' array in AI response."))

            val parsed = buildList {
                val baseTs = System.currentTimeMillis()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val qHi = obj.optString("question_hi").trim()
                    val qEn = obj.optString("question_en").trim()
                    if (qHi.isEmpty() && qEn.isEmpty()) continue

                    val optsHiArr = obj.optJSONArray("options_hi")
                    val optsEnArr = obj.optJSONArray("options_en")
                    val optsHi = (0 until 4).map { idx ->
                        optsHiArr?.optString(idx)?.trim().orEmpty().ifEmpty { "विकल्प ${idx + 1}" }
                    }
                    val optsEn = (0 until 4).map { idx ->
                        optsEnArr?.optString(idx)?.trim().orEmpty().ifEmpty { "Option ${idx + 1}" }
                    }
                    add(
                        QuizQuestion(
                            id = "ai_${chapter.chapterKey.take(24)}_${baseTs}_$i",
                            question_hi = qHi.ifEmpty { qEn }.take(600),
                            question_en = qEn.ifEmpty { qHi }.take(600),
                            options_hi = optsHi,
                            options_en = optsEn,
                            correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                            explanation_hi = obj.optString("explanation_hi").trim().take(800),
                            explanation_en = obj.optString("explanation_en").trim().take(800)
                        )
                    )
                }
            }

            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("AI returned 0 valid MCQs."))
            } else {
                Result.success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI MCQ generation timed out", e)
            Result.failure(IllegalStateException("AI generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI MCQ generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateNcertChapter(chapter: SyllabusChapter): Result<PreloadedNcertPayload> {
        return try {
            val prompt = """
                You are an expert UP Board (UPMSP) & NCERT textbook teacher.
                Generate the complete authentic NCERT In-Text Questions (पाठ के भीतर प्रश्न) and End-of-Chapter Exercise Questions (अभ्यास प्रश्न) with clear, step-by-step UP Board exam solutions in BOTH Hindi and English for:
                Class ${chapter.classLevel} ${chapter.subject} — Chapter ${chapter.chapterNumber}: ${chapter.title_en} (${chapter.title_hi}).
                Use clean math/chemistry formulas (Unicode subscripts/superscripts like H₂O, 10⁻⁹, x² or simple inline LaTeX like \frac{a}{b}).
                Return:
                - intextQuestions: array of 4-10 authentic In-Text questions (or empty array for subjects like Maths/English without separate In-Text boxes)
                - exerciseQuestions: array of 8-20 complete Chapter Exercise questions with thorough step-by-step solutions.
            """.trimIndent()

            val jsonText = streamWithFallback(primaryNcertModel, fallbackNcertModel, prompt)
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty NCERT response."))
            }

            val root = JSONObject(jsonText)
            fun parseList(arrName: String, prefix: String, fallbackHi: String, fallbackEn: String): List<NcertQuestion> {
                val arr = root.optJSONArray(arrName) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val qHi = obj.optString("question_hi").trim()
                        val qEn = obj.optString("question_en").trim()
                        val aHi = obj.optString("answer_hi").trim()
                        val aEn = obj.optString("answer_en").trim()
                        if ((qHi.isEmpty() && qEn.isEmpty()) || (aHi.isEmpty() && aEn.isEmpty())) continue
                        add(
                            NcertQuestion(
                                id = "${chapter.chapterKey}_${prefix}_${i + 1}".take(64),
                                label_hi = obj.optString("label_hi").trim().ifEmpty { "$fallbackHi ${i + 1}" }.take(80),
                                label_en = obj.optString("label_en").trim().ifEmpty { "$fallbackEn ${i + 1}" }.take(80),
                                question_hi = qHi.ifEmpty { qEn }.take(2500),
                                question_en = qEn.ifEmpty { qHi }.take(2500),
                                answer_hi = aHi.ifEmpty { aEn }.take(3500),
                                answer_en = aEn.ifEmpty { aHi }.take(3500)
                            )
                        )
                    }
                }
            }

            val intext = parseList("intextQuestions", "in", "पाठ के भीतर · प्र.", "In-Text · Q")
            val exercise = parseList("exerciseQuestions", "ex", "अभ्यास · प्र.", "Exercise · Q")
            if (exercise.isEmpty()) {
                Result.failure(IllegalStateException("AI generated 0 exercise questions."))
            } else {
                Result.success(PreloadedNcertPayload(intextQuestions = intext, exerciseQuestions = exercise))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI NCERT generation timed out", e)
            Result.failure(IllegalStateException("NCERT AI generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI NCERT generation failed", e)
            Result.failure(e)
        }
    }
}
