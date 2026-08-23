package com.example.kalakshetra.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.EmailAddress
import com.example.kalakshetra.data.model.Gender
import com.example.kalakshetra.data.model.PhoneNumber
import com.example.kalakshetra.data.repository.AuthRepository
import com.example.kalakshetra.data.repository.OtpRepository
import com.example.kalakshetra.ui.components.VerifyEmailCard
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authRepository = remember { AuthRepository() }
    val otpRepository = remember { OtpRepository() }
    val scope = rememberCoroutineScope()

    // Set once an account exists but has not yet had its code typed back. While it is
    // set the screen shows the code entry instead of the form.
    var pendingUserId by remember { mutableStateOf<String?>(null) }

    var isSignupMode by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var infoMessage by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .border(
                        width = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = stringResource(R.string.logo_content_description),
                    modifier = Modifier.size(120.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.app_title),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Text(
            text = "Events Hub",
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 20.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

        val awaitingCode = pendingUserId

        if (awaitingCode != null) {
            VerifyEmailCard(
                userId = awaitingCode,
                email = EmailAddress.normalise(email),
                // Signing up sends one as part of creating the account.
                codeAlreadySent = true,
                onVerified = onAuthSuccess
            )

            return@Column
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(20.dp)
                ),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(authCardGradient())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (isSignupMode) "Create Account" else "Login",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (isSignupMode) {
                        "Sign up to book programs and manage your requests."
                    } else {
                        "Login to continue booking Kalakshetra programs."
                    },
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (isSignupMode) {
                    AuthTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorMessage = ""
                        },
                        label = "Full Name"
                    )

                    AuthTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            errorMessage = ""
                        },
                        label = "Phone Number",
                        keyboardType = KeyboardType.Phone
                    )

                    GenderPicker(
                        selectedGender = gender,
                        onGenderSelected = {
                            gender = it
                            errorMessage = ""
                        },
                        enabled = !isLoading
                    )
                }

                AuthTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = ""
                    },
                    label = "Email",
                    keyboardType = KeyboardType.Email
                )

                AuthTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = ""
                    },
                    label = "Password",
                    isPassword = true
                )

                if (isSignupMode) {
                    AuthTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = ""
                        },
                        label = "Confirm Password",
                        isPassword = true
                    )
                } else {
                    Text(
                        text = "Forgot password?",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLoading) {
                                errorMessage = ""
                                infoMessage = ""

                                // Checked here so the reset email cannot be sent to a
                                // typo, which would look to the person like it worked.
                                val problem = EmailAddress.errorFor(email)

                                if (problem != null) {
                                    errorMessage = problem
                                    return@clickable
                                }

                                isLoading = true

                                authRepository.sendPasswordReset(
                                    email = EmailAddress.normalise(email),
                                    onSuccess = {
                                        isLoading = false
                                        infoMessage = "If that email has an account, " +
                                            "a reset link is on its way."
                                    },
                                    onError = {
                                        isLoading = false
                                        errorMessage = it
                                    }
                                )
                            }
                    )
                }

                if (infoMessage.isNotEmpty()) {
                    Text(
                        text = infoMessage,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                }

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        if (isSignupMode) {
                            if (
                                fullName.isBlank() ||
                                phoneNumber.isBlank() ||
                                email.isBlank() ||
                                password.isBlank()
                            ) {
                                errorMessage = "Please fill all fields"
                                return@Button
                            }

                            // Checked here rather than only at booking time: a wrong
                            // address means the verification code goes nowhere, and a
                            // wrong number means nobody can be reached about a booking.
                            EmailAddress.errorFor(email)?.let {
                                errorMessage = it
                                return@Button
                            }

                            PhoneNumber.errorFor(phoneNumber)?.let {
                                errorMessage = it
                                return@Button
                            }

                            if (gender.isBlank()) {
                                errorMessage = "Please select your gender"
                                return@Button
                            }

                            if (password != confirmPassword) {
                                errorMessage = "The passwords do not match"
                                return@Button
                            }
                        } else {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = "Please enter email and password"
                                return@Button
                            }
                        }

                        if (password.length < 6) {
                            errorMessage = "Password must be at least 6 characters"
                            return@Button
                        }

                        isLoading = true

                        if (isSignupMode) {
                            authRepository.signup(
                                fullName = fullName,
                                // Stored as the bare ten digits, so every number in
                                // Firestore looks the same however it was typed.
                                phoneNumber = PhoneNumber.normalise(phoneNumber),
                                email = EmailAddress.normalise(email),
                                password = password,
                                gender = gender,
                                onSuccess = { uid ->
                                    // The account exists but is unverified, and the
                                    // rules will refuse its bookings until a code has
                                    // been typed back.
                                    pendingUserId = uid

                                    scope.launch {
                                        try {
                                            otpRepository.sendCode(uid)
                                            isLoading = false
                                        } catch (exception: Exception) {
                                            isLoading = false
                                            errorMessage = exception.message
                                                ?: "Could not send the code"
                                        }
                                    }
                                },
                                onError = {
                                    isLoading = false
                                    errorMessage = it
                                }
                            )
                        } else {
                            authRepository.login(
                                email = EmailAddress.normalise(email),
                                password = password,
                                onSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onError = {
                                    isLoading = false
                                    errorMessage = it
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = when {
                            isLoading -> "Please wait..."
                            isSignupMode -> "Sign Up"
                            else -> "Login"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (isSignupMode) {
                        "Already have an account? Login"
                    } else {
                        "New user? Create an account"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            isSignupMode = !isSignupMode
                            errorMessage = ""
                            infoMessage = ""

                            // Both password fields are cleared on the way across.
                            // Carrying one over means somebody who mistyped their
                            // password on login finds the mistake pre-filled as the
                            // password for the account they are about to create, and
                            // they cannot see it to check. The email is kept: it is
                            // visible, and retyping it is the annoying part.
                            password = ""
                            confirmPassword = ""
                        },
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Collected at signup because two rules depend on it: the Pink Batch is ladies only,
 * and Ganamela has a 6 male / 4 female split. Without it those limits cannot be applied.
 */
@Composable
private fun GenderPicker(
    selectedGender: String,
    onGenderSelected: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Gender",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Gender.MALE to "Male", Gender.FEMALE to "Female").forEach { (value, label) ->
                val selected = selectedGender == value

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = enabled) { onGenderSelected(value) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    Spacer(modifier = Modifier.padding(horizontal = 5.dp))

                    Text(
                        text = label,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(text = label)
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        // Masking the text is not enough on its own: without telling the IME this is a
        // password, the keyboard still offers suggestions and autocorrect, and what is
        // typed can appear in the suggestion strip.
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            autoCorrectEnabled = if (isPassword) false else null
        ),
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input.VisualTransformation.None
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.primary,
            unfocusedTextColor = MaterialTheme.colorScheme.primary,
            focusedBorderColor = MaterialTheme.colorScheme.outline,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.secondary,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun authCardGradient(): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.background
        )
    )
}
