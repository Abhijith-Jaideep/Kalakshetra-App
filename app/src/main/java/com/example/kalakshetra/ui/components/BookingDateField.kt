package com.example.kalakshetra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R

/**
 * Tappable field that opens a Material 3 date picker.
 *
 * The selected value is kept as UTC millis, matching what [DatePicker] reports, and is
 * formatted for display in the same time zone so the shown date always matches the tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDateField(
    label: String,
    selectedDateMillis: Long?,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.select_date),
    enabled: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(12.dp)
                )
                .background(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(enabled = enabled) { showPicker = true }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.padding(horizontal = 6.dp))

            Text(
                text = selectedDateMillis?.let { formatBookingDate(it) } ?: placeholder,
                color = if (selectedDateMillis == null) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                fontSize = 15.sp,
                lineHeight = 21.sp,
            )
        }
    }

    if (showPicker) {
        // Past dates are greyed out rather than merely rejected on submit: nobody can
        // attend a session that has already happened, and a disabled date explains
        // itself where an error after the fact does not. Rebuilt on each open so the
        // boundary follows the calendar day, not the moment the process started.
        val selectableDates = remember { NotInThePast() }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDateMillis,
            selectableDates = selectableDates
        )

        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showPicker = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.ok),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Blocks any date before today.
 *
 * Compared in UTC because that is what [DatePicker] reports. Today's UTC midnight is
 * earlier than today anywhere ahead of UTC, so today itself stays selectable in India.
 */
@OptIn(ExperimentalMaterial3Api::class)
private class NotInThePast : SelectableDates {

    private val today: Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private val todayUtcMillis: Long = today.timeInMillis

    // Read from the same calendar so the year grid and the day grid never disagree
    // over a new year's boundary.
    private val currentYear: Int = today.get(Calendar.YEAR)

    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        utcTimeMillis >= todayUtcMillis

    override fun isSelectableYear(year: Int): Boolean = year >= currentYear
}

/**
 * True once the given day is over.
 *
 * The picker already greys out past days, but a form left open across midnight can
 * still hold one, so submission checks again. A whole day of slack is allowed because
 * callers mix picker values (UTC midnight) with schedule values (local midnight), and
 * the two conventions are always less than a day apart.
 */
fun isPastDate(millis: Long): Boolean =
    millis + DAY_IN_MILLIS <= System.currentTimeMillis()

private const val DAY_IN_MILLIS = 24L * 60 * 60 * 1000

/**
 * For values that came from a Material [DatePicker], which reports UTC midnight.
 */
fun formatBookingDate(millis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date(millis))
}

/**
 * For values computed with Calendar, such as an event's next occurrence, which are
 * local midnight. Using [formatBookingDate] on those would shift the date.
 *
 * This is the form stored on a booking, so it matches [formatBookingDate]'s pattern.
 */
fun formatLocalDate(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))

/** Same date with the weekday spelled out, for display only. */
fun formatLocalDateWithDay(millis: Long): String =
    SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date(millis))
