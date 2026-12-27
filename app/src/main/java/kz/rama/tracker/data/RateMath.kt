package kz.rama.tracker.data

import kotlin.math.abs

const val WINDOW_MILLIS = 24 * 60 * 60 * 1000L

/** Барлық бағамдар рубльмен беріледі, сондықтан кез келген жұп — екі бағаның қатынасы. */
fun crossRate(rubPrices: Map<String, Double>, base: String, quote: String): Double? {
    val b = rubPrices[base] ?: return null
    val q = rubPrices[quote] ?: return null
    return if (q > 0) b / q else null
}

fun changePercent(from: Double, to: Double): Double =
    if (from > 0) (to - from) / from * 100 else 0.0

/** Жұптың бір тәуліктегі өзгерісі, пайызбен. */
fun dayChange(
    prices: Map<String, Double>,
    previous: Map<String, Double>,
    base: String,
    quote: String,
): Double? {
    val now = crossRate(prices, base, quote) ?: return null
    val before = crossRate(previous, base, quote) ?: return null
    return changePercent(before, now)
}

/** [alertPercent] null болмаса, хабарлама жіберу керек. */
data class CheckResult(val referenceRate: Double, val referenceAt: Long, val alertPercent: Double?)

/**
 * Жаңа бағамды тірек бағаммен салыстырады.
 * Шектен асса — хабарлама беріліп, тірек жаңарады. 24 сағат өтсе де тірек жаңарады,
 * сондықтан баяу, біртіндеп өзгеру "күрт өзгеріс" болып есептелмейді.
 */
fun checkRate(
    referenceRate: Double,
    referenceAt: Long,
    newRate: Double,
    thresholdPercent: Double,
    now: Long,
): CheckResult {
    val change = changePercent(referenceRate, newRate)
    return when {
        referenceRate <= 0 -> CheckResult(newRate, now, null)
        abs(change) >= thresholdPercent -> CheckResult(newRate, now, change)
        now - referenceAt >= WINDOW_MILLIS -> CheckResult(newRate, now, null)
        else -> CheckResult(referenceRate, referenceAt, null)
    }
}
