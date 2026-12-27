package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent representation of a game stage in Wordchin's infinite stage architecture.
 */
@Entity(
    tableName = "game_stages",
    indices = [
        Index(value = ["stageNumber"], unique = true),
        Index(value = ["isCompleted"])
    ]
)
data class StageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val stageNumber: Long,
    val lettersRaw: String,
    val specialWord: String,
    val bonusWord: String,
    val totalConstructibleWordsCount: Int,
    val scoreEarned: Long = 0L,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
