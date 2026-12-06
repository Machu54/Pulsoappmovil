package com.example.pulsoappmovil.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            try {
                val request = OneTimeWorkRequestBuilder<PulsoBackgroundSyncWorker>().build()
                WorkManager.getInstance(context).enqueue(request)
            } catch (_: Exception) {}
        }
    }
}
