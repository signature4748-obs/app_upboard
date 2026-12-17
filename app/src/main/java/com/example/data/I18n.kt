package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.Language
import com.example.model.QuizQuestion
import com.example.model.QuizRoom
import com.example.model.QuizStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object I18n {

    val SUBJECT_PREFIX = mapOf(
        "Science" to "SCI",
        "Physics" to "PHY",
        "Chemistry" to "CHM",
        "Biology" to "BIO",
        "Maths" to "MTH",
        "Social Science" to "SST",
        "Hindi" to "HIN",
        "General Hindi" to "HIN",
        "English" to "ENG"
    )

    private val SUBJECT_HI = mapOf(
        "All" to "सभी विषय",
        "Science" to "विज्ञान",
        "Physics" to "भौतिक विज्ञान",
        "Chemistry" to "रसायन विज्ञान",
        "Biology" to "जीव विज्ञान",
        "Maths" to "गणित",
        "Social Science" to "सामाजिक विज्ञान",
        "Hindi" to "हिन्दी",
        "General Hindi" to "सामान्य हिन्दी",
        "English" to "अंग्रेज़ी"
    )

    fun subjectLabel(subject: String, lang: Language): String {
        return if (lang == Language.HI) {
            SUBJECT_HI[subject] ?: subject
        } else {
            if (subject == "All") "All Subjects" else subject
        }
    }

    fun classSubjects(classLevelValue: String): List<String> =
        if (classLevelValue == "10th") {
            listOf("All", "Science", "Maths", "Social Science", "Hindi", "English")
        } else {
            listOf("All", "Physics", "Chemistry", "Biology", "Maths", "Hindi", "English")
        }

    fun t(lang: Language, hi: String, en: String): String =
        if (lang == Language.HI) hi else en

    fun sanitizeRoomCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(32)

    fun buildAttemptId(rollNumber: String, studentName: String, uid: String): String {
        val cleanRoll = rollNumber.trim().lowercase().replace(Regex("[^a-z0-9]"), "").take(24)
        val cleanName = studentName.trim().lowercase().replace(Regex("[^a-z0-9]"), "").take(24)
        val cleanUid = uid.take(12)
        return "r_${cleanRoll.ifEmpty { "x" }}_${cleanName.ifEmpty { "stu" }}_$cleanUid"
    }

    fun getQuizStatus(quiz: QuizRoom): QuizStatus {
        if (quiz.mode == "practice") return QuizStatus.LIVE
        return try {
            val start = LocalDateTime.parse("${quiz.scheduledDate}T${quiz.scheduledTime}:00")
            val totalSeconds = (quiz.questionCount.coerceAtLeast(1) * quiz.timePerQuestion) + 900L
            val end = start.plusSeconds(totalSeconds)
            val now = LocalDateTime.now()
            when {
                now.isBefore(start) -> QuizStatus.UPCOMING
                !now.isAfter(end) -> QuizStatus.LIVE
                else -> QuizStatus.COMPLETED
            }
        } catch (_: Exception) {
            QuizStatus.LIVE
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            "%d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%d:%02d".format(mins, secs)
        }
    }

    fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun computeNextStreak(
        currentStreak: Int,
        longestStreak: Int,
        lastStudyDate: String
    ): Triple<Int, Int, String> {
        val today = todayIso()
        if (lastStudyDate == today) {
            return Triple(currentStreak.coerceAtLeast(1), maxOf(longestStreak, currentStreak.coerceAtLeast(1)), today)
        }
        val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val nextCurrent = if (lastStudyDate == yesterday) currentStreak + 1 else 1
        val nextLongest = maxOf(longestStreak, nextCurrent)
        return Triple(nextCurrent, nextLongest, today)
    }

    data class DayActivity(val label: String, val isoDate: String, val completed: Boolean, val isToday: Boolean)

    fun getLast7DaysActivity(
        historyDates: Set<String>,
        lastStudyDate: String,
        lang: Language
    ): List<DayActivity> {
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val iso = d.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val label = if (lang == Language.HI) {
                when (d.dayOfWeek.value) {
                    1 -> "सो"
                    2 -> "मं"
                    3 -> "बु"
                    4 -> "गु"
                    5 -> "शु"
                    6 -> "श"
                    else -> "र"
                }
            } else {
                d.dayOfWeek.name.take(2)
            }
            DayActivity(
                label = label,
                isoDate = iso,
                completed = historyDates.contains(iso) || lastStudyDate == iso,
                isToday = offset == 0
            )
        }
    }

    fun buildQuestionHint(question: QuizQuestion, lang: Language): String {
        val rawExplanation = (if (lang == Language.HI) question.explanation_hi else question.explanation_en)
            .ifBlank { if (lang == Language.HI) question.explanation_en else question.explanation_hi }
            .trim()
        val correctOption = (if (lang == Language.HI) {
            question.options_hi.getOrNull(question.correctIndex)
        } else {
            question.options_en.getOrNull(question.correctIndex)
        }).orEmpty().trim()

        if (rawExplanation.isEmpty()) {
            return if (lang == Language.HI) {
                "पहले प्रश्न के मुख्य शब्द और इकाई/मात्रक ध्यान से पढ़ें, फिर गलत विकल्पों को क्रमशः हटाएँ।"
            } else {
                "Focus on the key concept and units in the question first, then eliminate clearly mismatched options."
            }
        }

        // Extract first sentence
        val firstSentence = rawExplanation
            .split(Regex("(?<=[।.!?])\\s+"))
            .firstOrNull()
            ?.trim()
            .orEmpty()
            .ifEmpty { rawExplanation }
            .take(180)

        var masked = firstSentence
        if (correctOption.length >= 3 && !firstSentence.equals(correctOption, ignoreCase = true)) {
            val escaped = Regex.escape(correctOption)
            masked = masked.replace(Regex(escaped, RegexOption.IGNORE_CASE), "_____")
        }
        return if (masked.contains("_____") && masked.replace("_____", "").trim().length < 15) {
            if (lang == Language.HI) {
                "मुख्य सूत्र या परिभाषा को याद करें — सही उत्तर विकल्पों में से केवल एक से सटीक मेल खाता है।"
            } else {
                "Recall the underlying formula or definition — only one option fits the core condition accurately."
            }
        } else {
            masked
        }
    }
}

object QuizAudioPlayer {
    private const val SAMPLE_RATE = 22050

    fun playCorrect() {
        playNotes(
            listOf(
                Triple(523.25, 0.12, 0.25),
                Triple(659.25, 0.20, 0.30)
            )
        )
    }

    fun playIncorrect() {
        playNotes(
            listOf(
                Triple(293.66, 0.12, 0.18),
                Triple(220.00, 0.18, 0.20)
            )
        )
    }

    private fun playNotes(notes: List<Triple<Double, Double, Double>>) {
        thread(start = true, isDaemon = true) {
            try {
                val totalSamples = notes.sumOf { (it.second * SAMPLE_RATE).toInt() }
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durationSec, amp) in notes) {
                    val count = (durationSec * SAMPLE_RATE).toInt()
                    for (i in 0 until count) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val envelope = (1.0 - exp(-t * 60.0)) * exp(-t * 8.0)
                        val sample = sin(2.0 * PI * freq * t) * envelope * amp
                        buffer[offset + i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    offset += count
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep((notes.sumOf { it.second } * 1000).toLong() + 80)
                track.release()
            } catch (_: Exception) {
                // Gracefully ignore audio errors on headless/muted devices
            }
        }
    }
}
