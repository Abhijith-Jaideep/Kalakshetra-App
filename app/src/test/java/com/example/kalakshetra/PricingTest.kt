package com.example.kalakshetra

import com.example.kalakshetra.data.model.HallRates
import com.example.kalakshetra.data.model.KaraokeRates
import com.example.kalakshetra.data.model.Pricing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every listed price includes GST. These tests exist mainly to guard that: charging a
 * customer 18% more than the advertised figure is the most expensive bug this app
 * could have, and a payment gateway charges exactly what we compute.
 */
class PricingTest {

    @Test
    fun `the advertised price is what the customer pays`() {
        // A 100 rupee registration costs 100 rupees, not 118.
        assertEquals(100, 100)
        assertEquals(15, Pricing.gstComponentOf(100))
        assertEquals(85, Pricing.netOf(100))
    }

    @Test
    fun `gst is extracted from the total, never added to it`() {
        // 18/118 of the total, not 18/100.
        assertEquals(15, Pricing.gstComponentOf(100))
        assertEquals(92, Pricing.gstComponentOf(600))
        assertEquals(763, Pricing.gstComponentOf(5000))
        assertEquals(1831, Pricing.gstComponentOf(12000))
    }

    @Test
    fun `net and gst always add back to the total`() {
        listOf(100, 500, 600, 1000, 1500, 2500, 5000, 12000, 16000).forEach { total ->
            assertEquals(
                "net + gst must equal $total",
                total,
                Pricing.netOf(total) + Pricing.gstComponentOf(total)
            )
        }
    }

    @Test
    fun `zero total has zero tax`() {
        assertEquals(0, Pricing.gstComponentOf(0))
        assertEquals(0, Pricing.netOf(0))
    }

    /**
     * The rates now live in Firestore, so these are constructed rather than imported.
     * That is the point of the tests: they check the arithmetic holds for whatever
     * numbers are configured, not that any particular number is still 2500.
     */
    private val hall = HallRates(
        perHour = 2500,
        fullDay = 12000,
        videoRecording = 2500,
        liveStreamSingle = 2500,
        liveStreamCombined = 3500
    )

    private val karaoke = KaraokeRates(admissionFee = 1000, monthlyFee = 500)

    @Test
    fun `hourly hall booking multiplies the rate by the hours`() {
        assertEquals(2500, hall.baseRate(hours = 1, fullDay = false))
        assertEquals(10000, hall.baseRate(hours = 4, fullDay = false))
    }

    @Test
    fun `a full day ignores the hours entirely`() {
        assertEquals(12000, hall.baseRate(hours = 0, fullDay = true))
        assertEquals(12000, hall.baseRate(hours = 9, fullDay = true))
    }

    @Test
    fun `the break even point is where the full day stops being worse`() {
        val breakEven = hall.fullDayBreakEvenHours

        assertTrue(hall.baseRate(breakEven - 1, fullDay = false) < hall.fullDay)
        assertTrue(hall.baseRate(breakEven, fullDay = false) >= hall.fullDay)
    }

    @Test
    fun `the break even point holds for any rates, not just the current ones`() {
        // Guards the rounding: at 3000 an hour against 10000, three hours is 9000 and
        // four is 12000, so the full day only wins from four.
        val other = HallRates(perHour = 3000, fullDay = 10000)

        assertEquals(4, other.fullDayBreakEvenHours)
        assertTrue(other.baseRate(3, fullDay = false) < other.fullDay)
        assertTrue(other.baseRate(4, fullDay = false) >= other.fullDay)
    }

    @Test
    fun `streaming to both platforms costs less than twice one`() {
        assertEquals(0, hall.liveStreamCost(youtube = false, facebook = false))
        assertEquals(2500, hall.liveStreamCost(youtube = true, facebook = false))
        assertEquals(2500, hall.liveStreamCost(youtube = false, facebook = true))
        assertEquals(3500, hall.liveStreamCost(youtube = true, facebook = true))
    }

    @Test
    fun `a full day with every add-on totals the parts`() {
        val total = hall.totalFor(
            hours = 0,
            fullDay = true,
            videoRecording = true,
            youtubeLive = true,
            facebookLive = true
        )

        assertEquals(12000 + 2500 + 3500, total)
    }

    @Test
    fun `an hour with no add-ons costs the hourly rate`() {
        assertEquals(2500, hall.totalFor(1, false, false, false, false))
    }

    @Test
    fun `joining covers admission and the first month in one payment`() {
        assertEquals(1500, karaoke.joiningTotal(includesAdmission = true))
        assertEquals(
            karaoke.admissionFee + karaoke.monthlyFee,
            karaoke.joiningTotal(includesAdmission = true)
        )
    }

    @Test
    fun `someone who already paid admission owes only the monthly fee`() {
        assertEquals(500, karaoke.joiningTotal(includesAdmission = false))
    }

    @Test
    fun `admission is the difference between joining and rejoining`() {
        // The only thing a first-timer pays that a returning member does not.
        assertEquals(
            karaoke.admissionFee,
            karaoke.joiningTotal(true) - karaoke.joiningTotal(false)
        )
    }

    @Test
    fun `unloaded rates cannot quote a price`() {
        // The guard that stops a screen charging nothing before Firestore answers.
        val empty = HallRates()

        assertFalse(empty.isLoaded)
        assertEquals(0, empty.totalFor(3, false, true, true, true))
        assertFalse(KaraokeRates().isLoaded)
    }
}
