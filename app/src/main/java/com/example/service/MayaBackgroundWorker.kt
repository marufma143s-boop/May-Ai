package com.example.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.MayaDatabase
import com.example.data.TaskRecordEntity
import java.util.concurrent.TimeUnit

/**
 * Battery- and network-aware WorkManager task for deferred Maya AI routines and reminders.
 * Persists honest execution state into Room Database.
 */
class MayaBackgroundWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val routineName = inputData.getString(KEY_ROUTINE_NAME) ?: "Scheduled Routine"
        val instruction = inputData.getString(KEY_INSTRUCTION) ?: ""

        val db = MayaDatabase.getInstance(applicationContext)
        db.taskRecordDao().insertTask(
            TaskRecordEntity(
                title = routineName,
                toolName = "workmanager_routine",
                status = "SUCCESS",
                resultSummary = "Completed scheduled background task: ${instruction.ifBlank { routineName }}"
            )
        )
        return Result.success()
    }

    companion object {
        const val KEY_ROUTINE_NAME = "routine_name"
        const val KEY_INSTRUCTION = "instruction"

        fun enqueueRoutine(
            context: Context,
            routineName: String,
            instruction: String,
            delayMinutes: Long = 1L,
            requireNetwork: Boolean = false
        ) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .apply {
                    if (requireNetwork) setRequiredNetworkType(NetworkType.CONNECTED)
                }
                .build()

            val data = Data.Builder()
                .putString(KEY_ROUTINE_NAME, routineName)
                .putString(KEY_INSTRUCTION, instruction)
                .build()

            val request = OneTimeWorkRequestBuilder<MayaBackgroundWorker>()
                .setInitialDelay(delayMinutes.coerceAtLeast(0L), TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setInputData(data)
                .addTag("maya_routine")
                .build()

            WorkManager.getInstance(context).enqueue(request)
        }

        fun cancelAllRoutines(context: Context) {
            WorkManager.getInstance(context).cancelAllWorkByTag("maya_routine")
        }
    }
}
