package com.psnp.app.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import lastProfile

private const val JOB_ID = 1
private val period = 3.hours.inWholeMilliseconds
private val flexibility = 1.hours.inWholeMilliseconds

/**
 * Updates the widgets every few hours. Android runs it when there is a connection; in a sleeping phone, apps have none
 * most of the time. Jobs end when the phone restarts, but then the widgets are updated, which schedules it again.
 */
class RefreshJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (!lastProfile.isOld) return false
        work = CoroutineScope(Dispatchers.IO).launch {
            ProfileWidget.refreshAll(applicationContext, isAutomatic = true)
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true // Try again before the next period.
    }

    companion object {
        private fun scheduler(context: Context) = context.getSystemService(JobScheduler::class.java)

        fun schedule(context: Context) {
            // Scheduling it again would start the period anew.
            if (scheduler(context).getPendingJob(JOB_ID)?.intervalMillis == period) return
            scheduler(context).schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, RefreshJob::class.java))
                    .setPeriodic(period, flexibility)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .build()
            )
        }

        fun cancel(context: Context) = scheduler(context).cancel(JOB_ID)
    }
}
