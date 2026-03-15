package com.sharuque.sol.agents

import android.content.Context
import android.content.Intent
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager worker that triggers the morning brief generation.
 * Scheduled to run once daily, 30 minutes after estimated wake time
 * (based on Oura sleep end data).
 */
@HiltWorker
class MorningBriefWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val orchestrator: AgentOrchestrator
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val brief = orchestrator.generateMorningBrief()
            // Trigger notification via service
            val serviceIntent = Intent(applicationContext, SolAgentService::class.java).apply {
                action = SolAgentService.ACTION_MORNING_BRIEF
            }
            applicationContext.startService(serviceIntent)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
