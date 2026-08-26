package com.example.kalakshetra.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.kalakshetra.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Reminders, scheduled on the phone rather than pushed from a server.
 *
 * Everything reminded about here is something the app already knows the date of: the
 * event a booking is for, the day a karaoke fee falls due, the next occurrence of a
 * weekly programme. None of it needs a backend, which means no push infrastructure, no
 * service account key, no cost, and reminders that still arrive with the phone offline.
 *
 * What this deliberately cannot do is anything the owner triggers at an unpredictable
 * moment -- a studio booking being approved, say. That needs a real push and is a
 * separate piece of work.
 *
 * WorkManager rather than exact alarms. These are "some time that morning" reminders,
 * not alarm-clock events, and exact alarms need a permission Play scrutinises and
 * Android increasingly restricts. The cost is that a reminder can drift by a few
 * minutes if the phone is in a deep doze, which for this does not matter.
 */
object Reminders {

    /** Reminders about something happening: events, and the live stream. */
    private const val CHANNEL_EVENTS = "reminders"

    /** Money falling due. Separate so it can be silenced on its own. */
    private const val CHANNEL_PAYMENTS = "payments"

    private const val KEY_TITLE = "title"
    private const val KEY_TEXT = "text"
    private const val KEY_CHANNEL = "channel"
    private const val KEY_ID = "id"

    /** Reminders land in the morning, not at midnight when nobody is looking. */
    private const val REMINDER_HOUR = 8

    /** Long enough to arrange to pay, short enough to still be the current month. */
    private const val PAYMENT_NOTICE_DAYS = 3

    /**
     * Android 13 and up will not show a notification without this, and asking is the
     * caller's job because it needs an Activity. Everything here is a no-op until it
     * is granted, rather than a crash.
     */
    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Created once, ignored on every later call. Channels must exist before the first
     * notification, and their name is what the person sees in Android's settings, so
     * it is translated like anything else on screen.
     */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_EVENTS,
                context.getString(R.string.notif_channel_events),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PAYMENTS,
                context.getString(R.string.notif_channel_payments),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    /**
     * "Your event is today", on the morning of the day someone booked.
     *
     * Keyed on the booking id, so re-running this after every load replaces the
     * pending reminder rather than stacking a second copy of it.
     */
    fun forBooking(
        context: Context,
        bookingId: String,
        programName: String,
        eventDateMillis: Long
    ) {
        if (bookingId.isBlank() || eventDateMillis <= 0L) {
            return
        }

        schedule(
            context = context,
            uniqueName = "event-$bookingId",
            whenMillis = morningOf(eventDateMillis),
            channel = CHANNEL_EVENTS,
            title = context.getString(R.string.notif_event_today, programName),
            text = context.getString(R.string.notif_event_today_detail)
        )
    }

    /**
     * "The stream is today", on the morning of the next occurrence.
     *
     * Not the same thing as knowing the channel is broadcasting: this fires on the day
     * the programme is scheduled, whether or not anyone remembered to press Go Live.
     * Knowing for certain would mean polling YouTube in the background, which costs
     * battery all week to be right about one morning.
     */
    fun forLiveStream(
        context: Context,
        eventId: String,
        programName: String,
        nextOccurrenceMillis: Long,
        /**
         * Minutes past midnight the programme begins, from the event's first slot.
         * Zero when the event does not say, and the reminder then falls back to the
         * morning rather than not arriving at all.
         */
        startMinuteOfDay: Int
    ) {
        if (eventId.isBlank() || nextOccurrenceMillis <= 0L) {
            return
        }

        val at = if (startMinuteOfDay > 0) {
            atMinuteOfDay(nextOccurrenceMillis, startMinuteOfDay)
        } else {
            morningOf(nextOccurrenceMillis)
        }

        schedule(
            context = context,
            uniqueName = "live-$eventId",
            whenMillis = at,
            channel = CHANNEL_EVENTS,
            title = context.getString(R.string.notif_live_now, programName),
            text = context.getString(R.string.notif_live_now_detail)
        )
    }

    /**
     * The karaoke fee, a few days before it falls due.
     *
     * Before rather than after on purpose: a reminder that arrives once the seat is
     * already at risk is a complaint, not a reminder.
     */
    fun forKaraokePayment(
        context: Context,
        nextPaymentDueAt: Long,
        monthlyFee: Int
    ) {
        if (nextPaymentDueAt <= 0L) {
            cancel(context, "karaoke-payment")
            return
        }

        val remindOn = Calendar.getInstance().apply {
            timeInMillis = nextPaymentDueAt
            add(Calendar.DAY_OF_YEAR, -PAYMENT_NOTICE_DAYS)
        }.timeInMillis

        schedule(
            context = context,
            uniqueName = "karaoke-payment",
            whenMillis = morningOf(remindOn),
            channel = CHANNEL_PAYMENTS,
            title = context.getString(R.string.notif_payment_due),
            text = context.getString(R.string.notif_payment_due_detail, monthlyFee)
        )
    }

    fun cancel(context: Context, uniqueName: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName)
    }

    /**
     * Moves a timestamp to [REMINDER_HOUR] on the same day.
     *
     * Booking dates are stored as midnight, and a notification at midnight is one
     * nobody reads.
     */
    private fun morningOf(millis: Long): Long =
        atMinuteOfDay(millis, REMINDER_HOUR * 60)

    /** Moves a timestamp to a given number of minutes past midnight on the same day. */
    private fun atMinuteOfDay(millis: Long, minuteOfDay: Int): Long =
        Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun schedule(
        context: Context,
        uniqueName: String,
        whenMillis: Long,
        channel: String,
        title: String,
        text: String
    ) {
        val delay = whenMillis - System.currentTimeMillis()

        // Already past. Cancelling rather than firing immediately: a reminder about
        // this morning, delivered this afternoon, is worse than none.
        if (delay <= 0L) {
            cancel(context, uniqueName)
            return
        }

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(KEY_TITLE, title)
                    .putString(KEY_TEXT, text)
                    .putString(KEY_CHANNEL, channel)
                    .putInt(KEY_ID, uniqueName.hashCode())
                    .build()
            )
            .build()

        // REPLACE, so refreshing after every load updates a pending reminder in place
        // instead of queueing another one beside it.
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /**
     * Posts one reminder. Carries its own text rather than looking anything up, so a
     * reminder says what it was scheduled to say even if the booking has since gone.
     */
    class ReminderWorker(
        private val context: Context,
        parameters: WorkerParameters
    ) : Worker(context, parameters) {

        override fun doWork(): Result {
            if (!canNotify(context)) {
                return Result.success()
            }

            val notification = NotificationCompat.Builder(
                context,
                inputData.getString(KEY_CHANNEL) ?: CHANNEL_EVENTS
            )
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setContentTitle(inputData.getString(KEY_TITLE))
                .setContentText(inputData.getString(KEY_TEXT))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(inputData.getString(KEY_TEXT))
                )
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            try {
                NotificationManagerCompat.from(context)
                    .notify(inputData.getInt(KEY_ID, 0), notification)
            } catch (exception: SecurityException) {
                // Permission revoked between scheduling and firing. Nothing to do,
                // and certainly nothing worth retrying.
                return Result.success()
            }

            return Result.success()
        }
    }
}
