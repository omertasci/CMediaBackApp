package com.cmedia.backapp.server

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StopServerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val stopIntent = Intent(context, FileServerService::class.java).apply {
            action = FileServerService.ACTION_STOP
        }
        context.startService(stopIntent)
    }
}

