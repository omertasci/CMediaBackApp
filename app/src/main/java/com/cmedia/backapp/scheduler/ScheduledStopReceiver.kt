package com.cmedia.backapp.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cmedia.backapp.server.FileServerService

class ScheduledStopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val stopIntent = Intent(context, FileServerService::class.java).apply {
            action = FileServerService.ACTION_STOP
        }
        context.startService(stopIntent)
    }
}

