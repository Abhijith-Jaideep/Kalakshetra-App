package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.HallRates
import com.example.kalakshetra.data.model.Pricing
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.BookingRepository
import com.example.kalakshetra.data.repository.PricingRepository
import com.example.kalakshetra.ui.components.BookingDateField
import com.example.kalakshetra.ui.components.BookingTextField
import com.example.kalakshetra.ui.components.ButtonLabel
import com.example.kalakshetra.ui.components.LoadingRow
import com.example.kalakshetra.ui.components.formatBookingDate
import com.example.kalakshetra.ui.components.isPastDate
import com.example.kalakshetra.data.model.EmailAddress
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.StringRes

/**
 * Hall / studio booking.
 *
 * The hourly and full-day rates already cover the hall, sound system and AC, so the
 * only extras offered are recording and live streaming.
 */
@Composable
fun StudioBookingScreen(
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val bookingRepository = remember { BookingRepository() }
    val context = LocalContext.current
    val pricingRepository = remember { PricingRepository() }

    // Rates come from Firestore, so nothing can be quoted until they arrive. There is
    // deliberately no built-in fallback: a stale rate would be quoted confidently and
    // then rejected by the rules at the moment of booking.
    var rates by remember { mutableStateOf(HallRates()) }
    var ratesError by remember { mutableStateOf("") }

    var organization by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf("") }
    var eventDateMillis by remember { mutableStateOf<Long?>(null) }
    var hoursText by remember { mutableStateOf("") }
    var fullDay by remember { mutableStateOf(false) }

    var videoRecording by remember { mutableStateOf(false) }
    var youtubeLive by remember { mutableStateOf(false) }
    var facebookLive by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var confirmedBooking by remember { mutableStateOf<Booking?>(null) }

    LaunchedEffect(Unit) {
        pricingRepository.getHallRates(
            onSuccess = { rates = it },
            onError = { ratesError = it }
        )

        authRepository.getCurrentUser(
            onSuccess = { user ->
                if (user != null) {
                    if (organization.isEmpty()) organization = user.fullName
                    if (contactNumber.isEmpty()) contactNumber = user.phoneNumber
                    if (email.isEmpty()) email = user.email
                }
            },
            onError = { }
        )
    }

    val hours = hoursText.toIntOrNull() ?: 0

    val totalAmount = rates.totalFor(
        hours = hours,
        fullDay = fullDay,
        videoRecording = videoRecording,
        youtubeLive = youtubeLive,
        facebookLive = facebookLive
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.studio_booking),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 28.sp,
            lineHeight = 39.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.studio_subtitle),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (ratesError.isNotEmpty()) {
            Text(
                text = ratesError,
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )

            return@Column
        }

        if (!rates.isLoaded) {
            LoadingRow(text = stringResource(R.string.loading_rates))
            return@Column
        }

        val booking = confirmedBooking

        if (booking != null) {
            StudioConfirmationCard(
                booking = booking,
                onDoneClick = { confirmedBooking = null }
            )
            return@Column
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(16.dp)
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BookingTextField(
                    value = organization,
                    onValueChange = {
                        organization = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.organization_name_required),
                    placeholder = stringResource(R.string.enter_name),
                    enabled = !isSubmitting
                )

                BookingTextField(
                    value = contactNumber,
                    onValueChange = {
                        contactNumber = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.contact_required),
                    placeholder = stringResource(R.string.phone_number_hint),
                    enabled = !isSubmitting,
                    keyboardType = KeyboardType.Phone
                )

                BookingTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.email),
                    placeholder = stringResource(R.string.email_address_hint),
                    enabled = !isSubmitting,
                    keyboardType = KeyboardType.Email
                )

                BookingTextField(
                    value = eventType,
                    onValueChange = {
                        eventType = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.event_type_required),
                    placeholder = stringResource(R.string.event_type_hint),
                    enabled = !isSubmitting
                )

                BookingDateField(
                    label = stringResource(R.string.event_date_required),
                    selectedDateMillis = eventDateMillis,
                    onDateSelected = {
                        eventDateMillis = it
                        errorMessage = ""
                    },
                    enabled = !isSubmitting
                )

                CheckRow(
                    label = stringResource(R.string.full_day_booking, rates.fullDay),
                    checked = fullDay,
                    enabled = !isSubmitting,
                    onCheckedChange = {
                        fullDay = it
                        errorMessage = ""
                    }
                )

                if (!fullDay) {
                    BookingTextField(
                        value = hoursText,
                        onValueChange = {
                            hoursText = it.filter { char -> char.isDigit() }
                            errorMessage = ""
                        },
                        label = stringResource(R.string.duration_hours_required),
                        placeholder = stringResource(R.string.duration_hint),
                        enabled = !isSubmitting,
                        keyboardType = KeyboardType.Number
                    )

                    if (hours >= rates.fullDayBreakEvenHours) {
                        Text(
                            text = stringResource(
                                R.string.full_day_cheaper,
                                hours,
                                rates.fullDay
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.add_ons),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    CheckRow(
                        label = stringResource(R.string.video_recording_plus, rates.videoRecording),
                        checked = videoRecording,
                        enabled = !isSubmitting,
                        onCheckedChange = { videoRecording = it }
                    )

                    CheckRow(
                        label = stringResource(R.string.youtube_live),
                        checked = youtubeLive,
                        enabled = !isSubmitting,
                        onCheckedChange = { youtubeLive = it }
                    )

                    CheckRow(
                        label = stringResource(R.string.facebook_live),
                        checked = facebookLive,
                        enabled = !isSubmitting,
                        onCheckedChange = { facebookLive = it }
                    )

                    Text(
                        text = stringResource(
                            R.string.live_streaming_rates,
                            rates.liveStreamSingle,
                            rates.liveStreamCombined
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }

                StudioPaymentSummary(
                    rates = rates,
                    hours = hours,
                    fullDay = fullDay,
                    videoRecording = videoRecording,
                    youtubeLive = youtubeLive,
                    facebookLive = facebookLive
                )

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }

                Button(
                    onClick = {
                        val validationError = validateStudioBooking(
                            organization = organization,
                            contactNumber = contactNumber,
                            eventType = eventType,
                            eventDateMillis = eventDateMillis,
                            hours = hours,
                            fullDay = fullDay
                        )

                        if (validationError != null) {
                            errorMessage = context.getString(validationError)
                            return@Button
                        }

                        isSubmitting = true

                        val newBooking = Booking(
                            bookingType = BookingType.HALL_RENTAL,
                            fullName = organization.trim(),
                            phoneNumber = contactNumber.trim(),
                            email = EmailAddress.normalise(email),
                            organization = organization.trim(),
                            eventType = eventType.trim(),
                            eventDate = formatBookingDate(eventDateMillis!!),
                            hours = if (fullDay) 0 else hours,
                            fullDay = fullDay,
                            videoRecording = videoRecording,
                            youtubeLive = youtubeLive,
                            facebookLive = facebookLive,
                            // Waits for the owner rather than for a payment. The hall
                            // is one room on one date, so availability is decided by
                            // hand before any money is asked for.
                            status = BookingStatus.REQUESTED,
                            // Left blank until the money actually changes hands, which
                            // happens off the app.
                            paymentDate = "",
                            // Rates include GST, so the total is the rate itself.
                            totalAmount = totalAmount,
                            gstAmount = Pricing.gstComponentOf(totalAmount),
                            baseAmount = Pricing.netOf(totalAmount)
                        )

                        bookingRepository.createBooking(
                            booking = newBooking,
                            onSuccess = {
                                isSubmitting = false
                                confirmedBooking = newBooking
                            },
                            onError = {
                                isSubmitting = false
                                errorMessage = it
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    ButtonLabel(
                        text = if (isSubmitting) {
                            stringResource(R.string.sending_request)
                        } else {
                            stringResource(R.string.request_studio_booking)
                        },
                        isBusy = isSubmitting
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPaymentSummary(
    rates: HallRates,
    hours: Int,
    fullDay: Boolean,
    videoRecording: Boolean,
    youtubeLive: Boolean,
    facebookLive: Boolean,
    modifier: Modifier = Modifier
) {
    val hallCost = rates.baseRate(hours = hours, fullDay = fullDay)
    val liveCost = rates.liveStreamCost(youtube = youtubeLive, facebook = facebookLive)
    val recordingCost = if (videoRecording) rates.videoRecording else 0

    val totalAmount = hallCost + recordingCost + liveCost

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.estimate),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 18.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Bold
        )

        AmountRow(
            label = if (fullDay) {
                stringResource(R.string.hall_full_day)
            } else {
                stringResource(R.string.hall_hours, hours)
            },
            amount = hallCost
        )

        if (recordingCost > 0) {
            AmountRow(label = stringResource(R.string.video_recording), amount = recordingCost)
        }

        if (liveCost > 0) {
            AmountRow(
                label = if (youtubeLive && facebookLive) {
                    stringResource(R.string.live_stream_both)
                } else if (youtubeLive) {
                    stringResource(R.string.live_stream_youtube)
                } else {
                    stringResource(R.string.live_stream_facebook)
                },
                amount = liveCost
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        AmountRow(
            label = stringResource(R.string.total_amount),
            amount = totalAmount,
            emphasised = true
        )

        Text(
            text = stringResource(
                R.string.all_rates_include_gst,
                Pricing.GST_PERCENT,
                Pricing.gstComponentOf(totalAmount)
            ),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun AmountRow(
    label: String,
    amount: Int,
    emphasised: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (emphasised) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            fontSize = if (emphasised) 16.sp else 14.sp,
            fontWeight = if (emphasised) FontWeight.Bold else FontWeight.Normal
        )

        Text(
            text = stringResource(R.string.rupees, amount),
            color = MaterialTheme.colorScheme.primary,
            fontSize = if (emphasised) 16.sp else 14.sp,
            fontWeight = if (emphasised) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (checked) 2.dp else 1.dp,
                color = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .border(
                    width = 2.dp,
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = RoundedCornerShape(4.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.padding(horizontal = 6.dp))

        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
            lineHeight = 21.sp,
        )
    }
}

@Composable
private fun StudioConfirmationCard(
    booking: Booking,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.request_sent),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )

            Text(
                text = stringResource(R.string.request_sent),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.request_sent_detail),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )

            Spacer(modifier = Modifier.height(4.dp))

            AmountRow(
                label = stringResource(R.string.amount_payable),
                amount = booking.totalAmount,
                emphasised = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.event_date),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Text(
                    text = booking.eventDate,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDoneClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.done),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Returns an error message, or null when the form is valid.
 */
@StringRes
private fun validateStudioBooking(
    organization: String,
    contactNumber: String,
    eventType: String,
    eventDateMillis: Long?,
    hours: Int,
    fullDay: Boolean
): Int? {
    if (organization.isBlank()) {
        return R.string.error_enter_organization
    }

    if (contactNumber.filter { it.isDigit() }.length < 10) {
        return R.string.error_valid_contact
    }

    if (eventType.isBlank()) {
        return R.string.error_enter_event_type
    }

    if (eventDateMillis == null) {
        return R.string.error_select_event_date
    }

    if (isPastDate(eventDateMillis)) {
        return R.string.error_date_passed
    }

    if (!fullDay && hours <= 0) {
        return R.string.error_enter_duration
    }

    return null
}
