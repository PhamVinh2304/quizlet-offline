package com.hsa.quizletoffline.data.repository

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.hsa.quizletoffline.data.local.QuizletDao
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.FolderEntity
import com.hsa.quizletoffline.data.local.entity.HighScoreEntity
import com.hsa.quizletoffline.data.local.entity.ReviewLogEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity
import com.hsa.quizletoffline.data.local.entity.StudySetWithCards
import com.hsa.quizletoffline.data.remote.DictionaryApiService
import com.hsa.quizletoffline.data.remote.NetworkModule
import com.hsa.quizletoffline.data.remote.TranslationApiService
import com.hsa.quizletoffline.data.remote.WordAutoFillResult
import com.hsa.quizletoffline.domain.Sm2Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

data class QuizletBackupPayload(
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val folders: List<FolderEntity> = emptyList(),
    val sets: List<BackupSetEntry> = emptyList()
)

data class BackupSetEntry(
    val studySet: StudySetEntity,
    val cards: List<FlashcardEntity>
)

class QuizletRepository(
    private val dao: QuizletDao,
    private val dictionaryApi: DictionaryApiService = NetworkModule.dictionaryApi,
    private val translationApi: TranslationApiService = NetworkModule.translationApi
) {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    // --- Reactive Observations ---

    fun observeAllSets(): Flow<List<StudySetWithCards>> = dao.observeAllSetsWithCards()

    fun observeSetById(setId: Long): Flow<StudySetWithCards?> = dao.observeSetWithCards(setId)

    fun observeAllFolders(): Flow<List<FolderEntity>> = dao.observeAllFolders()

    fun observeDueCards(nowMillis: Long = System.currentTimeMillis()): Flow<List<FlashcardEntity>> =
        dao.observeDueCards(nowMillis)

    /** Skill 4: Auto "Error Vault" Smart Deck */
    fun observeErrorVaultCards(): Flow<List<FlashcardEntity>> = dao.observeErrorVaultCards()

    fun observeTodayReviewCount(): Flow<Int> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return dao.observeTodayReviewCount(cal.timeInMillis)
    }

    fun observeHighScores(setId: Long, modeName: String): Flow<List<HighScoreEntity>> =
        dao.observeHighScores(setId, modeName)

    // --- CRUD Operations ---

    suspend fun getSetOnce(setId: Long): StudySetWithCards? = withContext(Dispatchers.IO) {
        dao.getSetWithCardsOnce(setId)
    }

    suspend fun getDueCardsOnce(): List<FlashcardEntity> = withContext(Dispatchers.IO) {
        dao.getDueCardsOnce(System.currentTimeMillis())
    }

    suspend fun getErrorVaultCardsOnce(): List<FlashcardEntity> = withContext(Dispatchers.IO) {
        dao.getErrorVaultCardsOnce()
    }

    suspend fun getAllCardsOnce(): List<FlashcardEntity> = withContext(Dispatchers.IO) {
        dao.getAllCardsOnce()
    }

    suspend fun getWidgetCard(): FlashcardEntity? = withContext(Dispatchers.IO) {
        dao.getNextWidgetCard() ?: dao.getAnyFirstCard()
    }

    suspend fun saveStudySetWithCards(
        studySet: StudySetEntity,
        cards: List<FlashcardEntity>
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val setId = if (studySet.id == 0L) {
            dao.insertStudySet(studySet.copy(createdAt = now, updatedAt = now))
        } else {
            dao.updateStudySet(studySet.copy(updatedAt = now))
            dao.deleteCardsBySetId(studySet.id)
            studySet.id
        }
        val preparedCards = cards.map { it.copy(id = 0L, setId = setId) }
        dao.insertCards(preparedCards)
        setId
    }

    suspend fun deleteStudySet(setId: Long) = withContext(Dispatchers.IO) {
        dao.deleteStudySetById(setId)
    }

    suspend fun insertFolder(name: String, description: String = ""): Long = withContext(Dispatchers.IO) {
        dao.insertFolder(FolderEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun deleteFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        dao.deleteFolder(folder)
    }

    suspend fun toggleStar(cardId: Long, isStarred: Boolean) = withContext(Dispatchers.IO) {
        dao.setCardStarred(cardId, isStarred)
    }

    suspend fun resetSetProgress(setId: Long) = withContext(Dispatchers.IO) {
        dao.resetSetProgress(setId)
    }

    // --- SM-2 Review & Error Vault Recording ---

    suspend fun recordCardReview(
        card: FlashcardEntity,
        quality: Int,
        modeName: String
    ): FlashcardEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updatedCard = Sm2Scheduler.scheduleReview(card, quality, now)
        dao.updateCard(updatedCard)
        dao.insertReviewLog(
            ReviewLogEntity(
                cardId = card.id,
                quality = quality,
                modeName = modeName,
                reviewedAt = now
            )
        )
        updatedCard
    }

    suspend fun recordHighScore(
        setId: Long,
        modeName: String,
        score: Int,
        accuracyPercent: Int,
        durationMillis: Long
    ) = withContext(Dispatchers.IO) {
        dao.insertHighScore(
            HighScoreEntity(
                setId = setId,
                modeName = modeName,
                score = score,
                accuracyPercent = accuracyPercent,
                durationMillis = durationMillis
            )
        )
    }

    // --- Smart Auto-Fill Dictionary + Vietnamese Translation Lookup ---

    suspend fun lookupSmartAutoFill(rawTerm: String): WordAutoFillResult? = withContext(Dispatchers.IO) {
        val cleanTerm = rawTerm.trim()
        if (cleanTerm.length < 2) return@withContext null

        coroutineScope {
            val dictDeferred = async {
                runCatching {
                    dictionaryApi.lookupWord(cleanTerm.lowercase())
                }.getOrNull()
            }
            val transDeferred = async {
                runCatching {
                    translationApi.translate(cleanTerm, "en|vi")
                }.getOrNull()
            }

            val entries = dictDeferred.await()
            val translation = transDeferred.await()

            val firstEntry = entries?.firstOrNull()
            val ipa = firstEntry?.phonetic?.takeIf { it.isNotBlank() }
                ?: firstEntry?.phonetics?.firstOrNull { !it.text.isNullOrBlank() }?.text
                ?: ""

            val firstMeaning = firstEntry?.meanings?.firstOrNull()
            val partOfSpeech = firstMeaning?.partOfSpeech.orEmpty()
            val firstDefObj = firstMeaning?.definitions?.firstOrNull()
            val englishDef = firstDefObj?.definition.orEmpty()
            val example = firstMeaning?.definitions
                ?.firstOrNull { !it.example.isNullOrBlank() }
                ?.example
                ?: firstEntry?.meanings
                    ?.flatMap { it.definitions.orEmpty() }
                    ?.firstOrNull { !it.example.isNullOrBlank() }
                    ?.example
                ?: ""

            val vietnameseMeaning = translation?.responseData?.translatedText
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals(cleanTerm, ignoreCase = true) }
                ?: ""

            val result = WordAutoFillResult(
                term = cleanTerm,
                vietnameseMeaning = vietnameseMeaning,
                englishDefinition = englishDef,
                ipa = ipa,
                partOfSpeech = partOfSpeech,
                exampleSentence = example
            )
            if (result.hasUsefulData) result else null
        }
    }

    // --- Bulk Import Parser (Quizlet Export / Excel Paste) ---

    fun parseBulkImport(
        rawText: String,
        termDelimiter: String = "\t",
        cardDelimiter: String = "\n"
    ): List<FlashcardEntity> {
        if (rawText.isBlank()) return emptyList()
        val effectiveCardSep = if (cardDelimiter.isEmpty()) "\n" else cardDelimiter
        val effectiveTermSep = if (termDelimiter.isEmpty()) "\t" else termDelimiter

        return rawText
            .split(effectiveCardSep)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { row ->
                val parts = when {
                    row.contains(effectiveTermSep) -> row.split(effectiveTermSep, limit = 2)
                    row.contains("\t") -> row.split("\t", limit = 2)
                    row.contains(" - ") -> row.split(" - ", limit = 2)
                    row.contains(" : ") -> row.split(" : ", limit = 2)
                    row.contains(",") -> row.split(",", limit = 2)
                    else -> listOf(row, "")
                }
                val term = parts.getOrNull(0)?.trim().orEmpty()
                val def = parts.getOrNull(1)?.trim().orEmpty()
                if (term.isNotBlank()) {
                    FlashcardEntity(setId = 0L, term = term, definition = def)
                } else {
                    null
                }
            }
    }

    // --- JSON Backup Export & Import ---

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val folders = dao.getAllFoldersOnce()
        val sets = dao.getAllSetsWithCardsOnce().map {
            BackupSetEntry(studySet = it.studySet, cards = it.cards)
        }
        gson.toJson(QuizletBackupPayload(folders = folders, sets = sets))
    }

    suspend fun importBackupJson(jsonString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val payload = gson.fromJson(jsonString, QuizletBackupPayload::class.java)
                ?: return@runCatching false

            dao.clearAllReviewLogs()
            dao.clearAllHighScores()
            dao.clearAllCards()
            dao.clearAllSets()
            dao.clearAllFolders()

            val folderIdMap = mutableMapOf<Long, Long>()
            for (folder in payload.folders) {
                val newId = dao.insertFolder(folder.copy(id = 0L))
                folderIdMap[folder.id] = newId
            }

            for (entry in payload.sets) {
                val mappedFolderId = entry.studySet.folderId?.let { folderIdMap[it] }
                val newSetId = dao.insertStudySet(
                    entry.studySet.copy(id = 0L, folderId = mappedFolderId)
                )
                val restoredCards = entry.cards.map { it.copy(id = 0L, setId = newSetId) }
                dao.insertCards(restoredCards)
            }
            true
        }.getOrDefault(false)
    }
}
