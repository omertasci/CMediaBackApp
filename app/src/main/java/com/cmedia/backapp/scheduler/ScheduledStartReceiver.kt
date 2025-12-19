package com.cmedia.backapp.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.cmedia.backapp.server.FileServerService

class ScheduledStartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val port = intent.getIntExtra("port", 8080)
        val sharedUri = intent.getStringExtra("shared_uri")
        val jobId = intent.getStringExtra("job_id") ?: return

        if (sharedUri != null) {
            val serviceIntent = Intent(context, FileServerService::class.java).apply {
                action = FileServerService.ACTION_START
                putExtra(FileServerService.EXTRA_PORT, port)
                putExtra(FileServerService.EXTRA_TREE_URI, sharedUri)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }

        // Reschedule for next occurrence
        // Note: For production, you'd want to check the day of week and reschedule accordingly
    }
}

