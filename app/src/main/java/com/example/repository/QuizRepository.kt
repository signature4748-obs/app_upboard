package com.example.repository

import com.example.data.I18n
import com.example.data.LocalAssetsDataSource
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ClassLevel
import com.example.model.LeaderboardAttempt
import com.example.model.QuizRoom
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

class QuizRepository(
    private val db: FirebaseFirestore,
    private val localAssets: LocalAssetsDataSource
) {
    private val auth = FirebaseAuth.getInstance()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeActiveQuizzes(classLevel: ClassLevel): Flow<List<QuizRoom>> = flow {
        val uid = requireUserId()
        val path = "quizzes"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .whereEqualTo("classLevel", classLevel.value)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toObject(QuizRoom::class.java) }
                        .sortedByDescending { it.scheduledDate + "T" + it.scheduledTime }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllQuizzesAdmin(): Flow<List<QuizRoom>> = flow {
        val uid = requireUserId()
        val path = "quizzes"
        emitAll(
            db.collection(path)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toObject(QuizRoom::class.java) }
                        .sortedByDescending { "${it.scheduledDate}T${it.scheduledTime}" }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchQuizByRoomCode(rawCode: String): Result<QuizRoom?> {
        val code = I18n.sanitizeRoomCode(rawCode)
        val path = "quizzes/$code"
        return try {
            requireUserId()
            require(code.length >= 3) { "Room code must be at least 3 characters." }
            val snap = db.collection("quizzes").document(code).get().await()
            if (!snap.exists()) return Result.success(null)
            Result.success(snap.toObject(QuizRoom::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveQuizRoom(room: QuizRoom, isEdit: Boolean): Result<Unit> {
        val code = I18n.sanitizeRoomCode(room.roomCode)
        val path = "quizzes/$code"
        return try {
            val uid = requireUserId()
            require(code.length >= 3) { "Room code must be at least 3 alphanumeric characters." }
            require(room.questions.isNotEmpty()) { "Quiz must contain at least 1 question." }
            val docRef = db.collection("quizzes").document(code)
            if (isEdit) {
                docRef.update(room.copy(roomCode = code).toUpdateMap()).await()
            } else {
                docRef.set(room.copy(roomCode = code).toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleQuizActive(roomCode: String, active: Boolean): Result<Unit> {
        val code = I18n.sanitizeRoomCode(roomCode)
        val path = "quizzes/$code"
        return try {
            requireUserId()
            db.collection("quizzes").document(code).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuizRoom(roomCode: String): Result<Unit> {
        val code = I18n.sanitizeRoomCode(roomCode)
        val path = "quizzes/$code"
        return try {
            requireUserId()
            val lbSnap = db.collection("quizzes").document(code).collection("leaderboard").get().await()
            val batch = db.batch()
            lbSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("quizzes").document(code))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleQuizzes(): Result<Int> {
        val path = "quizzes"
        return try {
            val uid = requireUserId()
            val seeds = localAssets.getSeedQuizzes()
            val today = I18n.todayIso()
            val batch = db.batch()
            var createdCount = 0
            seeds.forEach { seed ->
                val docRef = db.collection(path).document(seed.roomCode)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    val cleanQuestions = seed.questions.take(60).map { it.toFirestoreMap() }
                    val payload = mapOf(
                        "roomCode" to seed.roomCode,
                        "classLevel" to seed.classLevel,
                        "subject" to seed.subject,
                        "chapterNumber" to seed.chapterNumber,
                        "title_hi" to seed.title_hi,
                        "title_en" to seed.title_en,
                        "mode" to seed.mode,
                        "scheduledDate" to today,
                        "scheduledTime" to seed.scheduledTime,
                        "timePerQuestion" to seed.timePerQuestion,
                        "active" to true,
                        "questionCount" to cleanQuestions.size,
                        "questions" to cleanQuestions,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, payload)
                    createdCount += 1
                }
            }
            if (createdCount > 0) {
                batch.commit().await()
            }
            Result.success(createdCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(roomCode: String): Flow<List<LeaderboardAttempt>> = flow {
        val uid = requireUserId()
        val cleanCode = I18n.sanitizeRoomCode(roomCode)
        val path = "quizzes/$cleanCode/leaderboard"
        emitAll(
            db.collection("quizzes").document(cleanCode).collection("leaderboard")
                .whereEqualTo("roomCode", cleanCode)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull {
                            it.toObject(
                                LeaderboardAttempt::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .sortedWith(
                            compareByDescending<LeaderboardAttempt> { it.score }
                                .thenBy { it.timeTaken }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitLeaderboardAttempt(
        roomCode: String,
        studentName: String,
        rollNumber: String,
        score: Int,
        baseScore: Int,
        speedBonus: Int,
        correctCount: Int,
        totalQuestions: Int,
        accuracy: Int,
        timeTaken: Int
    ): Result<Boolean> {
        val cleanCode = I18n.sanitizeRoomCode(roomCode)
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val effectiveRoll = rollNumber.trim().ifBlank { "STU_${uid.take(6).uppercase()}" }.take(40)
        val attemptId = I18n.buildAttemptId(effectiveRoll, studentName, uid)
        val path = "quizzes/$cleanCode/leaderboard/$attemptId"
        return try {
            val docRef = db.collection("quizzes")
                .document(cleanCode)
                .collection("leaderboard")
                .document(attemptId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(false) // Already submitted official attempt
            }
            val safeTotal = totalQuestions.coerceIn(1, 60)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val safeBase = baseScore.coerceIn(0, 6000)
            val safeBonus = speedBonus.coerceIn(0, 5000)
            val payload = mapOf(
                "userId" to uid,
                "studentName" to studentName.trim().take(80).ifEmpty { "Student" },
                "rollNumber" to effectiveRoll,
                "roomCode" to cleanCode,
                "score" to (safeBase + safeBonus).coerceAtMost(10000),
                "baseScore" to safeBase,
                "speedBonus" to safeBonus,
                "correctCount" to safeCorrect,
                "totalQuestions" to safeTotal,
                "accuracy" to accuracy.coerceIn(0, 100),
                "timeTaken" to timeTaken.coerceIn(0, 7200),
                "submittedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetLeaderboard(roomCode: String): Result<Unit> {
        val cleanCode = I18n.sanitizeRoomCode(roomCode)
        val path = "quizzes/$cleanCode/leaderboard"
        return try {
            requireUserId()
            val snap = db.collection("quizzes").document(cleanCode).collection("leaderboard").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
