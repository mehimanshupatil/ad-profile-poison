package com.adnoise.app.work

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Chains noise sessions via a random 30-90min jittered `OneTimeWorkRequest`
 * (#2) rather than a fixed-period `PeriodicWorkRequest` — each run schedules
 * the next one itself.
 */
object NoiseWorkScheduler {

    private const val WORK_NAME = "adnoise_noise_session"
    private val JITTER_RANGE_MINUTES = 30L..90L

    /** Called once at process start; a no-op if a chain is already scheduled. */
    fun scheduleInitial(context: Context) {
        enqueue(context, ExistingWorkPolicy.KEEP)
    }

    /** Called by [NoiseSessionWorker] after it finishes, to schedule the next link. */
    fun scheduleNext(context: Context) {
        enqueue(context, ExistingWorkPolicy.REPLACE)
    }

    private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
        val delayMinutes = Random.nextLong(JITTER_RANGE_MINUTES.first, JITTER_RANGE_MINUTES.last + 1)
        val request = OneTimeWorkRequestBuilder<NoiseSessionWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}
