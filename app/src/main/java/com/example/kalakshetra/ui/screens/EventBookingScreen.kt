package com.example.kalakshetra.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.Event
import com.example.kalakshetra.data.model.EventSchedule
import com.example.kalakshetra.data.model.EventSlot
import com.example.kalakshetra.data.model.Gender
import com.example.kalakshetra.data.model.Pricing
import com.example.kalakshetra.data.model.SlotCounter
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.BookingRepository
import com.example.kalakshetra.data.repository.PaymentRepository
import com.example.kalakshetra.ui.payment.startPaymentFor
import com.example.kalakshetra.ui.components.BookingDateField
import com.example.kalakshetra.ui.components.BookingTextField
import com.example.kalakshetra.ui.components.ButtonLabel
import com.example.kalakshetra.ui.components.PaymentSummaryCard
import com.example.kalakshetra.ui.components.formatBookingDate
import com.example.kalakshetra.ui.components.formatLocalDate
import com.example.kalakshetra.ui.components.formatLocalDateWithDay
import com.example.kalakshetra.ui.components.isPastDate
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import androidx.annotation.StringRes
import com.example.kalakshetra.ui.theme.localised


/**
 * Participation registration form for a single [event].
 *
 * Everything shown is driven by the event, so one screen serves every program rather
 * than each one needing its own form. Name and WhatsApp number are prefilled from the
 * signed-in user's profile and stay editable.
 */
