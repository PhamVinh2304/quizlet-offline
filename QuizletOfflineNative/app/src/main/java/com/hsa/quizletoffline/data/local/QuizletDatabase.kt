package com.hsa.quizletoffline.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.FolderEntity
import com.hsa.quizletoffline.data.local.entity.HighScoreEntity
import com.hsa.quizletoffline.data.local.entity.ReviewLogEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        FolderEntity::class,
        StudySetEntity::class,
        FlashcardEntity::class,
        HighScoreEntity::class,
        ReviewLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuizletDatabase : RoomDatabase() {

    abstract fun quizletDao(): QuizletDao

    companion object {
        private const val DATABASE_NAME = "quizlet_offline_hsa.db"

        @Volatile
        private var INSTANCE: QuizletDatabase? = null

        fun getInstance(context: Context): QuizletDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): QuizletDatabase {
            lateinit var dbRef: QuizletDatabase
            val callback = object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        seedDatabase(dbRef.quizletDao())
                    }
                }
            }

            dbRef = Room.databaseBuilder(
                appContext,
                QuizletDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .addCallback(callback)
                .build()

            return dbRef
        }

        private suspend fun seedDatabase(dao: QuizletDao) {
            val initialDecks = SeedData.getInitialDecks()
            for (deck in initialDecks) {
                val setId = dao.insertStudySet(deck.studySet)
                val linkedCards = deck.cards.map { it.copy(setId = setId) }
                dao.insertCards(linkedCards)
            }
        }
    }
}
