package com.cmedia.backapp.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.cmedia.backapp.prefs.AppPrefs
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

object JobScheduler {
    private const val START_WORK_TAG = "server_start_work"
    private const val STOP_WORK_TAG = "server_stop_work"

    suspend fun scheduleJob(context: Context, job: ScheduledJob) {
        if (!job.enabled) {
            cancelJob(context, job.id)
            return
        }

        val workManager = WorkManager.getInstance(context)
        val sharedUri = AppPrefs.sharedTreeUriFlow(context).first()
        val port = AppPrefs.portFlow(context).first()

        if (sharedUri == null) {
            return // Cannot schedule without a folder selected
        }

        // Schedule start work using AlarmManager for precise timing
        scheduleStartAlarm(context, job, port, sharedUri)
        scheduleStopAlarm(context, job, port, sharedUri)
    }

    private fun scheduleStartAlarm(
        context: Context,
        job: ScheduledJob,
        port: Int,
        sharedUri: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduledStartReceiver::class.java).apply {
            putExtra("port", port)
            putExtra("shared_uri", sharedUri)
            putExtra("job_id", job.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            job.id.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, job.startHour)
            set(Calendar.MINUTE, job.startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            // If the time has already passed today, schedule for tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        // For Android 12+, use setExactAndAllowWhileIdle
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    private fun scheduleStopAlarm(
        context: Context,
        job: ScheduledJob,
        port: Int,
        sharedUri: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduledStopReceiver::class.java).apply {
            putExtra("job_id", job.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (job.id + "_stop").hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, job.getEndHour())
            set(Calendar.MINUTE, job.getEndMinute())
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            // If the time has already passed today, schedule for tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelJob(context: Context, jobId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        val startIntent = Intent(context, ScheduledStartReceiver::class.java)
        val startPendingIntent = PendingIntent.getBroadcast(
            context,
            jobId.hashCode(),
            startIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(startPendingIntent)

        val stopIntent = Intent(context, ScheduledStopReceiver::class.java)
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            (jobId + "_stop").hashCode(),
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(stopPendingIntent)
    }
}

