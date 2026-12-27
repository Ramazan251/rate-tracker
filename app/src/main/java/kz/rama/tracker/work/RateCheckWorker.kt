package kz.rama.tracker.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kz.rama.tracker.data.AppDatabase
import kz.rama.tracker.data.RateRepository
import kz.rama.tracker.data.checkRate
import kz.rama.tracker.data.crossRate
import kz.rama.tracker.formatRate
import java.util.concurrent.TimeUnit

class RateCheckWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.get(applicationContext).pairDao()
        val pairs = dao.getAll()
        if (pairs.isEmpty()) return Result.success()

        val repository = RateRepository(dao)
        val rates = repository.fetchRates()
        repository.saveRates(rates.prices)

        val now = System.currentTimeMillis()
        for (pair in pairs) {
            val rate = crossRate(rates.prices, pair.base, pair.quote) ?: continue
            val result = checkRate(
                pair.referenceRate, pair.referenceAt, rate, pair.thresholdPercent, now
            )
            dao.updateReference(pair.base, pair.quote, result.referenceRate, result.referenceAt)
            result.alertPercent?.let {
                Notifications.show(
                    applicationContext, "${pair.base}/${pair.quote}", it, formatRate(rate)
                )
            }
        }
        return if (rates.errors.isEmpty() || runAttemptCount >= 3) Result.success() else Result.retry()
    }

    companion object {
        private val constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** 15 минут — WorkManager рұқсат ететін ең қысқа кезең. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RateCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "rate_check", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<RateCheckWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "rate_check_now", ExistingWorkPolicy.REPLACE, request
            )
        }
    }
}
