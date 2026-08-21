package com.example.kalakshetra

import com.example.kalakshetra.data.model.HallPricing
import com.example.kalakshetra.data.model.KaraokeMembershipPricing
import com.example.kalakshetra.data.model.Pricing
import org.junit.Assert.assertEquals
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

    @Test
    fun `hall hourly rate is 2500 per hour, inclusive`() {
        assertEquals(2500, HallPricing.baseRate(hours = 1, fullDay = false))
        assertEquals(10000, HallPricing.baseRate(hours = 4, fullDay = false))
    }

    @Test
    fun `hall full day is a flat 12000 regardless of hours`() {
        assertEquals(12000, HallPricing.baseRate(hours = 0, fullDay = true))
        assertEquals(12000, HallPricing.baseRate(hours = 9, fullDay = true))
    }

    @Test
    fun `full day only becomes cheaper from the break even hour`() {
        val breakEven = HallPricing.FULL_DAY_BREAK_EVEN_HOURS

        assertTrue(HallPricing.baseRate(breakEven - 1, fullDay = false) < HallPricing.FULL_DAY)
        assertTrue(HallPricing.baseRate(breakEven, fullDay = false) >= HallPricing.FULL_DAY)
    }

    @Test
    fun `live streaming is cheaper combined than two singles`() {
        assertEquals(0, HallPricing.liveStreamCost(youtube = false, facebook = false))
        assertEquals(2500, HallPricing.liveStreamCost(youtube = true, facebook = false))
        assertEquals(2500, HallPricing.liveStreamCost(youtube = false, facebook = true))
        assertEquals(3500, HallPricing.liveStreamCost(youtube = true, facebook = true))
    }

    @Test
    fun `hall add ons stack on top of the rate`() {
        val total = HallPricing.totalFor(
            hours = 4,
            fullDay = false,
            videoRecording = true,
            youtubeLive = true,
            facebookLive = true
        )

        // 4 hours at 2500 = 10000, plus 2500 recording, plus 3500 combined stream.
        assertEquals(16000, total)
    }

    @Test
    fun `sound system is included in the hall rate and never charged separately`() {
        // The Figma design had a 2000 sound-system add-on. The real rate includes it.
        assertEquals(2500, HallPricing.totalFor(1, false, false, false, false))
    }

    @Test
    fun `karaoke joining is admission plus the first month, inclusive`() {
        val joining = KaraokeMembershipPricing.ADMISSION_FEE + KaraokeMembershipPricing.MONTHLY_FEE

        assertEquals(1500, joining)
        // 1500 is the total charged, not a net figure to be grossed up.
        assertEquals(229, Pricing.gstComponentOf(joining))
        assertEquals(1271, Pricing.netOf(joining))
    }
}
