package com.example.repository

import com.example.data.LocalAssetsDataSource
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ClassLevel
import com.example.model.NcertChapterDoc
import com.example.model.NcertChapterMeta
import com.example.model.NcertQuestion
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

class NcertRepository(
    private val db: FirebaseFirestore,
    private val localAssets: LocalAssetsDataSource,
    private val aiRepo: AiGenerationRepository
) {
    private val auth = FirebaseAuth.getInstance()

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing NCERT chapters.")

    fun observeNcertMeta(classLevel: ClassLevel): Flow<Map<String, NcertChapterMeta>> = flow {
        val uid = requireUserId()
        val path = "ncert_chapters_meta"
        emitAll(
            db.collection(path)
                .whereEqualTo("classLevel", classLevel.value)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toObject(NcertChapterMeta::class.java) }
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

    private fun parseNcertList(raw: Any?): List<NcertQuestion> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapIndexedNotNull { idx, item ->
            val m = item as? Map<*, *> ?: return@mapIndexedNotNull null
            NcertQuestion(
                id = (m["id"] as? String).orEmpty().ifBlank { "nq_$idx" },
                label_hi = (m["label_hi"] as? String).orEmpty(),
                label_en = (m["label_en"] as? String).orEmpty(),
                question_hi = (m["question_hi"] as? String).orEmpty(),
                question_en = (m["question_en"] as? String).orEmpty(),
                answer_hi = (m["answer_hi"] as? String).orEmpty(),
                answer_en = (m["answer_en"] as? String).orEmpty()
            )
        }
    }

    suspend fun getOrLoadNcertChapter(chapter: SyllabusChapter): Result<NcertChapterDoc> {
        val path = "ncert_chapters/${chapter.chapterKey}"
        return try {
            requireUserId()
            // 1. Check Firestore cache
            val snap = db.collection("ncert_chapters").document(chapter.chapterKey).get().await()
            if (snap.exists()) {
                val intext = parseNcertList(snap.get("intextQuestions"))
                val exercise = parseNcertList(snap.get("exerciseQuestions"))
                if (exercise.isNotEmpty()) {
                    return Result.success(
                        NcertChapterDoc(
                            id = snap.id,
                            chapterKey = chapter.chapterKey,
                            classLevel = chapter.classLevel,
                            subject = chapter.subject,
                            chapterNumber = chapter.chapterNumber,
                            title_hi = (snap.getString("title_hi") ?: chapter.title_hi),
                            title_en = (snap.getString("title_en") ?: chapter.title_en),
                            intextCount = intext.size,
                            exerciseCount = exercise.size,
                            intextQuestions = intext,
                            exerciseQuestions = exercise
                        )
                    )
                }
            }

            // 2. Check bundled offline NCERT archive (51 chapters pre-bundled)
            val preloaded = localAssets.getPreloadedNcertChapter(chapter.chapterKey)
            if (preloaded != null && preloaded.exerciseQuestions.isNotEmpty()) {
                persistNewNcertChapter(chapter, preloaded.intextQuestions, preloaded.exerciseQuestions)
                return Result.success(
                    NcertChapterDoc(
                        chapterKey = chapter.chapterKey,
                        classLevel = chapter.classLevel,
                        subject = chapter.subject,
                        chapterNumber = chapter.chapterNumber,
                        title_hi = chapter.title_hi,
                        title_en = chapter.title_en,
                        intextCount = preloaded.intextQuestions.size,
                        exerciseCount = preloaded.exerciseQuestions.size,
                        intextQuestions = preloaded.intextQuestions,
                        exerciseQuestions = preloaded.exerciseQuestions
                    )
                )
            }

            // 3. Generate via Firebase AI Logic
            val generated = aiRepo.generateNcertChapter(chapter).getOrElse {
                return Result.failure(it)
            }
            persistNewNcertChapter(chapter, generated.intextQuestions, generated.exerciseQuestions)
            Result.success(
                NcertChapterDoc(
                    chapterKey = chapter.chapterKey,
                    classLevel = chapter.classLevel,
                    subject = chapter.subject,
                    chapterNumber = chapter.chapterNumber,
                    title_hi = chapter.title_hi,
                    title_en = chapter.title_en,
                    intextCount = generated.intextQuestions.size,
                    exerciseCount = generated.exerciseQuestions.size,
                    intextQuestions = generated.intextQuestions,
                    exerciseQuestions = generated.exerciseQuestions
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private suspend fun persistNewNcertChapter(
        chapter: SyllabusChapter,
        intextRaw: List<NcertQuestion>,
        exerciseRaw: List<NcertQuestion>
    ) {
        val intext = intextRaw.take(60).map { it.toFirestoreMap() }
        val exercise = exerciseRaw.take(80).map { it.toFirestoreMap() }
        if (exercise.isEmpty()) return

        val path = "ncert_chapters/${chapter.chapterKey}"
        try {
            val batch = db.batch()
            batch.set(
                db.collection("ncert_chapters").document(chapter.chapterKey),
                mapOf(
                    "chapterKey" to chapter.chapterKey,
                    "classLevel" to chapter.classLevel,
                    "subject" to chapter.subject,
                    "chapterNumber" to chapter.chapterNumber,
                    "title_hi" to chapter.title_hi.take(160),
                    "title_en" to chapter.title_en.take(160),
                    "intextCount" to intext.size,
                    "exerciseCount" to exercise.size,
                    "intextQuestions" to intext,
                    "exerciseQuestions" to exercise,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("ncert_chapters_meta").document(chapter.chapterKey),
                mapOf(
                    "chapterKey" to chapter.chapterKey,
                    "classLevel" to chapter.classLevel,
                    "subject" to chapter.subject,
                    "chapterNumber" to chapter.chapterNumber,
                    "intextCount" to intext.size,
                    "exerciseCount" to exercise.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }
}
