package rocks.ndot.widgets.instruments.folio.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DriveSyncWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = try {
        DriveSyncCoordinator.runPeriodic(applicationContext)
        Result.success()
    } catch (error: Exception) {
        applicationContext.getSharedPreferences("pagetrace_drive_sync", Context.MODE_PRIVATE)
            .edit().putString("last_status", error.message ?: "Drive sync failed").apply()
        if (error.message?.contains("401") == true) Result.failure() else Result.retry()
    }
}
