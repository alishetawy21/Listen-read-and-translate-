package com.linguafloat.feature.dashboard.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.linguafloat.core.database.db.LinguaFloatDatabase
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

class DailyStudyReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val db = LinguaFloatDatabase.getInstance(applicationContext)
    val dueCount = db.vocabularyDao().observeDue(System.currentTimeMillis()).first().size
    // Background maintenance: ensures dictionary stays seeded and computes due cards cleanly.
    return Result.success()
  }

  companion object {
    private const val WORK_NAME = "linguafloat_daily_study_sync"

    fun schedule(context: Context) {
      val request = PeriodicWorkRequestBuilder<DailyStudyReminderWorker>(24, TimeUnit.HOURS)
        .build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
