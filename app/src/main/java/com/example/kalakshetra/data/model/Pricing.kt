package com.example.kalakshetra.data.model

/**
 * All Kalakshetra pricing, in rupees.
 *
 * EVERY PRICE HERE ALREADY INCLUDES GST. A ₹100 registration means the customer pays
 * ₹100, of which ₹15 is tax. Nothing is ever added on top, which matters now that a
 * payment gateway charges exactly what these figures say.
 *
 * The GST component is therefore extracted from the total rather than added to a net
 * amount: gst = total × 18 / 118.
 */
object Pricing {

    const val GST_PERCENT = 18

    /**
     * The tax inside a GST-inclusive amount, rounded to the nearest rupee.
     *
     * Integer arithmetic on purpose: money is held as whole rupees everywhere, and
     * adding +59 (half of 118) before dividing rounds half-up without floating point.
     */
    fun gstComponentOf(total: Int): Int = (total * GST_PERCENT + 59) / (100 + GST_PERCENT)

    /** The amount excluding tax. Always [total] minus [gstComponentOf], so the two add up. */
    fun netOf(total: Int): Int = total - gstComponentOf(total)
}

/**
 * Karaoke batch membership. Both figures include GST.
 */
object KaraokeMembershipPricing {
    const val ADMISSION_FEE = 1000
    const val MONTHLY_FEE = 500
}

/**
 * Studio / hall booking. All figures include GST.
 *
 * The hourly and full-day rates already cover the hall, sound system and AC.
 */
object HallPricing {
    const val PER_HOUR = 2500
    const val FULL_DAY = 12000

    /**
     * Hours at or above which the full-day rate beats hourly. Rounded up: at 4 hours
     * hourly is still ₹10,000, so the full day only wins from 5 hours on.
     */
    const val FULL_DAY_BREAK_EVEN_HOURS = (FULL_DAY + PER_HOUR - 1) / PER_HOUR

    const val VIDEO_RECORDING = 2500

    /** YouTube only, or Facebook only. */
    const val LIVE_STREAM_SINGLE = 2500

    /** YouTube and Facebook together. */
    const val LIVE_STREAM_COMBINED = 3500

    fun baseRate(hours: Int, fullDay: Boolean): Int =
        if (fullDay) FULL_DAY else PER_HOUR * hours

    fun liveStreamCost(youtube: Boolean, facebook: Boolean): Int = when {
        youtube && facebook -> LIVE_STREAM_COMBINED
        youtube || facebook -> LIVE_STREAM_SINGLE
        else -> 0
    }

    /** Total payable, including GST. */
    fun totalFor(
        hours: Int,
        fullDay: Boolean,
        videoRecording: Boolean,
        youtubeLive: Boolean,
        facebookLive: Boolean
    ): Int {
        var amount = baseRate(hours = hours, fullDay = fullDay)
        if (videoRecording) amount += VIDEO_RECORDING
        amount += liveStreamCost(youtube = youtubeLive, facebook = facebookLive)
        return amount
    }
}

/** Individual song video recording, charged per song. Includes GST. */
object VideoPricing {
    const val PER_SONG = 100
}
