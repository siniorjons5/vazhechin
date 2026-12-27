package com.example.wordchin.data.db

import androidx.room.TypeConverter
import com.example.wordchin.domain.model.VocabularyStatus
import com.example.wordchin.domain.model.WordRole

/**
 * Room TypeConverters for custom domain enums.
 */
class Converters {
    @TypeConverter
    fun fromVocabularyStatus(status: VocabularyStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toVocabularyStatus(name: String?): VocabularyStatus? {
        return name?.let { VocabularyStatus.valueOf(it) }
    }

    @TypeConverter
    fun fromWordRole(role: WordRole?): String? {
        return role?.name
    }

    @TypeConverter
    fun toWordRole(name: String?): WordRole? {
        return name?.let { WordRole.valueOf(it) }
    }
}
