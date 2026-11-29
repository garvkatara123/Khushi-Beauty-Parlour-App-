package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.KhushiButton
import com.example.ui.components.KhushiOutlinedButton
import com.example.ui.components.KhushiTextField
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import kotlinx.coroutines.delay

@Composable
fun CustomerLoginScreen(
    isDemoMode: Boolean,
    onLoginSuccess: () -> Unit,
    onNavigateToSignup: () -> Unit,
    onNavigateBack: () -> Unit,
    onConfigureBackend: () -> Unit = {},
    onBrowseAsGuest: () -> Unit = {},
    onPerformLogin: (String, String, (Boolean, String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("login_back_button")
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Customer Login",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, Color(0xFFFF2A5F)),
            modifier = Modifier.size(80.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.khushi_logo),
                contentDescription = "Khushi Beauty Parlour Logo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Welcome Back to Khushi",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E1A1D)
        )

        Text(
            text = "Sign in with your phone number to manage appointments & offers",
            fontSize = 13.sp,
            color = Color(0xFF5E5659)
        )

        Spacer(modifier = Modifier.height(20.dp))

        KhushiTextField(
            value = phoneNumber,
            onValueChange = {
                phoneNumber = it
                errorMessage = null
            },
            label = "Phone Number",
            placeholder = "Enter 10-digit mobile number",
            leadingIcon = Icons.Default.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            testTag = "login_phone_input"
        )

        Spacer(modifier = Modifier.height(14.dp))

        KhushiTextField(
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            label = "Password",
            placeholder = "Enter your password",
            leadingIcon = Icons.Default.Lock,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password visibility"
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            testTag = "login_password_input"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { showForgotPasswordDialog = true }) {
                Text(
                    text = "Forgot Password?",
                    fontSize = 12.sp,
                    color = RosePrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            CircularProgressIndicator(color = RosePrimary)
        } else {
            KhushiButton(
                text = "Sign In",
                onClick = {
                    if (phoneNumber.isBlank() || password.isBlank()) {
                        errorMessage = "Please enter your phone number and password."
                        return@KhushiButton
                    }
                    isLoading = true
                    onPerformLogin(phoneNumber, password) { success, error ->
                        isLoading = false
                        if (success) {
                            onLoginSuccess()
                        } else {
                            errorMessage = error ?: "Login failed. Check your credentials."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "submit_login_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            KhushiOutlinedButton(
                text = "Browse as Guest",
                onClick = onBrowseAsGuest,
                modifier = Modifier.fillMaxWidth(),
                testTag = "browse_as_guest_button"
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Don't have an account?",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onNavigateToSignup) {
                Text(
                    text = "Sign Up Now",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RosePrimary
                )
            }
        }
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(onDismiss = { showForgotPasswordDialog = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerSignupScreen(
    isDemoMode: Boolean,
    onSignupSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateBack: () -> Unit,
    onPerformSignup: (String, String, String, String, String, String, String, (Boolean, String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Female") }
    var dob by remember { mutableStateOf("1998-05-14") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showOtpDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("signup_back_button")
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Create Customer Account",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        KhushiTextField(
            value = fullName,
            onValueChange = { fullName = it; errorMessage = null },
            label = "Full Name",
            placeholder = "e.g. Khushi Patel",
            leadingIcon = Icons.Default.Person,
            testTag = "signup_name_input"
        )

        Spacer(modifier = Modifier.height(12.dp))

        KhushiTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = "Email Address",
            placeholder = "e.g. khushi@example.com",
            leadingIcon = Icons.Default.Email,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            testTag = "signup_email_input"
        )

        Spacer(modifier = Modifier.height(12.dp))

        KhushiTextField(
            value = phone,
            onValueChange = { phone = it; errorMessage = null },
            label = "Phone Number",
            placeholder = "10-digit mobile number",
            leadingIcon = Icons.Default.Phone,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            testTag = "signup_phone_input"
        )

        Spacer(modifier = Modifier.height(12.dp))

        KhushiTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            label = "Create Password",
            placeholder = "Minimum 6 characters",
            leadingIcon = Icons.Default.Lock,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            testTag = "signup_password_input"
        )

        Spacer(modifier = Modifier.height(12.dp))

        KhushiTextField(
            value = address,
            onValueChange = { address = it },
            label = "Address (Optional)",
            placeholder = "Area, City",
            leadingIcon = Icons.Default.Home,
            testTag = "signup_address_input"
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Gender:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            listOf("Female", "Male", "Other").forEach { g ->
                FilterChip(
                    selected = gender == g,
                    onClick = { gender = g },
                    label = { Text(g, fontSize = 12.sp, maxLines = 1) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        KhushiTextField(
            value = dob,
            onValueChange = { dob = it },
            label = "Date of Birth",
            placeholder = "YYYY-MM-DD",
            leadingIcon = Icons.Default.CalendarMonth,
            testTag = "signup_dob_input"
        )

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isLoading) {
            CircularProgressIndicator(color = RosePrimary)
        } else {
            KhushiButton(
                text = "Continue to OTP Verification",
                onClick = {
                    if (fullName.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank()) {
                        errorMessage = "Please fill in all required fields."
                        return@KhushiButton
                    }
                    if (!email.contains("@")) {
                        errorMessage = "Please provide a valid email address."
                        return@KhushiButton
                    }
                    if (password.length < 6) {
                        errorMessage = "Password must be at least 6 characters long."
                        return@KhushiButton
                    }
                    showOtpDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "signup_proceed_otp_button"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Already have an account?", fontSize = 13.sp)
            TextButton(onClick = onNavigateToLogin) {
                Text(
                    text = "Sign In",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = RosePrimary
                )
            }
        }
    }

    if (showOtpDialog) {
        OtpVerificationModal(
            phone = phone,
            onVerify = {
                showOtpDialog = false
                isLoading = true
                onPerformSignup(fullName, email, phone, password, address, gender, dob) { success, err ->
                    isLoading = false
                    if (success) {
                        onSignupSuccess()
                    } else {
                        errorMessage = err ?: "Signup failed. Please try again."
                    }
                }
            },
            onDismiss = { showOtpDialog = false }
        )
    }
}

@Composable
fun OtpVerificationModal(
    phone: String,
    onVerify: () -> Unit,
    onDismiss: () -> Unit
) {
    var otpCode by remember { mutableStateOf("") }
    var countdown by remember { mutableIntStateOf(30) }
    var isVerifying by remember { mutableStateOf(false) }
    var otpError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000)
            countdown--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "OTP Verification",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "A 4-digit verification code was sent to $phone",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(14.dp))
                KhushiTextField(
                    value = otpCode,
                    onValueChange = {
                        if (it.length <= 4) {
                            otpCode = it
                            otpError = null
                        }
                    },
                    label = "4-Digit OTP",
                    placeholder = "Enter 4-digit OTP",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    testTag = "otp_input_field"
                )
                if (otpError != null) {
                    Text(
                        text = otpError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (countdown > 0) {
                    Text(
                        text = "Resend OTP in ${countdown}s",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                } else {
                    TextButton(onClick = { countdown = 30 }) {
                        Text("Resend OTP", color = RosePrimary, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (otpCode.length < 4) {
                        otpError = "Please enter the 4-digit OTP code."
                        return@Button
                    }
                    onVerify()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier.testTag("verify_otp_button")
            ) {
                Text("Verify & Activate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ForgotPasswordDialog(onDismiss: () -> Unit) {
    var emailOrPhone by remember { mutableStateOf("") }
    var isSubmitted by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
        text = {
            if (!isSubmitted) {
                Column {
                    Text("Enter your registered email or phone number to receive a secure password reset link.")
                    Spacer(modifier = Modifier.height(12.dp))
                    KhushiTextField(
                        value = emailOrPhone,
                        onValueChange = { emailOrPhone = it },
                        label = "Email / Phone"
                    )
                }
            } else {
                Text("Password reset instructions have been dispatched to your contact.")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isSubmitted) isSubmitted = true else onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
            ) {
                Text(if (!isSubmitted) "Send Link" else "Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
