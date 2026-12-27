package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Persistent representation of a generated Wordchin game level.
 */
@Entity(
    tableName = "game_levels",
    indices = [
        Index(value = ["levelNumber"], unique = true),
        Index(value = ["isCompleted"])
    ]
)
data class LevelEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val levelNumber: Int,
    val lettersRaw: String,
    val totalEligibleWordsCount: Int,
    val activeQuotaCount: Int,
    val reservedWordsCount: Int,
    val scoreEarned: Int = 0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
