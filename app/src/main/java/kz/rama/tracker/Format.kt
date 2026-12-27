package kz.rama.tracker

import java.util.Locale

fun formatRate(rate: Double): String {
    val digits = when {
        rate >= 10_000 -> 0
        rate >= 100 -> 2
        rate >= 0.01 -> 4
        else -> 8
    }
    return String.format(Locale.US, "%,.${digits}f", rate).replace(',', ' ')
}
