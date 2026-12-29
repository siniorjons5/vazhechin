package com.example.wordchin.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.wordchin.data.db.dao.LevelDao
import com.example.wordchin.data.db.dao.PendingWordDao
import com.example.wordchin.data.db.dao.StageDao
import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity
import com.example.wordchin.data.db.entity.PendingWordEntity
import com.example.wordchin.data.db.entity.StageEntity
import com.example.wordchin.data.db.entity.StageWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity

@Database(
    entities = [
        WordLifecycleEntity::class,
        LevelEntity::class,
        LevelWordEntity::class,
        StageEntity::class,
        StageWordEntity::class,
        PendingWordEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class WordchinDatabase : RoomDatabase() {

    abstract fun vocabularyDao(): VocabularyDao
    abstract fun levelDao(): LevelDao
    abstract fun stageDao(): StageDao
    abstract fun pendingWordDao(): PendingWordDao

    companion object {
        @Volatile
        private var INSTANCE: WordchinDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add activeStageId column to vocabulary_lifecycle table
                db.execSQL("ALTER TABLE `vocabulary_lifecycle` ADD COLUMN `activeStageId` INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vocabulary_lifecycle_activeStageId` ON `vocabulary_lifecycle` (`activeStageId`)")

                // Create game_stages table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `game_stages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stageNumber` INTEGER NOT NULL,
                        `lettersRaw` TEXT NOT NULL,
                        `specialWord` TEXT NOT NULL,
                        `bonusWord` TEXT NOT NULL,
                        `totalConstructibleWordsCount` INTEGER NOT NULL,
                        `scoreEarned` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_game_stages_stageNumber` ON `game_stages` (`stageNumber`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_game_stages_isCompleted` ON `game_stages` (`isCompleted`)")

                // Create stage_words table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `stage_words` (
                        `stageId` INTEGER NOT NULL,
                        `normalizedWord` TEXT NOT NULL,
                        `wordRole` TEXT NOT NULL,
                        `isDiscovered` INTEGER NOT NULL,
                        `discoveredAt` INTEGER,
                        `rewardAwarded` INTEGER NOT NULL,
                        PRIMARY KEY(`stageId`, `normalizedWord`),
                        FOREIGN KEY(`stageId`) REFERENCES `game_stages`(`id`) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stage_words_stageId` ON `stage_words` (`stageId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stage_words_normalizedWord` ON `stage_words` (`normalizedWord`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stage_words_wordRole` ON `stage_words` (`wordRole`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stage_words_isDiscovered` ON `stage_words` (`isDiscovered`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pending_discovered_words` (
                        `normalizedWord` TEXT NOT NULL,
                        `foundAtStageNumber` INTEGER NOT NULL,
                        `isUsed` INTEGER NOT NULL,
                        `usedAtStageNumber` INTEGER,
                        `savedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`normalizedWord`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_discovered_words_isUsed` ON `pending_discovered_words` (`isUsed`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_discovered_words_foundAtStageNumber` ON `pending_discovered_words` (`foundAtStageNumber`)")
            }
        }

        fun getInstance(context: Context): WordchinDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WordchinDatabase::class.java,
                    "wordchin_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
