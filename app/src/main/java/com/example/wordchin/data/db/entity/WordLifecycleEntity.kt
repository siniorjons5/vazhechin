package com.example.wordchin.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.wordchin.domain.model.VocabularyStatus

/**
 * Persistent vocabulary lifecycle state for each normalized Persian word.
 */
@Entity(
    tableName = "vocabulary_lifecycle",
    indices = [
        Index(value = ["status"]),
        Index(value = ["activeStageId"]),
        Index(value = ["activeLevelId"])
    ]
)
data class WordLifecycleEntity(
    @PrimaryKey
    val normalizedWord: String,
    val status: VocabularyStatus = VocabularyStatus.AVAILABLE,
    val activeStageId: Long? = null,
    val activeLevelId: Long? = null,
    val discoveredAtTimestamp: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
