package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.example.wordchin.domain.model.WordRole

/**
 * Stores assigned words for each stage, identifying their role (SPECIAL, BONUS, REGULAR).
 */
@Entity(
    tableName = "stage_words",
    primaryKeys = ["stageId", "normalizedWord"],
    indices = [
        Index(value = ["stageId"]),
        Index(value = ["normalizedWord"]),
        Index(value = ["wordRole"]),
        Index(value = ["isDiscovered"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = StageEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class StageWordEntity(
    val stageId: Long,
    val normalizedWord: String,
    val wordRole: WordRole,
    val isDiscovered: Boolean = false,
    val discoveredAt: Long? = null,
    val rewardAwarded: Long = 0L
)
