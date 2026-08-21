package com.example.kalakshetra

import com.example.kalakshetra.data.model.KaraokeMembershipRules
import com.example.kalakshetra.data.model.MembershipStatus
import com.example.kalakshetra.data.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class KaraokeMembershipRulesTest {

    private val millisPerDay = 24L * 60L * 60L * 1000L

    private fun dateOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }.timeInMillis

    private fun member(
        paidAt: Long,
        dueAt: Long = KaraokeMembershipRules.nextPaymentDate(paidAt)
    ) = User(
        uid = "u1",
        karaokeBatchMember = true,
        admissionFeePaid = true,
        lastPaymentAt = paidAt,
        nextPaymentDueAt = dueAt
    )

    @Test
    fun `next payment falls one month after the last one`() {
        val paidAt = dateOf(2026, Calendar.AUGUST, 17)

        val due = KaraokeMembershipRules.nextPaymentDate(paidAt)

        val calendar = Calendar.getInstance().apply { timeInMillis = due }
        assertEquals(Calendar.SEPTEMBER, calendar.get(Calendar.MONTH))
        assertEquals(17, calendar.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `month end rolls to a valid date rather than overflowing`() {
        // 31 January has no 31 February; Calendar must clamp, not spill into March.
        val paidAt = dateOf(2026, Calendar.JANUARY, 31)

        val due = KaraokeMembershipRules.nextPaymentDate(paidAt)

        val calendar = Calendar.getInstance().apply { timeInMillis = due }
        assertEquals(Calendar.FEBRUARY, calendar.get(Calendar.MONTH))
    }

    @Test
    fun `no payment recorded means no due date`() {
        assertEquals(0L, KaraokeMembershipRules.nextPaymentDate(0L))
    }

    @Test
    fun `member is active before the due date`() {
        val paidAt = dateOf(2026, Calendar.AUGUST, 1)
        val user = member(paidAt)

        val status = KaraokeMembershipRules.statusFor(user, paidAt + 5 * millisPerDay)

        assertEquals(MembershipStatus.ACTIVE, status)
    }

    @Test
    fun `member is payment due inside the grace period`() {
        val paidAt = dateOf(2026, Calendar.AUGUST, 1)
        val user = member(paidAt)
        val justAfterDue = user.nextPaymentDueAt + 2 * millisPerDay

        assertEquals(
            MembershipStatus.PAYMENT_DUE,
            KaraokeMembershipRules.statusFor(user, justAfterDue)
        )
        assertFalse(KaraokeMembershipRules.shouldRemove(user, justAfterDue))
    }

    @Test
    fun `member lapses only after the grace period expires`() {
        val paidAt = dateOf(2026, Calendar.AUGUST, 1)
        val user = member(paidAt)

        val lastDayOfGrace = user.nextPaymentDueAt +
            KaraokeMembershipRules.GRACE_PERIOD_DAYS * millisPerDay
        val afterGrace = lastDayOfGrace + millisPerDay

        assertFalse(
            "still inside grace",
            KaraokeMembershipRules.shouldRemove(user, lastDayOfGrace)
        )
        assertTrue("grace expired", KaraokeMembershipRules.shouldRemove(user, afterGrace))
        assertEquals(
            MembershipStatus.LAPSED,
            KaraokeMembershipRules.statusFor(user, afterGrace)
        )
    }

    @Test
    fun `a non member is never flagged for removal`() {
        val user = User(uid = "u2", karaokeBatchMember = false)

        assertEquals(MembershipStatus.NOT_A_MEMBER, KaraokeMembershipRules.statusFor(user))
        assertFalse(KaraokeMembershipRules.shouldRemove(user))
    }

    @Test
    fun `paying moves the due date forward a month`() {
        val paidAt = dateOf(2026, Calendar.AUGUST, 1)
        val user = member(paidAt)

        val paidAgain = dateOf(2026, Calendar.SEPTEMBER, 3)
        val updated = KaraokeMembershipRules.applyMonthlyPayment(user, paidAgain)

        assertEquals(paidAgain, updated.lastPaymentAt)
        assertTrue(updated.nextPaymentDueAt > user.nextPaymentDueAt)
        assertEquals(
            MembershipStatus.ACTIVE,
            KaraokeMembershipRules.statusFor(updated, paidAgain)
        )
    }

    @Test
    fun `removing a membership frees the seat but keeps the account`() {
        val user = member(dateOf(2026, Calendar.AUGUST, 1)).copy(karaokeBatchId = "general")

        val removed = KaraokeMembershipRules.removeMembership(user)

        assertFalse(removed.karaokeBatchMember)
        assertEquals("", removed.karaokeBatchId)
        assertEquals(0L, removed.nextPaymentDueAt)
        assertEquals("u1", removed.uid)
    }
}
