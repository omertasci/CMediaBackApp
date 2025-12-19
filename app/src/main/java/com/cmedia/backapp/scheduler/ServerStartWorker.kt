package com.cmedia.backapp.scheduler

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cmedia.backapp.prefs.AppPrefs
import com.cmedia.backapp.server.FileServerService
import kotlinx.coroutines.flow.first

class ServerStartWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val sharedUri = AppPrefs.sharedTreeUriFlow(applicationContext).first()
            val port = AppPrefs.portFlow(applicationContext).first()

            if (sharedUri != null) {
                val intent = Intent(applicationContext, FileServerService::class.java).apply {
                    action = FileServerService.ACTION_START
                    putExtra(FileServerService.EXTRA_PORT, port)
                    putExtra(FileServerService.EXTRA_TREE_URI, sharedUri)
                }
                ContextCompat.startForegroundService(applicationContext, intent)
                Result.success()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

