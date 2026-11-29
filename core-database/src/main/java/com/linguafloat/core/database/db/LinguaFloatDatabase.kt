package com.linguafloat.core.database.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.linguafloat.core.database.dao.DictionaryDao
import com.linguafloat.core.database.dao.LearningActivityDao
import com.linguafloat.core.database.dao.PdfDao
import com.linguafloat.core.database.dao.TranslationDao
import com.linguafloat.core.database.dao.VocabularyDao
import com.linguafloat.core.database.entity.DictionaryEntryEntity
import com.linguafloat.core.database.entity.PdfAnnotationEntity
import com.linguafloat.core.database.entity.PdfBookmarkEntity
import com.linguafloat.core.database.entity.PdfDocumentEntity
import com.linguafloat.core.database.entity.PdfWordCoordinateEntity
import com.linguafloat.core.database.entity.PronunciationAttemptEntity
import com.linguafloat.core.database.entity.ReadingSessionEntity
import com.linguafloat.core.database.entity.TranslationHistoryEntity
import com.linguafloat.core.database.entity.VocabularyEntity

@Database(
  entities = [
    VocabularyEntity::class,
    TranslationHistoryEntity::class,
    PdfDocumentEntity::class,
    PdfBookmarkEntity::class,
    PdfWordCoordinateEntity::class,
    PdfAnnotationEntity::class,
    ReadingSessionEntity::class,
    PronunciationAttemptEntity::class,
    DictionaryEntryEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class LinguaFloatDatabase : RoomDatabase() {
  abstract fun vocabularyDao(): VocabularyDao
  abstract fun translationDao(): TranslationDao
  abstract fun pdfDao(): PdfDao
  abstract fun learningActivityDao(): LearningActivityDao
  abstract fun dictionaryDao(): DictionaryDao

  companion object {
    @Volatile private var instance: LinguaFloatDatabase? = null

    fun getInstance(context: Context): LinguaFloatDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          LinguaFloatDatabase::class.java,
          "linguafloat.db",
        ).build().also { instance = it }
      }
    }
  }
}