@Composable
fun EventBookingScreen(
    event: Event,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val bookingRepository = remember { BookingRepository() }
    val context = LocalContext.current
    val paymentRepository = remember { PaymentRepository() }

    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity

    var fullName by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var selectedSlotId by remember { mutableStateOf("") }
    var slotCounts by remember { mutableStateOf<Map<String, SlotCounter>>(emptyMap()) }

    // A recurring event is registered for its next occurrence only. Events with no
    // fixed schedule fall back to the user proposing a date.
    val scheduledDateMillis = remember(event.id) { EventSchedule.nextOccurrence(event) }
    var requestedDateMillis by remember { mutableStateOf<Long?>(null) }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var confirmedBooking by remember { mutableStateOf<Booking?>(null) }
    var myRegistrations by remember { mutableStateOf<Map<String, Booking>>(emptyMap()) }

    // Kept separate from errorMessage: the confirmation card replaces the form, so a
    // payment problem has to be shown on the card or it is never seen.
    var paymentError by remember { mutableStateOf("") }

    // Prefill from the signed-in user's profile. Silent on failure: the user can
    // still type the details in by hand.
    LaunchedEffect(Unit) {
        authRepository.getCurrentUser(
            onSuccess = { user ->
                if (user != null) {
                    if (fullName.isEmpty()) fullName = user.fullName
                    if (whatsappNumber.isEmpty()) whatsappNumber = user.phoneNumber
                    if (gender.isEmpty()) gender = user.gender
                }
            },
            onError = { }
        )
    }

    // A single-slot event has nothing to choose, so select it up front.
    LaunchedEffect(event.id) {
        if (event.slots.size == 1) {
            selectedSlotId = event.orderedSlots.first().first
        }
    }

    // Seats taken for this particular occurrence. Advisory: the write transaction is
    // what actually stops an overbooking.
    LaunchedEffect(event.id, scheduledDateMillis) {
        val dateMillis = scheduledDateMillis ?: return@LaunchedEffect

        bookingRepository.getSlotCounts(
            eventId = event.id,
            eventDateMillis = dateMillis,
            slotIds = event.slots.keys.toList(),
            onSuccess = { slotCounts = it },
            onError = { }
        )

        // Slots this user already holds, so the form can mark them rather than let
        // them submit something the transaction would reject.
        bookingRepository.getExistingRegistrations(
            eventId = event.id,
            eventDateMillis = dateMillis,
            slotIds = event.slots.keys.toList(),
            onSuccess = { myRegistrations = it },
            onError = { }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = stringResource(R.string.back),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onBackClick() }
        )

        Spacer(modifier = Modifier.height(20.dp))

        val booking = confirmedBooking

        if (booking != null) {
            BookingConfirmationCard(
                booking = booking,
                onDoneClick = onBackClick,
                paymentError = paymentError,
                onRetryPayment = {
                    paymentError = ""
                    startPaymentFor(
                        scope = scope,
                        activity = activity,
                        paymentRepository = paymentRepository,
                        booking = booking,
                        onPaid = { confirmedBooking = it },
                        onFailed = { paymentError = it }
                    )
                }
            )
            return@Column
        }

        // Every slot already taken by this user: nothing left to book.
        if (event.slots.isNotEmpty() && myRegistrations.size == event.slots.size) {
            BookingConfirmationCard(
                booking = myRegistrations.values.first(),
                onDoneClick = onBackClick,
                alreadyRegistered = true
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
                Column {
                    Text(
                        text = stringResource(
                            R.string.event_participation,
                            localised(event.title, event.titleMl)
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 20.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        // The Malayalam day and time when Firestore has them.
                        // This line read "Every 2nd Saturday - 2:00 PM" in the
                        // middle of an otherwise Malayalam page.
                        text = stringResource(
                            R.string.day_dot_time,
                            localised(event.day, event.dayMl),
                            localised(event.time, event.timeMl)
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }

                if (scheduledDateMillis != null) {
                    ScheduledDateNotice(
                        dateText = formatLocalDateWithDay(scheduledDateMillis)
                    )
                } else {
                    BookingDateField(
                        label = stringResource(R.string.preferred_event_date_required),
                        selectedDateMillis = requestedDateMillis,
                        onDateSelected = {
                            requestedDateMillis = it
                            errorMessage = ""
                        },
                        enabled = !isSubmitting
                    )
                }

                BookingTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.full_name_required),
                    placeholder = stringResource(R.string.enter_full_name),
                    enabled = !isSubmitting
                )

                BookingTextField(
                    value = whatsappNumber,
                    onValueChange = {
                        whatsappNumber = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.whatsapp_number_required),
                    placeholder = stringResource(R.string.whatsapp_hint),
                    enabled = !isSubmitting,
                    keyboardType = KeyboardType.Phone
                )

                if (event.requiresGender) {
                    GenderSelector(
                        selectedGender = gender,
                        onGenderSelected = {
                            gender = it
                            errorMessage = ""
                        },
                        enabled = !isSubmitting
                    )
                }

                if (event.slots.size > 1) {
                    SlotSelector(
                        slots = event.orderedSlots,
                        selectedSlotId = selectedSlotId,
                        gender = gender,
                        slotCounts = slotCounts,
                        bookedSlotIds = myRegistrations.keys,
                        onSlotSelected = {
                            selectedSlotId = it
                            errorMessage = ""
                        },
                        enabled = !isSubmitting
                    )
                } else {
                    // A single-slot event has no picker, so its seat counts would
                    // otherwise never be shown. Ganamela is exactly that case, and it
                    // is the one event where the split matters: six places for men and
                    // four for women fill at different rates, and someone needs to see
                    // the side that applies to them before they fill the form in.
                    val onlySlot = event.orderedSlots.firstOrNull()

                    if (onlySlot != null && onlySlot.second.hasGenderSplit) {
                        SplitSeatsRow(
                            slot = onlySlot.second,
                            counter = slotCounts[onlySlot.first]
                        )
                    }
                }

                PaymentSummaryCard(
                    title = stringResource(R.string.payment_details),
                    label = stringResource(R.string.amount_payable),
                    totalAmount = event.price,
                    footnote = stringResource(R.string.complimentary_note)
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
                        val eventDateMillis = scheduledDateMillis ?: requestedDateMillis
                        val slot = event.slots[selectedSlotId]

                        val validationError = validateParticipation(
                            fullName = fullName,
                            whatsappNumber = whatsappNumber,
                            gender = gender,
                            requiresGender = event.requiresGender,
                            selectedSlotId = selectedSlotId,
                            requiresSlot = event.slots.isNotEmpty(),
                            eventDateMillis = eventDateMillis
                        )

                        if (validationError != null) {
                            errorMessage = context.getString(validationError)
                            return@Button
                        }

                        if (slot == null) {
                            errorMessage = context.getString(R.string.error_select_slot)
                            return@Button
                        }

                        isSubmitting = true

                        // A scheduled date is local midnight; a user-picked one comes
                        // from the date picker as UTC, so each gets its own formatter.
                        val eventDateText = if (scheduledDateMillis != null) {
                            formatLocalDate(scheduledDateMillis)
                        } else {
                            formatBookingDate(requestedDateMillis!!)
                        }

                        val newBooking = Booking(
                            bookingType = BookingType.EVENT_PARTICIPATION,
                            fullName = fullName.trim(),
                            phoneNumber = whatsappNumber.trim(),
                            gender = gender,
                            // Recorded as now rather than asked for: the payment is
                            // being made at this moment, and a user should not be able
                            // to backdate the claim.
                            paymentDate = formatLocalDate(System.currentTimeMillis()),
                            // Prices include GST: the total is what the event says, and
                            // the tax is the portion of it, never an addition.
                            totalAmount = event.price,
                            gstAmount = Pricing.gstComponentOf(event.price),
                            baseAmount = Pricing.netOf(event.price),
                            eventId = event.id,
                            programName = event.title,
                            selectedTimeSlot = slot.label,
                            eventDate = eventDateText,
                            eventDateMillis = eventDateMillis!!
                        )

                        bookingRepository.registerForEvent(
                            booking = newBooking,
                            slotId = selectedSlotId,
                            slot = slot,
                            onSuccess = { held ->
                                // The seat is now held and the booking is pending.
                                // Payment is what turns it into a confirmed place.
                                startPaymentFor(
                                    scope = scope,
                                    activity = activity,
                                    paymentRepository = paymentRepository,
                                    booking = held,
                                    onPaid = { paid ->
                                        isSubmitting = false
                                        confirmedBooking = paid
                                    },
                                    onFailed = {
                                        isSubmitting = false
                                        // The seat stays held so they can retry from
                                        // their bookings without losing their place.
                                        confirmedBooking = held
                                        paymentError = it
                                    }
                                )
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
                            stringResource(R.string.opening_payment)
                        } else {
                            stringResource(R.string.confirm_registration)
                        },
                        isBusy = isSubmitting
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotSelector(
    slots: List<Pair<String, EventSlot>>,
    selectedSlotId: String,
    gender: String,
    slotCounts: Map<String, SlotCounter>,
    bookedSlotIds: Set<String>,
    onSlotSelected: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FieldLabel(text = stringResource(R.string.select_time_slot_required))

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEach { (slotId, slot) ->
                val counter = slotCounts[slotId]
                val taken = seatsTaken(counter, slot, gender)
                val allowed = slot.limitFor(gender)
                val remaining = (allowed - taken).coerceAtLeast(0)
                val alreadyBooked = slotId in bookedSlotIds
                val slotAvailable = !alreadyBooked && (allowed == 0 || remaining > 0)

                SelectableRow(
                    selected = slotId == selectedSlotId,
                    enabled = enabled && slotAvailable,
                    onClick = { onSlotSelected(slotId) }
                ) {
                    Column {
                        Text(
                            text = slot.label,
                            color = if (slotAvailable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                        )

                        Text(
                            text = when {
                                alreadyBooked -> stringResource(R.string.registered_for_this_slot)
                                allowed == 0 -> stringResource(R.string.slot_open)

                                // A split slot shows both sides, whether or not a
                                // gender has been picked yet. Ganamela's six and four
                                // fill at different rates, and someone deciding
                                // whether to come needs to see the side that applies
                                // to them rather than a total that hides it.
                                slot.hasGenderSplit -> stringResource(
                                    R.string.seats_men_women,
                                    (slot.maleLimit - (counter?.maleCount ?: 0))
                                        .coerceAtLeast(0),
                                    slot.maleLimit,
                                    (slot.femaleLimit - (counter?.femaleCount ?: 0))
                                        .coerceAtLeast(0),
                                    slot.femaleLimit
                                )

                                slotAvailable ->
                                    stringResource(R.string.seats_available_of, remaining, allowed)
                                else -> stringResource(R.string.slot_full)
                            },
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * How many places are left on each side of a gender split.
 *
 * Advisory, like every other count on this screen: the write transaction is what
 * actually stops an overbooking. This exists so somebody is not filling in a form for
 * a side that is already full.
 */
@Composable
private fun SplitSeatsRow(
    slot: EventSlot,
    counter: SlotCounter?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FieldLabel(text = stringResource(R.string.seats_remaining))

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(
                R.string.seats_men_women,
                (slot.maleLimit - (counter?.maleCount ?: 0)).coerceAtLeast(0),
                slot.maleLimit,
                (slot.femaleLimit - (counter?.femaleCount ?: 0)).coerceAtLeast(0),
                slot.femaleLimit
            ),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
    }
}

/** Seats already taken, respecting a gender split when the slot has one. */
private fun seatsTaken(counter: SlotCounter?, slot: EventSlot, gender: String): Int {
    if (counter == null) return 0

    return when {
        !slot.hasGenderSplit -> counter.count
        gender == Gender.MALE -> counter.maleCount
        gender == Gender.FEMALE -> counter.femaleCount
        else -> counter.count
    }
}

@Composable
private fun GenderSelector(
    selectedGender: String,
    onGenderSelected: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FieldLabel(text = stringResource(R.string.gender_required))

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Gender.MALE to stringResource(R.string.male),
                Gender.FEMALE to stringResource(R.string.female)
            ).forEach { (value, label) ->
                SelectableRow(
                    selected = selectedGender == value,
                    enabled = enabled,
                    onClick = { onGenderSelected(value) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                    )
                }
            }
        }
    }
}

/**
 * Shows the fixed date this registration is for. Recurring events are booked for their
 * next occurrence only, so there is nothing for the user to choose.
 */
@Composable
private fun ScheduledDateNotice(
    dateText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = stringResource(R.string.registering_for),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )

        Text(
            text = dateText,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun SelectableRow(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = RoundedCornerShape(12.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioDot(selected = selected)

        Spacer(modifier = Modifier.padding(horizontal = 6.dp))

        content()
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .border(
                width = 2.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun BookingConfirmationCard(
    booking: Booking,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier,
    alreadyRegistered: Boolean = false,
    paymentError: String = "",
    onRetryPayment: (() -> Unit)? = null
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
                contentDescription = stringResource(R.string.registration_submitted),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )

            Text(
                text = when {
                    alreadyRegistered -> stringResource(R.string.already_registered)
                    booking.status == BookingStatus.CONFIRMED -> stringResource(R.string.registration_confirmed)
                    else -> stringResource(R.string.place_held)
                },
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = when {
                    alreadyRegistered ->
                        stringResource(R.string.already_registered_detail)

                    booking.status == BookingStatus.CONFIRMED ->
                        stringResource(R.string.payment_received_detail)

                    else ->
                        stringResource(R.string.place_held_detail)
                },
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )

            if (paymentError.isNotEmpty()) {
                Text(
                    text = paymentError,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            ConfirmationRow(label = stringResource(R.string.program), value = booking.programName)

            if (booking.eventDate.isNotEmpty()) {
                ConfirmationRow(label = stringResource(R.string.event_date), value = booking.eventDate)
            }

            if (booking.selectedTimeSlot.isNotEmpty()) {
                ConfirmationRow(label = stringResource(R.string.slot), value = booking.selectedTimeSlot)
            }

            ConfirmationRow(label = stringResource(R.string.name), value = booking.fullName)
            ConfirmationRow(label = stringResource(R.string.whatsapp), value = booking.phoneNumber)
            ConfirmationRow(label = stringResource(R.string.payment_date_caps), value = booking.paymentDate)
            ConfirmationRow(
                label = stringResource(R.string.total_paid_caps),
                value = stringResource(R.string.rupees, booking.totalAmount)
            )
            ConfirmationRow(
                label = stringResource(R.string.status),
                value = booking.status.replaceFirstChar { it.uppercase() }
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (onRetryPayment != null &&
                !alreadyRegistered &&
                booking.status != BookingStatus.CONFIRMED
            ) {
                Button(
                    onClick = onRetryPayment,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pay_now),
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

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

@Composable
private fun ConfirmationRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Returns an error message, or null when the form is valid.
 */
@StringRes
private fun validateParticipation(
    fullName: String,
    whatsappNumber: String,
    gender: String,
    requiresGender: Boolean,
    selectedSlotId: String,
    requiresSlot: Boolean,
    eventDateMillis: Long?
): Int? {
    if (eventDateMillis == null) {
        return R.string.error_select_event_date
    }

    if (isPastDate(eventDateMillis)) {
        return R.string.error_date_passed
    }

    if (fullName.isBlank()) {
        return R.string.error_enter_name
    }

    if (whatsappNumber.filter { it.isDigit() }.length < 10) {
        return R.string.error_valid_whatsapp
    }

    if (requiresGender && gender.isBlank()) {
        return R.string.error_select_gender
    }

    if (requiresSlot && selectedSlotId.isBlank()) {
        return R.string.error_select_slot
    }

    return null
}
