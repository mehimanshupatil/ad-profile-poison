package com.adnoise.app.work

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.adnoise.app.data.UrlPool
import com.adnoise.app.data.db.AppDatabase
import com.adnoise.app.data.db.NoiseActionEntity
import com.adnoise.app.data.db.NoiseMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.random.Random

/**
 * One noise session: pick a category, pick 2-3 URLs from it, and dispatch
 * them either to a background OkHttp GET or a foreground WebView visit,
 * depending on whether the app is currently open (#6: app-open state always
 * wins to WebView, regardless of the settings preference). Reschedules the
 * next chained session before finishing (#2).
 */
class NoiseSessionWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val urlPool = UrlPool(applicationContext)
        val category = urlPool.pickCategory()
        val urls = urlPool.pickUrls(category, count = Random.nextInt(2, 4))

        val mode = if (isAppInForeground()) NoiseMode.FOREGROUND else NoiseMode.BACKGROUND
        if (mode == NoiseMode.FOREGROUND) {
            ForegroundSessionBus.request(category, urls)
        } else {
            runBackgroundSession(urls)
        }
        logActions(category, urls, mode)

        NoiseWorkScheduler.scheduleNext(applicationContext)
        return Result.success()
    }

    private fun isAppInForeground(): Boolean =
        ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)

    private suspend fun runBackgroundSession(urls: List<String>) = withContext(Dispatchers.IO) {
        val client = OkHttpClient()
        for (url in urls) {
            try {
                client.newCall(Request.Builder().url(url).build()).execute().use { }
            } catch (e: IOException) {
                // Best-effort: one bad URL shouldn't break the chain.
            }
            delay(Random.nextLong(3_000, 12_000))
        }
    }

    private suspend fun logActions(category: String, urls: List<String>, mode: NoiseMode) {
        val dao = AppDatabase.getInstance(applicationContext).noiseActionDao()
        val timestamp = System.currentTimeMillis()
        urls.forEach { url ->
            dao.insert(NoiseActionEntity(timestamp = timestamp, category = category, url = url, mode = mode))
        }
    }
}
