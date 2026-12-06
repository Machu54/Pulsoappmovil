package com.example.pulsoappmovil.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class HealthSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = HealthConnectRepository(applicationContext)
        return try {
            if (repository.hasAllPermissions()) {
                repository.readHealthData(HealthRange.WEEK)
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
