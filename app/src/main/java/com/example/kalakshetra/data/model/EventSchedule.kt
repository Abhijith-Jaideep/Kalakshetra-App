package com.example.kalakshetra.data.model

import java.util.Calendar

object Recurrence {
    /** Same weekday every week, e.g. Aarkum Paadam every Sunday. */
    const val WEEKLY = "weekly"

    /** Nth weekday of each month, e.g. Ganamela every 2nd Saturday. */
    const val MONTHLY_NTH_WEEKDAY = "monthly_nth_weekday"

    /** No fixed schedule; the date is agreed with the user. */
    const val ON_REQUEST = "on_request"
}

/**
 * Works out the concrete date a registration is for.
 *
 * A recurring event is registered for its next occurrence only, never an arbitrary
 * date: registering for Aarkum Paadam books this coming Sunday, and nothing else. That
 * is what lets a seat limit mean "15 seats this Sunday" rather than "15 seats ever".
 *
 * All values are local-midnight millis, so format them with formatLocalDate, not
 * formatBookingDate (which is for the UTC values a Material date picker returns).
 */
object EventSchedule {

    /**
     * The next date [event] runs on, or null when the event has no fixed schedule and
     * the date has to be chosen by hand.
     *
     * An event running today counts as the next occurrence only while today's
     * sittings are still to come. Once the last one has finished, today is spent and
     * the answer rolls to the following occurrence: nobody can register at nine in the
     * evening for a session that ended at five.
     *
     * An event whose slots carry no end time keeps the old behaviour and stays today's
     * event until midnight.
     */
    fun nextOccurrence(event: Event, fromMillis: Long = System.currentTimeMillis()): Long? {
        // Asking from tomorrow, rather than filtering afterwards, is what makes this
        // work for the monthly case too: a spent second Saturday has to roll into next
        // month, and only the search knows how to find that.
        val from = if (isSpentToday(event, fromMillis)) startOfNextDay(fromMillis) else fromMillis

        return when (event.recurrence) {
            Recurrence.WEEKLY -> {
                if (event.dayOfWeek in Calendar.SUNDAY..Calendar.SATURDAY) {
                    nextWeekly(dayOfWeek = event.dayOfWeek, fromMillis = from)
                } else {
                    null
                }
            }

            Recurrence.MONTHLY_NTH_WEEKDAY -> {
                if (event.dayOfWeek in Calendar.SUNDAY..Calendar.SATURDAY && event.weekOfMonth > 0) {
                    nextMonthlyNthWeekday(
                        dayOfWeek = event.dayOfWeek,
                        weekOfMonth = event.weekOfMonth,
                        fromMillis = from
                    )
                } else {
                    null
                }
            }

            else -> null
        }
    }

    /**
     * True when [event] runs today and today's last sitting has already finished.
     *
     * False whenever the answer is not knowable -- no end time configured, or the
     * event does not run today -- so an unconfigured event is never skipped by
     * accident.
     */
    fun isSpentToday(event: Event, fromMillis: Long = System.currentTimeMillis()): Boolean {
        val endMinute = event.lastSlotEndMinuteOfDay

        if (endMinute <= 0) {
            return false
        }

        val now = Calendar.getInstance().apply { timeInMillis = fromMillis }

        if (now.get(Calendar.DAY_OF_WEEK) != event.dayOfWeek) {
            return false
        }

        // A monthly event only runs on its nth weekday, so any other week is not its
        // day at all and nothing has been spent.
        if (event.recurrence == Recurrence.MONTHLY_NTH_WEEKDAY) {
            val todayStart = startOfDay(fromMillis).timeInMillis
            val thisMonths = nthWeekdayOfMonth(
                year = now.get(Calendar.YEAR),
                month = now.get(Calendar.MONTH),
                dayOfWeek = event.dayOfWeek,
                weekOfMonth = event.weekOfMonth
            )

            if (thisMonths != todayStart) {
                return false
            }
        }

        val minutesNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        return minutesNow >= endMinute
    }

    private fun startOfNextDay(fromMillis: Long): Long =
        startOfDay(fromMillis).apply { add(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    /** The next [dayOfWeek] on or after the given day. */
    fun nextWeekly(dayOfWeek: Int, fromMillis: Long): Long {
        val calendar = startOfDay(fromMillis)
        val daysAhead = (dayOfWeek - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7
        calendar.add(Calendar.DAY_OF_MONTH, daysAhead)
        return calendar.timeInMillis
    }

    /**
     * The next occurrence of the [weekOfMonth]th [dayOfWeek]. Rolls into a later month
     * when this month's has already passed, or when this month has no such weekday
     * (a 5th Saturday, for instance).
     */
    fun nextMonthlyNthWeekday(dayOfWeek: Int, weekOfMonth: Int, fromMillis: Long): Long {
        val today = startOfDay(fromMillis)

        // A 5th weekday can be missing, so look ahead a few months rather than one.
        var monthsAhead = 0

        while (monthsAhead < 13) {
            val cursor = startOfDay(fromMillis).apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, monthsAhead)
            }

            val candidate = nthWeekdayOfMonth(
                year = cursor.get(Calendar.YEAR),
                month = cursor.get(Calendar.MONTH),
                dayOfWeek = dayOfWeek,
                weekOfMonth = weekOfMonth
            )

            if (candidate != null && candidate >= today.timeInMillis) {
                return candidate
            }

            monthsAhead++
        }

        // Unreachable for any real schedule; fall back to the plain weekly answer.
        return nextWeekly(dayOfWeek = dayOfWeek, fromMillis = fromMillis)
    }

    /** Null when the month does not contain that many of the given weekday. */
    fun nthWeekdayOfMonth(
        year: Int,
        month: Int,
        dayOfWeek: Int,
        weekOfMonth: Int
    ): Long? {
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }

        val firstMatching = 1 + ((dayOfWeek - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7)
        val day = firstMatching + (weekOfMonth - 1) * 7

        if (day > calendar.getActualMaximum(Calendar.DAY_OF_MONTH)) {
            return null
        }

        calendar.set(Calendar.DAY_OF_MONTH, day)
        return calendar.timeInMillis
    }

    private fun startOfDay(millis: Long): Calendar =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
}
