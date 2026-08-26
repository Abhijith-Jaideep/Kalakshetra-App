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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.Gender
import com.example.kalakshetra.data.model.KaraokeBatch
import com.example.kalakshetra.data.model.KaraokeBatches
import com.example.kalakshetra.data.model.KaraokeRates
import com.example.kalakshetra.data.model.KaraokeMembershipRules
import com.example.kalakshetra.data.model.MembershipStatus
import com.example.kalakshetra.data.model.Pricing
import com.example.kalakshetra.data.model.User
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.MembershipRepository
import com.example.kalakshetra.data.repository.PricingRepository
import com.example.kalakshetra.ui.components.formatLocalDate
import com.example.kalakshetra.ui.components.ButtonLabel
import com.example.kalakshetra.ui.components.LoadingRow
import android.app.Activity
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.kalakshetra.data.repository.PaymentRepository
import com.example.kalakshetra.ui.payment.startPaymentFor
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R

/**
 * Join a karaoke practice batch, or record a monthly payment.
 *
 * Nothing here grants membership. Both actions submit a pending payment record that an
 * admin confirms once the money has arrived, which is what makes "has this person paid
 * their admission fee?" a question with a real answer.
 */
@Composable
fun KaraokeMembershipScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val membershipRepository = remember { MembershipRepository() }
    val context = LocalContext.current
    val pricingRepository = remember { PricingRepository() }
    val paymentRepository = remember { PaymentRepository() }

    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity

    // Fees come from Firestore. No local fallback on purpose: a stale fee would be
    // shown confidently and then refused by the rules when the payment is attempted.
    var rates by remember { mutableStateOf(KaraokeRates()) }
    var ratesError by remember { mutableStateOf("") }

    var user by remember { mutableStateOf<User?>(null) }
    var pendingBooking by remember { mutableStateOf<Booking?>(null) }

    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    var selectedBatch by remember { mutableStateOf<KaraokeBatch?>(null) }

    fun reload() {
        isLoading = true

        pricingRepository.getKaraokeRates(
            onSuccess = { rates = it },
            onError = { ratesError = it }
        )

        authRepository.getCurrentUser(
            onSuccess = { loaded ->
                user = loaded

                membershipRepository.getPendingMembershipBooking(
                    onSuccess = {
                        pendingBooking = it
                        isLoading = false
                    },
                    onError = {
                        // A missing payment record should not hide the join form.
                        pendingBooking = null
                        isLoading = false
                    }
                )
            },
            onError = {
                errorMessage = it
                isLoading = false
            }
        )
    }

    LaunchedEffect(Unit) { reload() }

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

        Text(
            text = stringResource(R.string.karaoke_batches_title),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 26.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        val currentUser = user
        val pending = pendingBooking

        when {
            ratesError.isNotEmpty() -> StatusMessage(ratesError)

            isLoading || !rates.isLoaded -> LoadingRow(stringResource(R.string.loading_membership))

            errorMessage.isNotEmpty() -> StatusMessage(errorMessage, isError = true)

            // An unconfirmed payment takes priority: the user has already told us they
            // paid, so offering the form again would invite a duplicate payment.
            pending != null -> PendingPaymentCard(
                rates = rates,
                booking = pending,
                isSubmitting = isSubmitting,
                onPayClick = {
                    isSubmitting = true
                    errorMessage = ""

                    startPaymentFor(
                        scope = scope,
                        activity = activity,
                        paymentRepository = paymentRepository,
                        booking = pending,
                        onPaid = {
                            isSubmitting = false
                            reload()
                        },
                        onFailed = {
                            isSubmitting = false
                            errorMessage = it
                        }
                    )
                }
            )

            currentUser != null && currentUser.karaokeBatchMember -> MembershipStatusCard(
                rates = rates,
                user = currentUser,
                isSubmitting = isSubmitting,
                onRecordPayment = {
                    val batch = KaraokeBatches.byId(currentUser.karaokeBatchId)

                    isSubmitting = true

                    membershipRepository.recordMonthlyPayment(
                        rates = rates,
                        batchId = currentUser.karaokeBatchId,
                        batchName = batch?.name.orEmpty(),
                        fullName = currentUser.fullName,
                        phoneNumber = currentUser.phoneNumber,
                        paymentDate = formatLocalDate(System.currentTimeMillis()),
                        onSuccess = { booking ->
                            // Straight into Razorpay, the same as an event
                            // registration. Creating the booking and stopping there
                            // left someone who had just tapped Pay looking at an
                            // unchanged screen, with the actual payment hidden behind
                            // Pay Now in their profile.
                            startPaymentFor(
                                scope = scope,
                                activity = activity,
                                paymentRepository = paymentRepository,
                                booking = booking,
                                onPaid = {
                                    isSubmitting = false
                                    // Membership is granted by the backend on a
                                    // verified payment, so the screen has to re-read
                                    // rather than assume.
                                    reload()
                                },
                                onFailed = {
                                    isSubmitting = false
                                    errorMessage = it
                                    // The booking stays pending so it can be paid
                                    // later from the profile.
                                    reload()
                                }
                            )
                        },
                        onError = {
                            isSubmitting = false
                            errorMessage = it
                        }
                    )
                }
            )

            else -> JoinBatchCard(
                rates = rates,
                user = currentUser,
                selectedBatch = selectedBatch,
                onBatchSelected = {
                    selectedBatch = it
                    errorMessage = ""
                },
                isSubmitting = isSubmitting,
                errorMessage = errorMessage,
                onJoinClick = {
                    val batch = selectedBatch

                    if (batch == null) {
                        errorMessage = context.getString(R.string.error_select_batch)
                        return@JoinBatchCard
                    }

                    if (batch.ladiesOnly && currentUser?.gender == Gender.MALE) {
                        errorMessage = context.getString(R.string.error_pink_batch_ladies)
                        return@JoinBatchCard
                    }

                    isSubmitting = true

                    membershipRepository.requestMembership(
                        rates = rates,
                        batchId = batch.id,
                        batchName = batch.name,
                        fullName = currentUser?.fullName.orEmpty(),
                        phoneNumber = currentUser?.phoneNumber.orEmpty(),
                        paymentDate = formatLocalDate(System.currentTimeMillis()),
                        includeAdmission = currentUser?.admissionFeePaid != true,
                        onSuccess = { booking ->
                            // Straight into Razorpay, the same as an event
                            // registration. Creating the booking and stopping there
                            // left someone who had just tapped Pay looking at an
                            // unchanged screen, with the actual payment hidden behind
                            // Pay Now in their profile.
                            startPaymentFor(
                                scope = scope,
                                activity = activity,
                                paymentRepository = paymentRepository,
                                booking = booking,
                                onPaid = {
                                    isSubmitting = false
                                    // Membership is granted by the backend on a
                                    // verified payment, so the screen has to re-read
                                    // rather than assume.
                                    reload()
                                },
                                onFailed = {
                                    isSubmitting = false
                                    errorMessage = it
                                    // The booking stays pending so it can be paid
                                    // later from the profile.
                                    reload()
                                }
                            )
                        },
                        onError = {
                            isSubmitting = false
                            errorMessage = it
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun PendingPaymentCard(
    rates: KaraokeRates,
    booking: Booking,
    isSubmitting: Boolean,
    onPayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isJoining = booking.bookingType == BookingType.KARAOKE_MEMBERSHIP

    OutlinedCard(modifier = modifier) {
        Icon(
            imageVector = Icons.Default.HourglassTop,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp)
        )

        Text(
            text = stringResource(R.string.payment_not_completed),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold
        )

        // This card used to say a payment was being verified by hand. Nothing is:
        // a signed payment confirms itself instantly, so reaching this screen means
        // the payment did not go through, and waiting will not change that.
        Text(
            text = if (isJoining) {
                stringResource(R.string.payment_not_completed_joining)
            } else {
                stringResource(R.string.payment_not_completed_monthly)
            },
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (booking.programName.isNotEmpty()) {
            InfoRow(label = stringResource(R.string.batch), value = booking.programName)
        }

        if (booking.includesAdmissionFee) {
            InfoRow(
                label = stringResource(R.string.admission_fee),
                value = stringResource(R.string.admission_fee_included, rates.admissionFee)
            )
        }

        InfoRow(label = stringResource(R.string.payment_date), value = booking.paymentDate)
        InfoRow(
            label = stringResource(R.string.amount),
            value = stringResource(R.string.rupees, booking.totalAmount)
        )
        InfoRow(
            label = stringResource(R.string.status),
            value = stringResource(R.string.awaiting_payment)
        )

        // Without this the card is a dead end: it holds the whole screen, hides the
        // join and membership cards behind it, and sends people to another screen to
        // do the one thing it is about.
        Button(
            onClick = onPayClick,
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
                    stringResource(R.string.pay_amount, booking.totalAmount)
                },
                isBusy = isSubmitting
            )
        }
    }
}

@Composable
private fun JoinBatchCard(
    rates: KaraokeRates,
    user: User?,
    selectedBatch: KaraokeBatch?,
    onBatchSelected: (KaraokeBatch) -> Unit,
    isSubmitting: Boolean,
    errorMessage: String,
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // The admission fee is charged once in a member's lifetime. Someone who lapsed and
    // is rejoining has already paid it, so they owe the monthly fee only.
    val payingAdmission = user?.admissionFeePaid != true

    val joiningFee = rates.joiningTotal(includesAdmission = payingAdmission)

    OutlinedCard(modifier = modifier) {
        Text(
            text = stringResource(R.string.join_a_batch),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold
        )

        BatchDropdown(
            selectedBatch = selectedBatch,
            onBatchSelected = onBatchSelected,
            enabled = !isSubmitting,
            userGender = user?.gender.orEmpty()
        )

        selectedBatch?.let { batch ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(batch.daysRes),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Text(
                    text = batch.timing,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Text(
                    text = stringResource(R.string.limit_members, batch.limit),
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        Column(
            modifier = Modifier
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
                text = stringResource(R.string.payment_details),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 18.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold
            )

            // Itemised, because this one payment covers two different things and a
            // single 1500 with no breakdown reads as a surprise.
            if (payingAdmission) {
                AmountRow(
                    label = stringResource(R.string.admission_fee_one_time),
                    amount = rates.admissionFee
                )
            }

            AmountRow(
                label = stringResource(R.string.first_month),
                amount = rates.monthlyFee
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            AmountRow(
                label = stringResource(R.string.total_amount),
                amount = joiningFee,
                emphasised = true
            )

            Text(
                text = stringResource(
                    R.string.first_month_covered,
                    Pricing.GST_PERCENT,
                    Pricing.gstComponentOf(joiningFee),
                    rates.monthlyFee
                ),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }

        Button(
            onClick = onJoinClick,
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
                    stringResource(R.string.submitting)
                } else {
                    stringResource(R.string.submit_payment)
                },
                isBusy = isSubmitting
            )
        }
    }
}

@Composable
private fun MembershipStatusCard(
    rates: KaraokeRates,
    user: User,
    isSubmitting: Boolean,
    onRecordPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val batch = KaraokeBatches.byId(user.karaokeBatchId)
    val status = KaraokeMembershipRules.statusFor(user)
    val daysUntilDue = KaraokeMembershipRules.daysUntilDue(user.nextPaymentDueAt)

    OutlinedCard(modifier = modifier) {
        Text(
            text = batch?.nameRes?.let { stringResource(it) }
                ?: stringResource(R.string.karaoke_membership),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold
        )

        batch?.let {
            Text(
                text = stringResource(
                    R.string.days_and_timing,
                    stringResource(it.daysRes),
                    it.timing
                ),
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        InfoRow(label = stringResource(R.string.status), value = statusLabel(status))

        InfoRow(
            label = stringResource(R.string.admission_fee),
            value = if (user.admissionFeePaid) {
                stringResource(R.string.paid)
            } else {
                stringResource(R.string.not_paid)
            }
        )

        if (user.lastPaymentAt > 0L) {
            InfoRow(
                label = stringResource(R.string.last_payment),
                value = formatLocalDate(user.lastPaymentAt)
            )
        }

        if (user.nextPaymentDueAt > 0L) {
            InfoRow(
                label = stringResource(R.string.next_payment_due),
                value = formatLocalDate(user.nextPaymentDueAt)
            )

            InfoRow(
                label = if (daysUntilDue >= 0) {
                    stringResource(R.string.days_remaining)
                } else {
                    stringResource(R.string.days_overdue)
                },
                value = kotlin.math.abs(daysUntilDue).toString()
            )
        }

        if (status == MembershipStatus.PAYMENT_DUE || status == MembershipStatus.LAPSED) {
            Text(
                text = if (status == MembershipStatus.LAPSED) {
                    stringResource(R.string.membership_lapsed_detail)
                } else {
                    stringResource(
                        R.string.pay_within_grace,
                        KaraokeMembershipRules.GRACE_PERIOD_DAYS
                    )
                },
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }

        if (status != MembershipStatus.LAPSED) {
            AmountRow(
                label = stringResource(R.string.monthly_fee_incl_gst),
                amount = rates.monthlyFee,
                emphasised = true
            )

            Button(
                onClick = onRecordPayment,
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
                    stringResource(R.string.saving)
                } else {
                    stringResource(R.string.submit_monthly_payment)
                },
                    isBusy = isSubmitting
                )
            }
        }
    }
}

@Composable
private fun BatchDropdown(
    selectedBatch: KaraokeBatch?,
    onBatchSelected: (KaraokeBatch) -> Unit,
    enabled: Boolean,
    userGender: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.select_batch_required),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box {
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
                    .clickable(enabled = enabled) { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedBatch?.nameRes?.let { stringResource(it) }
                    ?: stringResource(R.string.choose_a_batch),
                    color = if (selectedBatch == null) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = stringResource(R.string.select_batch),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KaraokeBatches.all.forEach { batch ->
                    // A male user cannot join the ladies-only batch.
                    val selectable = !(batch.ladiesOnly && userGender == Gender.MALE)

                    DropdownMenuItem(
                        enabled = selectable,
                        text = {
                            Column {
                                Text(
                                    text = stringResource(batch.nameRes),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    text = stringResource(
                                        R.string.days_and_timing,
                                        stringResource(batch.daysRes),
                                        batch.timing
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                )
                            }
                        },
                        onClick = {
                            onBatchSelected(batch)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

/** Shared bordered container used by each state of this screen. */
@Composable
private fun OutlinedCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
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
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun StatusMessage(
    text: String,
    isError: Boolean = false
) {
    Text(
        text = text,
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.secondary
        },
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )
}

@Composable
private fun InfoRow(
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
private fun statusLabel(status: String): String = when (status) {
    MembershipStatus.ACTIVE -> stringResource(R.string.membership_status_active)
    MembershipStatus.PAYMENT_DUE ->
        stringResource(R.string.membership_status_payment_due)
    MembershipStatus.LAPSED -> stringResource(R.string.membership_status_lapsed)
    MembershipStatus.ADMISSION_DUE ->
        stringResource(R.string.membership_status_admission_due)
    else -> stringResource(R.string.membership_status_not_member)
}
