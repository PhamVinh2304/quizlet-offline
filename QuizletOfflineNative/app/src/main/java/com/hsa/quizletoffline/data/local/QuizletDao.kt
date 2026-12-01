package com.hsa.quizletoffline.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.FolderEntity
import com.hsa.quizletoffline.data.local.entity.HighScoreEntity
import com.hsa.quizletoffline.data.local.entity.ReviewLogEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity
import com.hsa.quizletoffline.data.local.entity.StudySetWithCards
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizletDao {

    // --- Folders ---

    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    // --- Study Sets & Cards ---

    @Transaction
    @Query("SELECT * FROM study_sets ORDER BY updatedAt DESC")
    fun observeAllSetsWithCards(): Flow<List<StudySetWithCards>>

    @Transaction
    @Query("SELECT * FROM study_sets WHERE id = :setId")
    fun observeSetWithCards(setId: Long): Flow<StudySetWithCards?>

    @Transaction
    @Query("SELECT * FROM study_sets WHERE id = :setId")
    suspend fun getSetWithCardsOnce(setId: Long): StudySetWithCards?

    @Transaction
    @Query("SELECT * FROM study_sets ORDER BY updatedAt DESC")
    suspend fun getAllSetsWithCardsOnce(): List<StudySetWithCards>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySet(set: StudySetEntity): Long

    @Update
    suspend fun updateStudySet(set: StudySetEntity)

    @Query("DELETE FROM study_sets WHERE id = :setId")
    suspend fun deleteStudySetById(setId: Long)

    // --- Flashcards ---

    @Query("SELECT * FROM flashcards WHERE setId = :setId ORDER BY id ASC")
    fun observeCardsBySet(setId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE setId = :setId ORDER BY id ASC")
    suspend fun getCardsBySetOnce(setId: Long): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards ORDER BY id ASC")
    suspend fun getAllCardsOnce(): List<FlashcardEntity>

    /** SM-2 Due Today Queue */
    @Query("SELECT * FROM flashcards WHERE nextReviewTimestamp <= :nowMillis ORDER BY nextReviewTimestamp ASC")
    fun observeDueCards(nowMillis: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE nextReviewTimestamp <= :nowMillis ORDER BY nextReviewTimestamp ASC")
    suspend fun getDueCardsOnce(nowMillis: Long): List<FlashcardEntity>

    /** Skill 4: Auto "Error Vault" Smart Deck (wrongCount >= 2 && consecutiveCorrectInVault < 3) */
    @Query("SELECT * FROM flashcards WHERE wrongCount >= 2 AND consecutiveCorrectInVault < 3 ORDER BY wrongCount DESC")
    fun observeErrorVaultCards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE wrongCount >= 2 AND consecutiveCorrectInVault < 3 ORDER BY wrongCount DESC")
    suspend fun getErrorVaultCardsOnce(): List<FlashcardEntity>

    /** Unmastered card for Glance 4x2 Home Screen Widget */
    @Query("SELECT * FROM flashcards WHERE isMastered = 0 ORDER BY nextReviewTimestamp ASC LIMIT 1")
    suspend fun getNextWidgetCard(): FlashcardEntity?

    @Query("SELECT * FROM flashcards ORDER BY id ASC LIMIT 1")
    suspend fun getAnyFirstCard(): FlashcardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<FlashcardEntity>): List<Long>

    @Update
    suspend fun updateCard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :cardId")
    suspend fun deleteCardById(cardId: Long)

    @Query("DELETE FROM flashcards WHERE setId = :setId")
    suspend fun deleteCardsBySetId(setId: Long)

    @Query("UPDATE flashcards SET isStarred = :starred WHERE id = :cardId")
    suspend fun setCardStarred(cardId: Long, starred: Boolean)

    @Query(
        """
        UPDATE flashcards 
        SET isMastered = 0, easeFactor = 2.5, intervalDays = 0, repetitions = 0, nextReviewTimestamp = 0
        WHERE setId = :setId
        """
    )
    suspend fun resetSetProgress(setId: Long)

    // --- High Scores & Review Logs ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighScore(score: HighScoreEntity): Long

    @Query("SELECT * FROM high_scores WHERE setId = :setId AND modeName = :modeName ORDER BY score DESC, durationMillis ASC LIMIT 10")
    fun observeHighScores(setId: Long, modeName: String): Flow<List<HighScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReviewLog(log: ReviewLogEntity): Long

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :startOfDayMillis")
    fun observeTodayReviewCount(startOfDayMillis: Long): Flow<Int>

    // --- Backup Wipe ---

    @Query("DELETE FROM review_logs")
    suspend fun clearAllReviewLogs()

    @Query("DELETE FROM high_scores")
    suspend fun clearAllHighScores()

    @Query("DELETE FROM flashcards")
    suspend fun clearAllCards()

    @Query("DELETE FROM study_sets")
    suspend fun clearAllSets()

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()
}
