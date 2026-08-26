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
import androidx.compose.ui.platform.LocalContext

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val authRepository = remember { AuthRepository() }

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
            lineHeight = 53.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.events_hub),
            color = MaterialTheme.colorScheme.secondary,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(36.dp))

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
                    text = if (isSignupMode) {
                        stringResource(R.string.create_account)
                    } else {
                        stringResource(R.string.login)
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 26.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (isSignupMode) {
                        stringResource(R.string.signup_subtitle)
                    } else {
                        stringResource(R.string.login_subtitle)
                    },
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (isSignupMode) {
                    AuthTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorMessage = ""
                        },
                        label = stringResource(R.string.full_name)
                    )

                    AuthTextField(
                        value = phoneNumber,
                        onValueChange = {
                            phoneNumber = it
                            errorMessage = ""
                        },
                        label = stringResource(R.string.phone_number_label),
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
                    label = stringResource(R.string.email),
                    keyboardType = KeyboardType.Email
                )

                AuthTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = ""
                    },
                    label = stringResource(R.string.password),
                    isPassword = true
                )

                if (isSignupMode) {
                    AuthTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = ""
                        },
                        label = stringResource(R.string.confirm_password),
                        isPassword = true
                    )
                } else {
                    Text(
                        text = stringResource(R.string.forgot_password),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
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
                                    errorMessage = context.getString(problem)
                                    return@clickable
                                }

                                isLoading = true

                                authRepository.sendPasswordReset(
                                    email = EmailAddress.normalise(email),
                                    onSuccess = {
                                        isLoading = false
                                        infoMessage =
                                            context.getString(R.string.reset_link_sent)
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
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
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
                                errorMessage = context.getString(R.string.error_fill_all_fields)
                                return@Button
                            }

                            // Checked here rather than only at booking time: a wrong
                            // address means the verification code goes nowhere, and a
                            // wrong number means nobody can be reached about a booking.
                            EmailAddress.errorFor(email)?.let {
                                errorMessage = context.getString(it)
                                return@Button
                            }

                            PhoneNumber.errorFor(phoneNumber)?.let {
                                errorMessage = context.getString(it)
                                return@Button
                            }

                            if (gender.isBlank()) {
                                errorMessage = context.getString(R.string.error_select_gender)
                                return@Button
                            }

                            if (password != confirmPassword) {
                                errorMessage = context.getString(R.string.error_passwords_differ)
                                return@Button
                            }
                        } else {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = context.getString(R.string.error_enter_email_password)
                                return@Button
                            }
                        }

                        if (password.length < 6) {
                            errorMessage = context.getString(R.string.error_password_short)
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
                                onSuccess = {
                                    // Straight in. Signup no longer sends a code and
                                    // nothing checks the address, so there is nothing
                                    // to wait for between creating the account and
                                    // using it.
                                    isLoading = false
                                    onAuthSuccess()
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
                            isLoading -> stringResource(R.string.please_wait)
                            isSignupMode -> stringResource(R.string.sign_up)
                            else -> stringResource(R.string.login)
                        },
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (isSignupMode) {
                        stringResource(R.string.already_have_an_account)
                    } else {
                        stringResource(R.string.new_user_create_account)
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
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
            text = stringResource(R.string.gender),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Gender.MALE to stringResource(R.string.male),
                Gender.FEMALE to stringResource(R.string.female)
            ).forEach { (value, label) ->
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
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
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
