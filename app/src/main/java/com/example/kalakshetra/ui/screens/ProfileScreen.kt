package com.example.kalakshetra.ui.screens
import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.model.Booking
import com.example.kalakshetra.data.model.BookingStatus
import com.example.kalakshetra.data.model.BookingType
import com.example.kalakshetra.data.model.HallRentalPolicy
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.BookingRepository
import com.example.kalakshetra.data.repository.PaymentRepository
import com.example.kalakshetra.ui.payment.startPaymentFor
import com.example.kalakshetra.ui.components.ButtonLabel
import com.example.kalakshetra.ui.components.LoadingRow
import com.example.kalakshetra.ui.components.VerifyEmailCard
import com.google.firebase.firestore.FirebaseFirestore
import com.example.kalakshetra.data.repository.userMessage
import kotlinx.coroutines.launch
import com.example.kalakshetra.data.repository.AccountDeletionRepository
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable

data class ProfileUiState(
    val fullName: String = "User",
    val email: String = "",
    val phoneNumber: String = "",
    /**
     * Defaults to true so the prompt does not flash on screen before the profile has
     * loaded, and so accounts predating verification are not accused of anything.
     */
    val emailVerified: Boolean = true
)

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val bookingRepository = remember { BookingRepository() }
    val paymentRepository = remember { PaymentRepository() }

    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    val firestore = remember { FirebaseFirestore.getInstance() }

    var profile by remember { mutableStateOf(ProfileUiState()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    var bookings by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var isLoadingBookings by remember { mutableStateOf(true) }
    var bookingsError by remember { mutableStateOf("") }
    var payingBookingId by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val uid = authRepository.getCurrentUserId()

        if (uid == null) {
            isLoading = false
            errorMessage = "User not found"
            return@LaunchedEffect
        }

        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                profile = ProfileUiState(
                    fullName = document.getString("fullName") ?: "User",
                    email = document.getString("email") ?: "",
                    phoneNumber = document.getString("phoneNumber") ?: "",
                    emailVerified = document.getBoolean("emailVerified") ?: false
                )
                isLoading = false
            }
            .addOnFailureListener { exception ->
                errorMessage = exception.userMessage()
                isLoading = false
            }

        bookingRepository.getUserBookings(
            onSuccess = {
                bookings = it
                isLoadingBookings = false
            },
            onError = {
                bookingsError = it
                isLoadingBookings = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .padding(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Profile",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        when {
            isLoading -> {
                LoadingRow(text = "Loading profile...")
            }

            errorMessage.isNotEmpty() -> {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp
                )
            }

            else -> {
                ProfileHeaderCard(profile = profile)

                // The way back for anyone who closed the app during signup. They are
                // signed in but unverified, and the rules refuse their bookings, so
                // without this there is no route to finishing and no explanation of
                // why nothing works.
                val uid = authRepository.getCurrentUserId()

                if (!profile.emailVerified && uid != null && profile.email.isNotEmpty()) {
                    VerifyEmailCard(
                        userId = uid,
                        email = profile.email,
                        // Nothing has been sent by the time this is reached: whatever
                        // was sent at signup will long since have expired.
                        codeAlreadySent = false,
                        onVerified = {
                            profile = profile.copy(emailVerified = true)
                        }
                    )
                }

                ProfileInfoCard(profile = profile)

                BookingHistoryCard(
                    bookings = bookings,
                    isLoading = isLoadingBookings,
                    errorMessage = bookingsError,
                    payingBookingId = payingBookingId,
                    onPayClick = { booking ->
                        payingBookingId = booking.bookingId
                        bookingsError = ""

                        startPaymentFor(
                            scope = scope,
                            activity = activity,
                            paymentRepository = paymentRepository,
                            booking = booking,
                            onPaid = { paid ->
                                payingBookingId = ""
                                // Reflect the new status without a round trip.
                                bookings = bookings.map {
                                    if (it.bookingId == paid.bookingId) paid else it
                                }
                            },
                            onFailed = {
                                payingBookingId = ""
                                bookingsError = it
                            }
                        )
                    }
                )

                LogoutButton(
                    onLogout = onLogout
                )

                DeleteAccountSection(
                    // Signing out is what returns the app to the login screen; there
                    // is no account left to stay signed in to.
                    onDeleted = onLogout
                )
            }
        }
    }
}

