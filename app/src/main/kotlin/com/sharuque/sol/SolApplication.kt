package com.sharuque.sol

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SolApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // Morning brief channel
            NotificationChannel(
                CHANNEL_MORNING_BRIEF,
                "Morning Brief",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "SOL's daily morning health brief"
                manager.createNotificationChannel(this)
            }

            // Proactive insights channel
            NotificationChannel(
                CHANNEL_INSIGHTS,
                "Insights",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Proactive health insights from SOL"
                manager.createNotificationChannel(this)
            }

            // Habit reminders channel
            NotificationChannel(
                CHANNEL_HABITS,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Gentle habit cue reminders"
                manager.createNotificationChannel(this)
            }

            // Anomaly alerts channel
            NotificationChannel(
                CHANNEL_ALERTS,
                "Health Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Important health anomalies detected by SOL"
                manager.createNotificationChannel(this)
            }
        }
    }

    companion object {
        const val CHANNEL_MORNING_BRIEF = "sol_morning_brief"
        const val CHANNEL_INSIGHTS = "sol_insights"
        const val CHANNEL_HABITS = "sol_habits"
        const val CHANNEL_ALERTS = "sol_alerts"
    }
}
