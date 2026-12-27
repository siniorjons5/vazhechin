package com.example.wordchin.data.db

import androidx.room.TypeConverter
import com.example.wordchin.domain.model.VocabularyStatus

/**
 * Room TypeConverters for custom domain enums and structures.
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
}
