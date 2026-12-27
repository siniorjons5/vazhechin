package com.example.wordchin.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.wordchin.data.db.dao.LevelDao
import com.example.wordchin.data.db.dao.VocabularyDao
import com.example.wordchin.data.db.entity.LevelEntity
import com.example.wordchin.data.db.entity.LevelWordEntity
import com.example.wordchin.data.db.entity.WordLifecycleEntity

@Database(
    entities = [
        WordLifecycleEntity::class,
        LevelEntity::class,
        LevelWordEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class WordchinDatabase : RoomDatabase() {

    abstract fun vocabularyDao(): VocabularyDao
    abstract fun levelDao(): LevelDao

    companion object {
        @Volatile
        private var INSTANCE: WordchinDatabase? = null

        fun getInstance(context: Context): WordchinDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WordchinDatabase::class.java,
                    "wordchin_database.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
