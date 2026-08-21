package com.example.kalakshetra.data.model

import java.util.Calendar

/**
 * Rules for keeping or dropping a karaoke batch membership.
 *
 * ASSUMPTION — please confirm: the monthly fee falls due one calendar month after the
 * last payment, and a member is dropped once they are [GRACE_PERIOD_DAYS] past that
 * date without paying. The grace period was not specified; adjust the constant if the
 * real policy differs.
 */
object KaraokeMembershipRules {

    /** Days after the due date before a membership is treated as lapsed. */
    const val GRACE_PERIOD_DAYS = 7

    /** One calendar month after the given payment. */
    fun nextPaymentDate(lastPaymentAt: Long): Long {
        if (lastPaymentAt <= 0L) return 0L

        return Calendar.getInstance().apply {
            timeInMillis = lastPaymentAt
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }

    /** The last moment a member can pay before losing their place. */
    fun graceDeadline(nextPaymentDueAt: Long): Long {
        if (nextPaymentDueAt <= 0L) return 0L

        return Calendar.getInstance().apply {
            timeInMillis = nextPaymentDueAt
            add(Calendar.DAY_OF_MONTH, GRACE_PERIOD_DAYS)
        }.timeInMillis
    }

    fun statusFor(user: User, nowMillis: Long = System.currentTimeMillis()): String = when {
        !user.karaokeBatchMember -> MembershipStatus.NOT_A_MEMBER
        !user.admissionFeePaid -> MembershipStatus.ADMISSION_DUE
        user.nextPaymentDueAt <= 0L -> MembershipStatus.ACTIVE
        nowMillis > graceDeadline(user.nextPaymentDueAt) -> MembershipStatus.LAPSED
        nowMillis > user.nextPaymentDueAt -> MembershipStatus.PAYMENT_DUE
        else -> MembershipStatus.ACTIVE
    }

    /** True when the member should be dropped from their batch, freeing a seat. */
    fun shouldRemove(user: User, nowMillis: Long = System.currentTimeMillis()): Boolean =
        statusFor(user, nowMillis) == MembershipStatus.LAPSED

    /** Applies a monthly payment, moving the due date forward. */
    fun applyMonthlyPayment(user: User, paidAt: Long = System.currentTimeMillis()): User =
        user.copy(
            lastPaymentAt = paidAt,
            nextPaymentDueAt = nextPaymentDate(paidAt)
        )

    /** Drops the user from their batch while keeping their account intact. */
    fun removeMembership(user: User): User =
        user.copy(
            karaokeBatchMember = false,
            karaokeBatchId = "",
            nextPaymentDueAt = 0L
        )

    fun daysUntilDue(nextPaymentDueAt: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        if (nextPaymentDueAt <= 0L) return 0
        val millisPerDay = 24L * 60L * 60L * 1000L
        return ((nextPaymentDueAt - nowMillis) / millisPerDay).toInt()
    }
}

object MembershipStatus {
    const val NOT_A_MEMBER = "not_a_member"
    const val ADMISSION_DUE = "admission_due"
    const val ACTIVE = "active"
    const val PAYMENT_DUE = "payment_due"
    const val LAPSED = "lapsed"
}
