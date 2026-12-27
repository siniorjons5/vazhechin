package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Stores assigned words for each level, dividing them into active (70%) and reserved (30%) sets.
 */
@Entity(
    tableName = "level_words",
    primaryKeys = ["levelId", "normalizedWord"],
    indices = [
        Index(value = ["levelId"]),
        Index(value = ["normalizedWord"]),
        Index(value = ["isActive", "isDiscovered"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = LevelEntity::class,
            parentColumns = ["id"],
            childColumns = ["levelId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class LevelWordEntity(
    val levelId: Long,
    val normalizedWord: String,
    val isActive: Boolean,
    val isDiscovered: Boolean = false,
    val discoveredAt: Long? = null
)
