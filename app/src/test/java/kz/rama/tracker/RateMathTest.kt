package kz.rama.tracker

import kz.rama.tracker.data.WINDOW_MILLIS
import kz.rama.tracker.data.checkRate
import kz.rama.tracker.data.crossRate
import kz.rama.tracker.data.dayChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateMathTest {
    @Test
    fun crossRateIsRatioOfRubPrices() {
        val prices = mapOf("USD" to 80.0, "KZT" to 0.16)
        assertEquals(500.0, crossRate(prices, "USD", "KZT")!!, 1e-9)
        assertNull(crossRate(prices, "BTC", "KZT"))
    }

    @Test
    fun sharpChangeAlertsAndMovesReference() {
        val result = checkRate(100.0, 0, 96.0, 3.0, 1000)
        assertEquals(-4.0, result.alertPercent!!, 1e-9)
        assertEquals(96.0, result.referenceRate, 1e-9)
    }

    @Test
    fun smallChangeKeepsReference() {
        val result = checkRate(100.0, 0, 101.0, 3.0, 1000)
        assertNull(result.alertPercent)
        assertEquals(100.0, result.referenceRate, 1e-9)
    }

    @Test
    fun oldReferenceIsReplacedQuietly() {
        val result = checkRate(100.0, 0, 101.0, 3.0, WINDOW_MILLIS)
        assertNull(result.alertPercent)
        assertEquals(101.0, result.referenceRate, 1e-9)
    }

    @Test
    fun firstRateBecomesReference() {
        val result = checkRate(0.0, 0, 50.0, 1.0, 1000)
        assertNull(result.alertPercent)
        assertEquals(50.0, result.referenceRate, 1e-9)
    }

    @Test
    fun dayChangeComparesCrossRates() {
        val before = mapOf("USD" to 80.0, "KZT" to 0.20)
        val now = mapOf("USD" to 88.0, "KZT" to 0.20)
        assertEquals(10.0, dayChange(now, before, "USD", "KZT")!!, 1e-9)
        assertNull(dayChange(now, emptyMap(), "USD", "KZT"))
    }
}
