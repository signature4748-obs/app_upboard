package com.example.repository

import com.example.data.LocalAssetsDataSource
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ChapterBankMeta
import com.example.model.ClassLevel
import com.example.model.QuizQuestion
import com.example.model.SyllabusChapter
import com.google.firebase.auth.FirebaseAuth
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

class ChapterBankRepository(
    private val db: FirebaseFirestore,
    private val localAssets: LocalAssetsDataSource,
    private val aiRepo: AiGenerationRepository
) {
    private val auth = FirebaseAuth.getInstance()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing chapter banks.")

    fun observeChapterBankMeta(classLevel: ClassLevel): Flow<Map<String, ChapterBankMeta>> = flow {
        val uid = requireUserId()
        val path = "chapter_bank_meta"
        emitAll(
            db.collection(path)
                .whereEqualTo("classLevel", classLevel.value)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toObject(ChapterBankMeta::class.java) }
                        .associateBy { it.chapterKey }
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

    suspend fun getCachedChapterQuestions(chapterKey: String): List<QuizQuestion>? {
        val path = "chapter_bank/$chapterKey"
        return try {
            requireUserId()
            val snap = db.collection("chapter_bank").document(chapterKey).get().await()
            if (!snap.exists()) return null
            val rawList = snap.get("questions") as? List<*> ?: return null
            val questions = rawList.mapIndexedNotNull { idx, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                QuizQuestion(
                    id = (map["id"] as? String).orEmpty().ifBlank { "cb_$idx" },
                    question_hi = (map["question_hi"] as? String).orEmpty(),
                    question_en = (map["question_en"] as? String).orEmpty(),
                    options_hi = ((map["options_hi"] as? List<*>)?.map { it?.toString().orEmpty() } ?: emptyList()),
                    options_en = ((map["options_en"] as? List<*>)?.map { it?.toString().orEmpty() } ?: emptyList()),
                    correctIndex = (map["correctIndex"] as? Number)?.toInt()?.coerceIn(0, 3) ?: 0,
                    explanation_hi = (map["explanation_hi"] as? String).orEmpty(),
                    explanation_en = (map["explanation_en"] as? String).orEmpty()
                )
            }
            questions.takeIf { it.isNotEmpty() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun getOrLoadChapterBank(
        chapter: SyllabusChapter,
        onProgressMessage: ((String) -> Unit)? = null
    ): Result<List<QuizQuestion>> {
        return try {
            requireUserId()
            onProgressMessage?.invoke("checking")
            // 1. Check Firestore cache
            val firestoreCached = getCachedChapterQuestions(chapter.chapterKey)
            if (!firestoreCached.isNullOrEmpty()) {
                return Result.success(firestoreCached)
            }

            // 2. Check bundled offline UP Board bank (86 chapters pre-bundled)
            val preloaded = localAssets.getPreloadedChapterQuestions(chapter.chapterKey)
            if (!preloaded.isNullOrEmpty()) {
                // Persist once in background-safe manner; even if offline/rules conflict, still return preloaded
                persistNewChapterBank(chapter, preloaded)
                return Result.success(preloaded)
            }

            // 3. Generate fresh 38 MCQs via Firebase AI Logic and cache permanently
            onProgressMessage?.invoke("generating")
            val generatedResult = aiRepo.generateChapterMcqs(chapter, count = 38)
            val generated = generatedResult.getOrElse { return Result.failure(it) }
            persistNewChapterBank(chapter, generated)
            Result.success(generated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun persistNewChapterBank(
        chapter: SyllabusChapter,
        questions: List<QuizQuestion>
    ): Result<Int> {
        val clean = questions.take(150).map { it.toFirestoreMap() }
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Empty questions list"))
        val path = "chapter_bank/${chapter.chapterKey}"
        return try {
            requireUserId()
            val bankRef = db.collection("chapter_bank").document(chapter.chapterKey)
            val metaRef = db.collection("chapter_bank_meta").document(chapter.chapterKey)
            val batch = db.batch()
            batch.set(
                bankRef,
                mapOf(
                    "chapterKey" to chapter.chapterKey,
                    "classLevel" to chapter.classLevel,
                    "subject" to chapter.subject,
                    "chapterNumber" to chapter.chapterNumber,
                    "title_hi" to chapter.title_hi.take(160),
                    "title_en" to chapter.title_en.take(160),
                    "questionCount" to clean.size,
                    "questions" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                metaRef,
                mapOf(
                    "chapterKey" to chapter.chapterKey,
                    "classLevel" to chapter.classLevel,
                    "subject" to chapter.subject,
                    "chapterNumber" to chapter.chapterNumber,
                    "questionCount" to clean.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(clean.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertChapterBankAdmin(
        chapter: SyllabusChapter,
        questions: List<QuizQuestion>
    ): Result<Int> {
        val clean = questions.take(150).map { it.toFirestoreMap() }
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Chapter bank must have at least 1 question."))
        val path = "chapter_bank/${chapter.chapterKey}"
        return try {
            requireUserId()
            val bankRef = db.collection("chapter_bank").document(chapter.chapterKey)
            val metaRef = db.collection("chapter_bank_meta").document(chapter.chapterKey)
            val existing = bankRef.get().await()
            val batch = db.batch()
            if (existing.exists()) {
                batch.update(
                    bankRef,
                    mapOf(
                        "title_hi" to chapter.title_hi.take(160),
                        "title_en" to chapter.title_en.take(160),
                        "questionCount" to clean.size,
                        "questions" to clean,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val metaExists = metaRef.get().await().exists()
                if (metaExists) {
                    batch.update(
                        metaRef,
                        mapOf(
                            "questionCount" to clean.size,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        metaRef,
                        mapOf(
                            "chapterKey" to chapter.chapterKey,
                            "classLevel" to chapter.classLevel,
                            "subject" to chapter.subject,
                            "chapterNumber" to chapter.chapterNumber,
                            "questionCount" to clean.size,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.set(
                    bankRef,
                    mapOf(
                        "chapterKey" to chapter.chapterKey,
                        "classLevel" to chapter.classLevel,
                        "subject" to chapter.subject,
                        "chapterNumber" to chapter.chapterNumber,
                        "title_hi" to chapter.title_hi.take(160),
                        "title_en" to chapter.title_en.take(160),
                        "questionCount" to clean.size,
                        "questions" to clean,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    metaRef,
                    mapOf(
                        "chapterKey" to chapter.chapterKey,
                        "classLevel" to chapter.classLevel,
                        "subject" to chapter.subject,
                        "chapterNumber" to chapter.chapterNumber,
                        "questionCount" to clean.size,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(clean.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
