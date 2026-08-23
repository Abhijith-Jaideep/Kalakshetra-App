package com.example.kalakshetra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kalakshetra.data.repository.OtpRepository
import kotlinx.coroutines.launch
import com.example.kalakshetra.data.repository.userMessage

/**
 * Sends and checks the email verification code.
 *
 * Shared by signup and the profile, because an account can be left unverified in two
 * quite different ways: someone can close the app on the signup screen, or simply
 * never finish. Both leave a signed-in account that the security rules will refuse to
 * let book anything, so both need the same way out.
 *
 * @param codeAlreadySent true straight after signup, where a code went out as part of
 *   creating the account, and false when the card is offered later and nothing has
 *   been sent yet.
 */
@Composable
fun VerifyEmailCard(
    userId: String,
    email: String,
    codeAlreadySent: Boolean,
    onVerified: () -> Unit,
    modifier: Modifier = Modifier
) {
    val otpRepository = remember { OtpRepository() }
    val scope = rememberCoroutineScope()

    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(codeAlreadySent) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp)
            )
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (sent) "Check your email" else "Verify your email",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (sent) {
                "We sent a 6-digit code to $email. Enter it below."
            } else {
                "Your email is not verified yet, so bookings will be refused. " +
                    "Send a code to $email to finish setting up your account."
            },
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 14.sp
        )

        if (sent) {
            OutlinedTextField(
                value = code,
                onValueChange = {
                    // Digits only and never longer than a code, so the field cannot
                    // hold something that could not possibly be one.
                    code = it.filter(Char::isDigit).take(CODE_LENGTH)
                    message = ""
                },
                label = { Text("6-digit code") },
                singleLine = true,
                enabled = !isBusy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword
                ),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedTextColor = MaterialTheme.colorScheme.primary,
                    unfocusedTextColor = MaterialTheme.colorScheme.primary,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.secondary
                )
            )
        }

        if (message.isNotEmpty()) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp
            )
        }

        Button(
            onClick = {
                if (!sent) {
                    isBusy = true
                    message = ""

                    scope.launch {
                        try {
                            otpRepository.sendCode(userId)
                            sent = true
                        } catch (exception: Exception) {
                            message = exception.userMessage()
                        }

                        isBusy = false
                    }

                    return@Button
                }

                if (code.length < CODE_LENGTH) {
                    message = "Please enter all 6 digits"
                    return@Button
                }

                isBusy = true
                message = ""

                scope.launch {
                    try {
                        otpRepository.verifyCode(userId, code)
                        isBusy = false
                        onVerified()
                    } catch (exception: Exception) {
                        message = exception.userMessage()
                        // Cleared so a wrong code is not resubmitted by a second tap.
                        code = ""
                        isBusy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            ButtonLabel(
                text = when {
                    isBusy && sent -> "Checking..."
                    isBusy -> "Sending..."
                    sent -> "Verify"
                    else -> "Send code"
                },
                isBusy = isBusy
            )
        }

        if (sent) {
            Text(
                text = "Didn't get it? Send another code",
                color = MaterialTheme.colorScheme.secondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isBusy) {
                        isBusy = true
                        message = ""

                        scope.launch {
                            try {
                                otpRepository.sendCode(userId)
                                message = "A new code is on its way."
                            } catch (exception: Exception) {
                                message = exception.message
                                    ?: "Could not send another code"
                            }

                            isBusy = false
                        }
                    }
            )
        }
    }
}

private const val CODE_LENGTH = 6
