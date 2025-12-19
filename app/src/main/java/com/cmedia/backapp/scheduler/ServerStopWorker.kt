package com.cmedia.backapp.scheduler

import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cmedia.backapp.server.FileServerService

class ServerStopWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val intent = Intent(applicationContext, FileServerService::class.java).apply {
                action = FileServerService.ACTION_STOP
            }
            applicationContext.startService(intent)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

