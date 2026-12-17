package com.example.data

import android.content.Context
import com.example.model.ClassLevel
import com.example.model.ModelPaperCatalogItem
import com.example.model.NcertIndexMeta
import com.example.model.PreloadedNcertPayload
import com.example.model.QuizQuestion
import com.example.model.SeedQuizRoom
import com.example.model.SyllabusChapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LocalAssetsDataSource(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private var cachedSyllabus: List<SyllabusChapter>? = null
    private var cachedModelPapers: List<ModelPaperCatalogItem>? = null
    private var cachedChapterBankIndex: Map<String, Int>? = null
    private var cachedNcertIndex: Map<String, NcertIndexMeta>? = null

    suspend fun getSyllabus(): List<SyllabusChapter> = withContext(Dispatchers.IO) {
        cachedSyllabus?.let { return@withContext it }
        val text = context.assets.open("syllabus.json").bufferedReader().use { it.readText() }
        val list = json.decodeFromString<List<SyllabusChapter>>(text)
        cachedSyllabus = list
        list
    }

    suspend fun getSyllabusForClass(classLevel: ClassLevel, subject: String = "All"): List<SyllabusChapter> {
        return getSyllabus().filter { ch ->
            ch.classLevel == classLevel.value && (subject == "All" || ch.subject == subject)
        }
    }

    suspend fun getChapterByKey(chapterKey: String): SyllabusChapter? {
        return getSyllabus().firstOrNull { it.chapterKey == chapterKey }
    }

    suspend fun getModelPapers(classLevel: ClassLevel): List<ModelPaperCatalogItem> =
        withContext(Dispatchers.IO) {
            val all = cachedModelPapers ?: run {
                val text = context.assets.open("model_papers.json").bufferedReader().use { it.readText() }
                json.decodeFromString<List<ModelPaperCatalogItem>>(text).also { cachedModelPapers = it }
            }
            all.filter { it.classLevel == classLevel.value }
        }

    suspend fun getSeedQuizzes(): List<SeedQuizRoom> = withContext(Dispatchers.IO) {
        val text = context.assets.open("seed_quizzes.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<SeedQuizRoom>>(text)
    }

    suspend fun getPreloadedChapterBankIndex(): Map<String, Int> = withContext(Dispatchers.IO) {
        cachedChapterBankIndex?.let { return@withContext it }
        val text = context.assets.open("chapter_bank/index.json").bufferedReader().use { it.readText() }
        val map = json.decodeFromString<Map<String, Int>>(text)
        cachedChapterBankIndex = map
        map
    }

    suspend fun getPreloadedChapterQuestions(chapterKey: String): List<QuizQuestion>? =
        withContext(Dispatchers.IO) {
            val index = getPreloadedChapterBankIndex()
            if (!index.containsKey(chapterKey)) return@withContext null
            try {
                val text = context.assets.open("chapter_bank/$chapterKey.json")
                    .bufferedReader().use { it.readText() }
                json.decodeFromString<List<QuizQuestion>>(text)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun getPreloadedNcertIndex(): Map<String, NcertIndexMeta> = withContext(Dispatchers.IO) {
        cachedNcertIndex?.let { return@withContext it }
        val text = context.assets.open("ncert/index.json").bufferedReader().use { it.readText() }
        val map = json.decodeFromString<Map<String, NcertIndexMeta>>(text)
        cachedNcertIndex = map
        map
    }

    suspend fun getPreloadedNcertChapter(chapterKey: String): PreloadedNcertPayload? =
        withContext(Dispatchers.IO) {
            val index = getPreloadedNcertIndex()
            if (!index.containsKey(chapterKey)) return@withContext null
            try {
                val text = context.assets.open("ncert/$chapterKey.json")
                    .bufferedReader().use { it.readText() }
                json.decodeFromString<PreloadedNcertPayload>(text)
            } catch (_: Exception) {
                null
            }
        }
}