@Composable
fun ProfileHeaderCard(
    profile: ProfileUiState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(profileCardGradient())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .background(
                        color = MaterialTheme.colorScheme.background,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = profile.fullName,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Kalakshetra Member",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ProfileInfoCard(
    profile: ProfileUiState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(profileCardGradient())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Account Details",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            ProfileInfoRow(
                icon = Icons.Default.Email,
                label = "Email",
                value = profile.email
            )

            ProfileInfoRow(
                icon = Icons.Default.Phone,
                label = "Phone",
                value = profile.phoneNumber
            )
        }
    }
}

@Composable
fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.padding(horizontal = 6.dp))

            Column {
                Text(
                    text = label,
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp
                )

                Text(
                    text = value.ifBlank { "Not available" },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Every event registration and studio booking this user has made, newest first.
 */
@Composable
fun BookingHistoryCard(
    bookings: List<Booking>,
    isLoading: Boolean,
    errorMessage: String,
    modifier: Modifier = Modifier,
    payingBookingId: String = "",
    onPayClick: ((Booking) -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(profileCardGradient())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.BookOnline,
                contentDescription = "Bookings",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )

            Text(
                text = "My Bookings",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            when {
                isLoading -> LoadingRow(text = "Loading your bookings...")

                errorMessage.isNotEmpty() -> Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp
                )

                bookings.isEmpty() -> Text(
                    text = "You have not registered for anything yet.",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp
                )

                else -> bookings.forEach { booking ->
                    BookingHistoryRow(
                        booking = booking,
                        isPaying = booking.bookingId == payingBookingId,
                        onPayClick = onPayClick
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingHistoryRow(
    booking: Booking,
    modifier: Modifier = Modifier,
    isPaying: Boolean = false,
    onPayClick: ((Booking) -> Unit)? = null
) {
    val isHallBooking = booking.bookingType == BookingType.HALL_RENTAL

    val isKaraokePayment = booking.bookingType == BookingType.KARAOKE_MEMBERSHIP ||
        booking.bookingType == BookingType.KARAOKE_MONTHLY

    val title = when (booking.bookingType) {
        BookingType.HALL_RENTAL -> "Studio Booking"
        BookingType.KARAOKE_MEMBERSHIP -> "Karaoke Membership"
        BookingType.KARAOKE_MONTHLY -> "Karaoke Monthly Fee"
        else -> booking.programName
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            StatusBadge(status = booking.status)
        }

        if (isKaraokePayment) {
            if (booking.programName.isNotEmpty()) {
                DetailLine(label = "Batch", value = booking.programName)
            }

            if (booking.includesAdmissionFee) {
                DetailLine(label = "Includes", value = "One-time admission fee")
            }
        } else if (isHallBooking) {
            if (booking.eventType.isNotEmpty()) {
                DetailLine(label = "Event type", value = booking.eventType)
            }

            if (booking.eventDate.isNotEmpty()) {
                DetailLine(label = "Event date", value = booking.eventDate)
            }

            DetailLine(
                label = "Duration",
                value = if (booking.fullDay) "Full day" else "${booking.hours} hr"
            )

            val addOns = buildList {
                if (booking.videoRecording) add("Video recording")
                if (booking.youtubeLive) add("YouTube Live")
                if (booking.facebookLive) add("Facebook Live")
            }

            if (addOns.isNotEmpty()) {
                DetailLine(label = "Add-ons", value = addOns.joinToString(", "))
            }
        } else {
            if (booking.selectedTimeSlot.isNotEmpty()) {
                DetailLine(label = "Slot", value = booking.selectedTimeSlot)
            }
        }

        if (booking.paymentDate.isNotEmpty()) {
            DetailLine(label = "Payment date", value = booking.paymentDate)
        }

        DetailLine(
            label = when {
                booking.status == BookingStatus.CONFIRMED -> "Total paid"
                booking.status == BookingStatus.REQUESTED -> "Amount payable"
                else -> "Amount due"
            },
            value = "₹${booking.totalAmount}"
        )

        // A pending booking is one whose payment never completed. Without this the seat
        // is held but unpayable: the duplicate check blocks registering again.
        //
        // A hall rental is never payable here while it is only requested: the owner has
        // not yet said the date is free. It becomes payable only once approved, and
        // only if hall rentals are set to collect payment in the app at all.
        if (onPayClick != null && HallRentalPolicy.isPayableInApp(booking)) {
            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { onPayClick(booking) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isPaying,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                ButtonLabel(
                    text = if (isPaying) "Opening payment..." else "Pay Now",
                    isBusy = isPaying,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun DetailLine(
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
            fontSize = 13.sp
        )

        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun StatusBadge(status: String) {
    Text(
        text = BookingStatus.labelOf(status),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/**
 * Account deletion, as Google Play requires of any app people can sign up to.
 *
 * Two steps on purpose. The first tap only opens the confirmation, and the
 * confirmation asks for the password: partly because Firebase refuses to remove an
 * account on a stale login, and partly because this is the one action in the app that
 * cannot be undone, so it should not be reachable by a single mistaken tap.
 */
@Composable
private fun DeleteAccountSection(
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val deletionRepository = remember { AccountDeletionRepository() }
    val scope = rememberCoroutineScope()

    var isConfirming by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isDeleting by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isConfirming) {
            Text(
                text = "Delete account",
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isConfirming = true }
                    .padding(8.dp)
            )

            return@Column
        }

        Text(
            text = "Delete your account?",
            color = MaterialTheme.colorScheme.error,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "This removes your profile, your bookings and your karaoke " +
                "membership, and gives back any seat you were holding. It cannot be " +
                "undone. Records of payments already made are kept for tax purposes.",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 13.sp
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                message = ""
            },
            label = { Text("Confirm your password") },
            singleLine = true,
            enabled = !isDeleting,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.error,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.primary,
                unfocusedTextColor = MaterialTheme.colorScheme.primary,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.error,
                unfocusedLabelColor = MaterialTheme.colorScheme.secondary
            )
        )

        if (message.isNotEmpty()) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    isConfirming = false
                    password = ""
                    message = ""
                },
                modifier = Modifier.weight(1f),
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "Keep it", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (password.isBlank()) {
                        message = "Please enter your password"
                        return@Button
                    }

                    isDeleting = true
                    message = ""

                    // Password first, so a wrong one fails before anything has been
                    // removed rather than halfway through.
                    authRepository.reauthenticate(
                        password = password,
                        onSuccess = {
                            scope.launch {
                                try {
                                    deletionRepository.deleteEverything()

                                    // Only once the records are gone. The other order
                                    // would strand anyone whose connection dropped
                                    // with no way to sign in and a profile still here.
                                    authRepository.deleteSignIn(
                                        onSuccess = {
                                            isDeleting = false
                                            onDeleted()
                                        },
                                        onError = {
                                            isDeleting = false
                                            message = it
                                        }
                                    )
                                } catch (exception: Exception) {
                                    isDeleting = false
                                    message = exception.userMessage()
                                }
                            }
                        },
                        onError = {
                            isDeleting = false
                            message = it
                        }
                    )
                },
                modifier = Modifier.weight(1f),
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                ButtonLabel(
                    text = if (isDeleting) "Deleting..." else "Delete",
                    isBusy = isDeleting,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun LogoutButton(
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onLogout,
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Logout,
            contentDescription = "Logout",
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.padding(horizontal = 4.dp))

        Text(
            text = "Log Out",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun profileCardGradient(): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.background
        )
    )
}