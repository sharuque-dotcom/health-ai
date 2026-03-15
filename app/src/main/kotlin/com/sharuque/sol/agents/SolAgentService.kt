package com.sharuque.sol.agents

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.sharuque.sol.MainActivity
import com.sharuque.sol.SolApplication
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

/**
 * Background service that runs SOL's proactive agent work:
 * - Morning brief generation
 * - Oura data sync
 * - Proactive insight generation
 * - Anomaly detection
 */
@AndroidEntryPoint
class SolAgentService : Service() {

    @Inject
    lateinit var orchestrator: AgentOrchestrator

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_MORNING_BRIEF -> {
                startForeground(NOTIFICATION_ID, buildForegroundNotification())
                serviceScope.launch {
                    try {
                        val brief = orchestrator.generateMorningBrief()
                        showMorningBriefNotification(brief)
                    } catch (e: Exception) {
                        // Silently fail — don't spam user with error notifications
                    } finally {
                        stopSelf()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, SolApplication.CHANNEL_MORNING_BRIEF)
            .setContentTitle("SOL")
            .setContentText("Preparing your morning brief...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun showMorningBriefNotification(brief: String) {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, SolApplication.CHANNEL_MORNING_BRIEF)
            .setContentTitle("Good morning.")
            .setContentText(brief.take(100))
            .setStyle(NotificationCompat.BigTextStyle().bigText(brief.take(400)))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(MORNING_BRIEF_NOTIFICATION_ID, notification)
    }

    companion object {
        const val ACTION_MORNING_BRIEF = "com.sharuque.sol.ACTION_MORNING_BRIEF"
        private const val NOTIFICATION_ID = 1001
        private const val MORNING_BRIEF_NOTIFICATION_ID = 2001
    }
}
