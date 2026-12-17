package com.example.repository

import android.content.Context
import com.example.data.I18n
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.StudentHistoryEntry
import com.example.model.StudentRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudentProfileRepository(
    context: Context,
    private val db: FirebaseFirestore
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "upboard_arena_ui_prefs_v1",
        Context.MODE_PRIVATE
    )
    private val auth = FirebaseAuth.getInstance()

    companion object {
        private const val KEY_LANG = "lang"
        private const val KEY_SOUND = "sound_enabled"
        private val ADMIN_EMAILS = setOf(
            "signature4748@gmail.com",
            "akasharyan4748@gmail.com"
        )
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing student profile.")

    fun loadLanguage(): Language = Language.fromCode(prefs.getString(KEY_LANG, "hi"))

    fun saveLanguage(lang: Language) {
        prefs.edit().putString(KEY_LANG, lang.code).apply()
    }

    fun loadSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)

    fun saveSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    suspend fun checkIsUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (user.isEmailVerified && email in ADMIN_EMAILS) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeStudentProfile(): Flow<StudentRecord?> = flow {
        val uid = requireUserId()
        val path = "students/$uid"
        emitAll(
            db.collection("students").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        StudentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(
        studentName: String,
        rollNumber: String,
        classLevel: ClassLevel
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "students/$uid"
        return try {
            val cleanName = studentName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Student name is required." }
            val cleanRoll = rollNumber.trim().take(40)
            val docRef = db.collection("students").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to cleanName,
                        "rollNumber" to cleanRoll,
                        "classLevel" to classLevel.value,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to cleanName,
                        "rollNumber" to cleanRoll,
                        "classLevel" to classLevel.value,
                        "totalQuizzesTaken" to 0,
                        "totalCorrect" to 0,
                        "totalQuestions" to 0,
                        "bestScore" to 0,
                        "currentStreak" to 0,
                        "longestStreak" to 0,
                        "lastStudyDate" to "",
                        "recentHistory" to emptyList<Map<String, Any>>(),
                        "bookmarkedChapters" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClassLevel(classLevel: ClassLevel, currentProfile: StudentRecord?): Result<Unit> {
        val name = currentProfile?.studentName?.ifBlank { null }
            ?: auth.currentUser?.displayName?.ifBlank { null }
            ?: "UP Board Student"
        val roll = currentProfile?.rollNumber.orEmpty()
        return saveProfile(name, roll, classLevel)
    }

    suspend fun recordCompletedQuiz(
        currentProfile: StudentRecord?,
        entry: StudentHistoryEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "students/$uid"
        return try {
            val docRef = db.collection("students").document(uid)
            val snap = docRef.get().await()
            val base = currentProfile ?: StudentRecord(
                userId = uid,
                studentName = auth.currentUser?.displayName?.take(80).orEmpty().ifBlank { "UP Board Student" },
                rollNumber = "",
                classLevel = "10th"
            )
            val (nextCurrentStreak, nextLongestStreak, todayDate) = I18n.computeNextStreak(
                currentStreak = base.currentStreak,
                longestStreak = base.longestStreak,
                lastStudyDate = base.lastStudyDate
            )
            val updatedHistory = (listOf(entry) + base.recentHistory)
                .take(20)
                .map { it.toFirestoreMap() }
            val nextQuizzes = base.totalQuizzesTaken + 1
            val nextCorrect = base.totalCorrect + entry.correctCount
            val nextTotal = base.totalQuestions + entry.totalQuestions
            val nextBest = maxOf(base.bestScore, entry.score)

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "totalQuizzesTaken" to nextQuizzes,
                        "totalCorrect" to nextCorrect,
                        "totalQuestions" to nextTotal,
                        "bestScore" to nextBest,
                        "currentStreak" to nextCurrentStreak,
                        "longestStreak" to nextLongestStreak,
                        "lastStudyDate" to todayDate,
                        "recentHistory" to updatedHistory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to base.studentName,
                        "rollNumber" to base.rollNumber,
                        "classLevel" to base.classLevel,
                        "totalQuizzesTaken" to nextQuizzes,
                        "totalCorrect" to nextCorrect,
                        "totalQuestions" to nextTotal,
                        "bestScore" to nextBest,
                        "currentStreak" to nextCurrentStreak,
                        "longestStreak" to nextLongestStreak,
                        "lastStudyDate" to todayDate,
                        "recentHistory" to updatedHistory,
                        "bookmarkedChapters" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        chapterKey: String,
        currentProfile: StudentRecord?
    ): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "students/$uid"
        return try {
            val docRef = db.collection("students").document(uid)
            val currentList = currentProfile?.bookmarkedChapters.orEmpty()
            val added: Boolean
            val nextList = if (chapterKey in currentList) {
                added = false
                currentList.filterNot { it == chapterKey }
            } else {
                added = true
                (listOf(chapterKey) + currentList).distinct().take(100)
            }
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "bookmarkedChapters" to nextList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val fallbackName = currentProfile?.studentName?.ifBlank { null }
                    ?: auth.currentUser?.displayName?.ifBlank { null }
                    ?: "UP Board Student"
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to fallbackName.take(80),
                        "rollNumber" to currentProfile?.rollNumber.orEmpty().take(40),
                        "classLevel" to (currentProfile?.classLevel ?: "10th"),
                        "totalQuizzesTaken" to 0,
                        "totalCorrect" to 0,
                        "totalQuestions" to 0,
                        "bestScore" to 0,
                        "currentStreak" to 0,
                        "longestStreak" to 0,
                        "lastStudyDate" to "",
                        "recentHistory" to emptyList<Map<String, Any>>(),
                        "bookmarkedChapters" to nextList,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(added)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
