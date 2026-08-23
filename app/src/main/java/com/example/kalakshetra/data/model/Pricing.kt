package com.example.kalakshetra.data.model

/**
 * All Kalakshetra pricing, in rupees.
 *
 * EVERY PRICE ALREADY INCLUDES GST. A ₹100 registration means the customer pays ₹100,
 * of which ₹15 is tax. Nothing is ever added on top, which matters now that a payment
 * gateway charges exactly what these figures say.
 *
 * The GST component is therefore extracted from the total rather than added to a net
 * amount: gst = total × 18 / 118.
 *
 * The rates themselves are NOT here. Event prices live on the event documents, and
 * hall and karaoke rates live in the "pricing" collection, so changing what something
 * costs is an edit in Firestore rather than a new release of the app. What stays in
 * code is the arithmetic: how hours become a total, and how tax is split out.
 */
object Pricing {

    /**
     * Deliberately still in code. It is a tax rate rather than a price, it changes by
     * legislation rather than by decision, and the security rules do not check the
     * split -- only that the parts add up to the total. So a change here cannot break
     * bookings the way a mismatched rate would.
     */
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
 * Studio / hall rates, read from pricing/hall in Firestore. All figures include GST.
 *
 * The hourly and full-day rates already cover the hall, sound system and AC.
 *
 * Every default is zero, and zero is not a price anyone should be charged. That is the
 * point: a screen that has not loaded the rates yet computes a total of nothing, which
 * [isLoaded] catches before it can be shown to anyone or written to a booking.
 *
 * COUPLING: firestore.rules recomputes this same total from the same document when a
 * booking is created. The numbers now live in one place, but the formula is still in
 * two -- change how a total is worked out here and change hallPriceIsCorrect() with it.
 */
data class HallRates(
    val perHour: Int = 0,
    val fullDay: Int = 0,
    val videoRecording: Int = 0,
    /** YouTube only, or Facebook only. */
    val liveStreamSingle: Int = 0,
    /** YouTube and Facebook together. */
    val liveStreamCombined: Int = 0
) {
    val isLoaded: Boolean
        get() = perHour > 0 && fullDay > 0

    /**
     * Hours at or above which the full-day rate beats hourly. Rounded up: at ₹2500 an
     * hour against ₹12,000, four hours is still ₹10,000, so the full day only wins
     * from five hours on.
     */
    val fullDayBreakEvenHours: Int
        get() = if (perHour <= 0) 0 else (fullDay + perHour - 1) / perHour

    fun baseRate(hours: Int, fullDay: Boolean): Int =
        if (fullDay) this.fullDay else perHour * hours

    fun liveStreamCost(youtube: Boolean, facebook: Boolean): Int = when {
        youtube && facebook -> liveStreamCombined
        youtube || facebook -> liveStreamSingle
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
        if (videoRecording) amount += this.videoRecording
        amount += liveStreamCost(youtube = youtubeLive, facebook = facebookLive)
        return amount
    }
}

/**
 * Karaoke batch rates, read from pricing/karaoke in Firestore. Both include GST.
 *
 * Zero defaults for the same reason as [HallRates]: an unloaded rate must not look
 * like a free membership.
 */
data class KaraokeRates(
    val admissionFee: Int = 0,
    val monthlyFee: Int = 0
) {
    val isLoaded: Boolean
        get() = monthlyFee > 0

    /**
     * What it costs to join: the first month, plus admission the first time only.
     *
     * Charged as one payment rather than two. Someone joining pays once and is a
     * member with the month covered, instead of paying to join and then immediately
     * being asked for money again.
     */
    fun joiningTotal(includesAdmission: Boolean): Int =
        monthlyFee + if (includesAdmission) admissionFee else 0
}
