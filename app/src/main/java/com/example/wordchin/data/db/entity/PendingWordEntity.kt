package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing newly discovered words saved by the user separately from
 * the main/reference dictionaries so they award zero points in the current stage,
 * are never counted in current found words, track the discovery stage number,
 * and become randomly eligible as REGULAR words (never BONUS) in future stages.
 */
@Entity(
    tableName = "pending_discovered_words",
    indices = [
        Index(value = ["isUsed"]),
        Index(value = ["foundAtStageNumber"])
    ]
)
data class PendingWordEntity(
    @PrimaryKey
    val normalizedWord: String,
    val foundAtStageNumber: Long,
    val isUsed: Boolean = false,
    val usedAtStageNumber: Long? = null,
    val savedAt: Long = System.currentTimeMillis()
)
