package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.findActivity
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.sendPhoneOtpCode
import com.example.data.firebase.verifyPhoneOtpCode
import com.example.domain.model.UserRole
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldSecondary
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.ParlourViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * [1. Login] — Phone OTP Login Screen for Khushi Beauty Parlour.
 * Leads directly into [2. OTP Verify] (or Google Sign-In / Staff-Admin-SuperAdmin Portal).
 */
@Composable
fun CustomerOtpLoginScreen(
    viewModel: ParlourViewModel,
    onOtpSent: () -> Unit,
    onGoogleLoginComplete: (isFirstTime: Boolean) -> Unit,
    onPortalAuthenticated: (UserRole) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var phoneInput by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPortalDialog by remember { mutableStateOf(false) }

    val isBusy = isSendingOtp || isGoogleSigningIn

    LuxurySalonBackground(
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            // Parlour Logo Emblem
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(2.dp, RosePrimary.copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(88.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.khushi_logo),
                    contentDescription = "Khushi Beauty Parlour Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Khushi Beauty Parlour",
                fontFamily = FontFamily.Serif,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Salon Booking & Beauty Care",
                fontSize = 13.5.sp,
                color = RosePrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Login Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF3DCE2)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Login with Mobile Number",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Apna 10-digit mobile number daalo, hum aapko OTP bhejenge.",
                        fontSize = 13.sp,
                        color = Color(0xFF6B6366),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { raw ->
                            phoneInput = raw.filter { it.isDigit() }.take(10)
                            errorMessage = null
                        },
                        label = { Text("10-Digit Mobile Number", fontSize = 12.5.sp) },
                        placeholder = { Text("9876543210", fontSize = 14.sp) },
                        prefix = {
                            Text(
                                text = "+91 ",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D),
                                fontSize = 15.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = Color(0xFFD9CCD0),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_phone_input")
                    )

                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFEBEE),
                            border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = Color(0xFFC62828),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isBusy) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = RosePrimary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isSendingOtp) "Sending OTP..." else "Signing in with Google...",
                                fontSize = 13.sp,
                                color = Color(0xFF6B6366)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                errorMessage = null
                                val digits = phoneInput.filter { it.isDigit() }
                                if (digits.length != 10) {
                                    errorMessage = "Please enter a valid 10-digit mobile number."
                                    return@Button
                                }
                                val activity = context.findActivity()
                                if (activity == null) {
                                    errorMessage = "Unable to start OTP verification on this screen."
                                    return@Button
                                }
                                isSendingOtp = true
                                sendPhoneOtpCode(
                                    activity = activity,
                                    rawPhoneNumber = digits,
                                    onCodeSent = { vId, _ ->
                                        isSendingOtp = false
                                        viewModel.setPendingOtpSession(digits, vId, fallbackOtpCode = null)
                                        onOtpSent()
                                    },
                                    onAutoVerified = { _ ->
                                        isSendingOtp = false
                                        val isCompleteReturning = viewModel.hasCompleteCustomerProfileForPhone(digits)
                                        if (isCompleteReturning) {
                                            viewModel.loginVerifiedPhoneCustomer(digits)
                                            if (credentialManager != null) {
                                                attemptAutoSignIn(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {},
                                                    onUnauthenticated = {},
                                                    scope = coroutineScope
                                                )
                                            }
                                            onGoogleLoginComplete(false)
                                        } else {
                                            viewModel.setPendingOtpSession(digits, "", null)
                                            onGoogleLoginComplete(true)
                                        }
                                    },
                                    onError = { msg ->
                                        isSendingOtp = false
                                        errorMessage = msg
                                    },
                                    scope = coroutineScope,
                                    onFallbackOtpReady = { localVId, generatedOtp ->
                                        isSendingOtp = false
                                        viewModel.setPendingOtpSession(digits, localVId, fallbackOtpCode = generatedOtp)
                                        onOtpSent()
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RosePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("login_send_otp_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Send OTP",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFECE1E5))
                            Text(
                                text = " OR ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8C8084),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFECE1E5))
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                if (credentialManager == null) {
                                    errorMessage = "Google Sign-In is unavailable on this device. Please use Mobile OTP."
                                    return@OutlinedButton
                                }
                                isGoogleSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        coroutineScope.launch {
                                            // Allow attachFirestore a brief moment to merge existing cloud profile
                                            delay(350)
                                            isGoogleSigningIn = false
                                            val isComplete = viewModel.isCurrentCustomerProfileComplete()
                                            onGoogleLoginComplete(!isComplete)
                                        }
                                    },
                                    onAuthError = { msg ->
                                        isGoogleSigningIn = false
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = {
                                        isGoogleSigningIn = false
                                    },
                                    scope = coroutineScope
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, RosePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("login_google_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = RoseContainer,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "G",
                                        color = RosePrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Continue with Google (Live Sync)",
                                color = RosePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Discreet Role Switch for Staff, Admin (Mummy), Super Admin
            TextButton(
                onClick = { showPortalDialog = true },
                modifier = Modifier.testTag("login_portal_access_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color(0xFF7A6D72),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Staff / Admin / Super Admin Login",
                    color = Color(0xFF6B6366),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        }
    }

    if (showPortalDialog) {
        PortalRoleLoginDialog(
            viewModel = viewModel,
            onDismiss = { showPortalDialog = false },
            onPortalAuthenticated = { role ->
                showPortalDialog = false
                onPortalAuthenticated(role)
            }
        )
    }
}

/**
 * [2. OTP Verify] — Verifies 6-digit OTP and branches:
 * - First-time customer (pehli baar = Haan) -> [3. Naam daalo]
 * - Returning customer (pehli baar = Nahi) -> [4. HOME]
 */
@Composable
fun OtpVerifyScreen(
    viewModel: ParlourViewModel,
    onFirstTimeUser: () -> Unit,
    onReturningUser: () -> Unit,
    onChangeNumber: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val phone by viewModel.pendingLoginPhone.collectAsState()
    val verificationId by viewModel.pendingOtpVerificationId.collectAsState()
    val fallbackOtpCode by viewModel.pendingFallbackOtpCode.collectAsState()

    var otpInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }

    LuxurySalonBackground(
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onChangeNumber,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("otp_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Change Number",
                        tint = Color(0xFF1E1A1D)
                    )
                }
                Text(
                    text = "OTP Verification",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF3DCE2)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RoseContainer,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Sms,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Enter 6-Digit OTP",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "OTP sent to +91 $phone",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5A5255)
                    )

                    if (!fallbackOtpCode.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Your Verification OTP: $fallbackOtpCode",
                                    color = Color(0xFF1B5E20),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    if (!infoBanner.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = infoBanner.orEmpty(),
                            color = Color(0xFF2E7D32),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { raw ->
                            otpInput = raw.filter { it.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = { Text("6-Digit OTP Code") },
                        placeholder = { Text("• • • • • •") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = Color(0xFFD9CCD0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_verify_input")
                    )

                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFEBEE),
                            border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = Color(0xFFC62828),
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (isVerifying || isResending) {
                        CircularProgressIndicator(
                            color = RosePrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Button(
                            onClick = {
                                errorMessage = null
                                isVerifying = true
                                verifyPhoneOtpCode(
                                    verificationId = verificationId,
                                    smsCode = otpInput,
                                    scope = coroutineScope,
                                    onSuccess = { _ ->
                                        isVerifying = false
                                        viewModel.clearPendingOtpSession()
                                        val isCompleteReturning = viewModel.hasCompleteCustomerProfileForPhone(phone)
                                        if (isCompleteReturning) {
                                            viewModel.loginVerifiedPhoneCustomer(phone)
                                            if (credentialManager != null) {
                                                attemptAutoSignIn(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    onAuthSuccess = {},
                                                    onUnauthenticated = {},
                                                    scope = coroutineScope
                                                )
                                            }
                                            onReturningUser()
                                        } else {
                                            onFirstTimeUser()
                                        }
                                    },
                                    onError = { msg ->
                                        isVerifying = false
                                        errorMessage = msg
                                    }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RosePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("otp_verify_submit_button")
                        ) {
                            Text(
                                text = "Verify OTP",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    val activity = context.findActivity() ?: return@TextButton
                                    isResending = true
                                    errorMessage = null
                                    sendPhoneOtpCode(
                                        activity = activity,
                                        rawPhoneNumber = phone,
                                        resendToken = resendToken,
                                        onCodeSent = { vId, token ->
                                            isResending = false
                                            resendToken = token
                                            viewModel.setPendingOtpSession(phone, vId, null)
                                            infoBanner = "New OTP sent to +91 $phone"
                                        },
                                        onAutoVerified = { _ ->
                                            isResending = false
                                            val isCompleteReturning = viewModel.hasCompleteCustomerProfileForPhone(phone)
                                            if (isCompleteReturning) {
                                                viewModel.loginVerifiedPhoneCustomer(phone)
                                                if (credentialManager != null) {
                                                    attemptAutoSignIn(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        onAuthSuccess = {},
                                                        onUnauthenticated = {},
                                                        scope = coroutineScope
                                                    )
                                                }
                                                onReturningUser()
                                            } else {
                                                onFirstTimeUser()
                                            }
                                        },
                                        onError = { msg ->
                                            isResending = false
                                            errorMessage = msg
                                        },
                                        scope = coroutineScope,
                                        onFallbackOtpReady = { localVId, generatedOtp ->
                                            isResending = false
                                            viewModel.setPendingOtpSession(phone, localVId, generatedOtp)
                                            infoBanner = "New OTP generated!"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("otp_resend_button")
                            ) {
                                Text(
                                    text = "Resend OTP",
                                    color = RosePrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            TextButton(
                                onClick = onChangeNumber,
                                modifier = Modifier.testTag("otp_change_number_button")
                            ) {
                                Text(
                                    text = "Change Number",
                                    color = Color(0xFF6B6366),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * [3. Complete Your Profile] — Shown for first-time customers or returning accounts missing
 * compulsory Name, 10-Digit Mobile Number, or Email.
 * Saves all 3 fields durably and activates Live Cloud Sync automatically so users don't
 * have to reconnect repeatedly.
 */
@Composable
fun EnterNameScreen(
    viewModel: ParlourViewModel,
    onNameSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val pendingPhone by viewModel.pendingLoginPhone.collectAsState()
    val currentCustomer by viewModel.currentCustomer.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()

    val initialName = remember {
        currentCustomer?.fullName
            ?.takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) && !it.equals("Khushi Customer", ignoreCase = true) }
            ?: runCatching { Firebase.auth.currentUser?.displayName }.getOrNull().orEmpty()
    }
    val initialPhone = remember {
        pendingPhone.ifBlank { currentCustomer?.phone.orEmpty() }
            .filter { it.isDigit() }
            .takeLast(10)
    }
    val initialEmail = remember {
        currentCustomer?.email?.takeIf { viewModel.isValidCustomerEmail(it) }
            ?: cloudEmail?.takeIf { viewModel.isValidCustomerEmail(it) }
            ?: runCatching { Firebase.auth.currentUser?.email }.getOrNull()?.takeIf { viewModel.isValidCustomerEmail(it) }
            ?: ""
    }

    var fullNameInput by remember { mutableStateOf(initialName) }
    var phoneInput by remember { mutableStateOf(initialPhone) }
    var emailInput by remember { mutableStateOf(initialEmail) }
    var isSyncingCloud by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Keep pre-filled values synced if cloud profile finishes loading while user is on this screen
    LaunchedEffect(currentCustomer, cloudEmail, pendingPhone) {
        if (fullNameInput.isBlank()) {
            val loadedName = currentCustomer?.fullName
                ?.takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) && !it.equals("Khushi Customer", ignoreCase = true) }
                ?: runCatching { Firebase.auth.currentUser?.displayName }.getOrNull().orEmpty()
            if (loadedName.isNotBlank()) fullNameInput = loadedName
        }
        if (phoneInput.isBlank()) {
            val loadedPhone = pendingPhone.ifBlank { currentCustomer?.phone.orEmpty() }
                .filter { it.isDigit() }
                .takeLast(10)
            if (loadedPhone.isNotBlank()) phoneInput = loadedPhone
        }
        if (emailInput.isBlank()) {
            val loadedEmail = currentCustomer?.email?.takeIf { viewModel.isValidCustomerEmail(it) }
                ?: cloudEmail?.takeIf { viewModel.isValidCustomerEmail(it) }
                ?: runCatching { Firebase.auth.currentUser?.email }.getOrNull()?.takeIf { viewModel.isValidCustomerEmail(it) }
                ?: ""
            if (loadedEmail.isNotBlank()) emailInput = loadedEmail
        }
    }

    LuxurySalonBackground(
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = RoseContainer,
                border = BorderStroke(1.5.dp, RoseGoldSecondary.copy(alpha = 0.5f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Spa,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Complete Your Profile",
                fontFamily = FontFamily.Serif,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Apna Naam, Mobile Number aur Email daalo — teeno details compulsory hain aur Live Cloud Sync automatic chalu rahega.",
                fontSize = 13.sp,
                color = Color(0xFF6B6366),
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF3DCE2)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "Customer Details (All Compulsory *)",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = fullNameInput,
                        onValueChange = {
                            fullNameInput = it
                            errorMessage = null
                        },
                        label = { Text("Full Name *") },
                        placeholder = { Text("e.g. Priya Sharma") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = RosePrimary
                            )
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = Color(0xFFD9CCD0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enter_name_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { raw ->
                            phoneInput = raw.filter { it.isDigit() }.take(10)
                            errorMessage = null
                        },
                        label = { Text("10-Digit Mobile Number *") },
                        placeholder = { Text("9876543210") },
                        prefix = {
                            Text(
                                text = "+91 ",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = RosePrimary
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = Color(0xFFD9CCD0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enter_phone_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            errorMessage = null
                        },
                        label = { Text("Email Address *") },
                        placeholder = { Text("e.g. priya@gmail.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = RosePrimary
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = Color(0xFFD9CCD0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enter_email_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorMessage.orEmpty(),
                            color = Color(0xFFC62828),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (isSyncingCloud) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = RosePrimary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Activating automatic Live Cloud Sync...",
                                fontSize = 12.5.sp,
                                color = Color(0xFF6B6366)
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                val cleanName = fullNameInput.trim()
                                val cleanPhone = phoneInput.filter { it.isDigit() }
                                val cleanEmail = emailInput.trim()

                                if (cleanName.length < 2) {
                                    errorMessage = "Please enter your full name (at least 2 letters)."
                                    return@Button
                                }
                                if (cleanPhone.length != 10) {
                                    errorMessage = "Please enter a valid 10-digit mobile number."
                                    return@Button
                                }
                                if (!viewModel.isValidCustomerEmail(cleanEmail)) {
                                    errorMessage = "Please enter a valid email address (e.g. name@gmail.com)."
                                    return@Button
                                }

                                viewModel.completeFirstTimeCustomerName(cleanPhone, cleanName, cleanEmail)

                                if (runCatching { Firebase.auth.currentUser }.getOrNull() != null || credentialManager == null) {
                                    onNameSaved()
                                } else {
                                    // Activate Live Cloud Sync automatically once so customer never has to tap Sync again
                                    isSyncingCloud = true
                                    attemptAutoSignIn(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSyncingCloud = false
                                            onNameSaved()
                                        },
                                        onUnauthenticated = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    isSyncingCloud = false
                                                    onNameSaved()
                                                },
                                                onAuthError = {
                                                    isSyncingCloud = false
                                                    onNameSaved()
                                                },
                                                onAuthCancelled = {
                                                    isSyncingCloud = false
                                                    onNameSaved()
                                                },
                                                scope = coroutineScope
                                            )
                                        },
                                        scope = coroutineScope
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RosePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("enter_name_continue_button")
                        ) {
                            Text(
                                text = "Save Profile & Continue",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Shared 3-Role Portal Login Dialog:
 * - Primary login for Staff, Admin (Mummy), and Super Admin: 10-Digit Phone + Password
 * - Optional side tab: Testing PIN (can be completely turned OFF by Super Admin in Settings & Access)
 * - Staff also supports New Staff registration with 6-digit Admin OTP verification
 * - Built-in brute-force lockout (5 wrong attempts -> 60s lock)
 */
@Composable
fun PortalRoleLoginDialog(
    viewModel: ParlourViewModel,
    onDismiss: () -> Unit,
    onPortalAuthenticated: (UserRole) -> Unit
) {
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()

    var selectedRole by remember { mutableStateOf(UserRole.STAFF) }
    // Auth modes: "PHONE" (default Phone + Password), "PIN" (Testing PIN side option), "REGISTER" (New Staff), "OTP" (Staff OTP), "SETUP_SUPER" (First-time Super Admin claim)
    var authMode by remember { mutableStateOf("PHONE") }
    var phoneInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var staffName by remember { mutableStateOf("") }
    var staffOtp by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }

    val pinAllowed = parlourSettings.isPinTestingEnabled
    // Automatically drop out of PIN mode if Super Admin turns OFF Testing PIN live
    val effectiveMode = if (authMode == "PIN" && !pinAllowed) "PHONE" else authMode

    val isAdminCredsConfigured = parlourSettings.adminLoginPhone.filter { it.isDigit() }.length == 10 &&
        parlourSettings.adminPasswordHash.isNotBlank()
    val isSuperAdminCredsConfigured = parlourSettings.superAdminLoginPhone.filter { it.isDigit() }.length == 10 &&
        parlourSettings.superAdminPasswordHash.isNotBlank()
    val isVerifiedBootstrappedSuperAdmin = cloudEmail?.trim()?.equals(
        com.example.data.firebase.BOOTSTRAPPED_ADMIN_EMAIL,
        ignoreCase = true
    ) == true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = RosePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Parlour Portal Login",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF1E1A1D)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CloudSyncBanner(viewModel = viewModel)

                Text(
                    text = "Select your portal:",
                    fontSize = 12.5.sp,
                    color = Color(0xFF6B6366),
                    fontWeight = FontWeight.Medium
                )

                // Exact 3 non-customer roles: Staff, Admin (Simple), Super Admin
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val roleItems = listOf(
                        Triple(UserRole.STAFF, "Staff", "portal_role_staff"),
                        Triple(UserRole.SALON_OWNER, "Admin", "portal_role_admin"),
                        Triple(UserRole.ADMIN, "Super Admin", "portal_role_superadmin")
                    )
                    roleItems.forEach { (role, label, tag) ->
                        val isSelected = selectedRole == role
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedRole = role
                                if (role != UserRole.STAFF && (authMode == "REGISTER" || authMode == "OTP")) {
                                    authMode = "PHONE"
                                }
                                if (role != UserRole.ADMIN && authMode == "SETUP_SUPER") {
                                    authMode = "PHONE"
                                }
                                pinInput = ""
                                passwordInput = ""
                                errorMsg = null
                                infoBanner = null
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                        )
                    }
                }

                // Role description pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFF5F7),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (selectedRole) {
                            UserRole.STAFF -> "Staff: Apni appointments dekho, Start & Complete karo."
                            UserRole.SALON_OWNER -> "${parlourSettings.simpleAdminName}: Roz ka kaam — bookings, walk-in, payment, aaj ki kamai."
                            else -> "Super Admin: Full control — daily desk, staff, services, prices, reports, offers & security."
                        },
                        fontSize = 11.5.sp,
                        color = Color(0xFF5A4E52),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                // Auth mode selector: Primary Phone + Password | Secondary Testing PIN (only while enabled) | New Staff (for Staff)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val modeItems = buildList {
                        add(Triple("PHONE", "Phone + Pass", "portal_mode_phone"))
                        if (pinAllowed) {
                            add(Triple("PIN", "Testing PIN", "portal_mode_pin"))
                        }
                        if (selectedRole == UserRole.STAFF) {
                            add(Triple("REGISTER", "New Staff", "portal_mode_register"))
                        }
                    }
                    modeItems.forEach { (mode, lbl, tag) ->
                        val active = effectiveMode == mode ||
                            (mode == "REGISTER" && effectiveMode == "OTP") ||
                            (mode == "PHONE" && effectiveMode == "SETUP_SUPER")
                        FilterChip(
                            selected = active,
                            onClick = {
                                authMode = mode
                                errorMsg = null
                                infoBanner = null
                            },
                            label = { Text(lbl, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoseContainer,
                                selectedLabelColor = RosePrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                        )
                    }
                }

                if (selectedRole == UserRole.SALON_OWNER && !parlourSettings.isSimpleAdminEnabled) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Admin (Simple) access is currently paused by Super Admin.",
                            color = Color(0xFFC62828),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!infoBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = infoBanner.orEmpty(),
                            color = Color(0xFF2E7D32),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                when (effectiveMode) {
                    "PHONE" -> {
                        // Helpful first-run notice when Admin or Super Admin credentials haven't been configured yet
                        if (selectedRole == UserRole.ADMIN && !isSuperAdminCredsConfigured) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF8E1),
                                border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Text(
                                        text = if (isVerifiedBootstrappedSuperAdmin) {
                                            "Super Admin Phone + Password not set yet. Set your secure login now:"
                                        } else {
                                            "Super Admin Phone + Password not set yet. Sign in with your Super Admin Google account above (or use Testing PIN) to configure credentials in Settings & Access."
                                        },
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF795548),
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (isVerifiedBootstrappedSuperAdmin) {
                                        TextButton(
                                            onClick = {
                                                authMode = "SETUP_SUPER"
                                                errorMsg = null
                                            },
                                            modifier = Modifier.testTag("portal_setup_super_admin_button")
                                        ) {
                                            Text(
                                                text = "Set Up Super Admin Phone + Password",
                                                color = RosePrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (selectedRole == UserRole.SALON_OWNER && !isAdminCredsConfigured) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF8E1),
                                border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Admin (Mummy) Phone + Password not configured yet. Set it from Super Admin → Settings & Access.",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF795548),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val phoneLabel = when (selectedRole) {
                            UserRole.STAFF -> "10-Digit Staff Phone"
                            UserRole.SALON_OWNER -> "10-Digit Admin Phone"
                            else -> "10-Digit Super Admin Phone"
                        }
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10); errorMsg = null },
                            label = { Text(phoneLabel) },
                            prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_phone_input")
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_password_input")
                        )
                    }

                    "SETUP_SUPER" -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFE8F5E9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Verified Super Admin Google account detected. Set your 10-digit mobile number & password (min 6 chars).",
                                fontSize = 11.5.sp,
                                color = Color(0xFF1B5E20),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10); errorMsg = null },
                            label = { Text("Your 10-Digit Super Admin Phone") },
                            prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_super_phone_input")
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("Create Strong Password (min 6 chars)") },
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_super_password_input")
                        )
                    }

                    "REGISTER" -> {
                        OutlinedTextField(
                            value = staffName,
                            onValueChange = { staffName = it; errorMsg = null },
                            label = { Text("Staff Full Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10); errorMsg = null },
                            label = { Text("10-Digit Mobile Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorMsg = null },
                            label = { Text("Create Password (min 6 chars)") },
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    "OTP" -> {
                        OutlinedTextField(
                            value = staffOtp,
                            onValueChange = { staffOtp = it.filter { c -> c.isDigit() }.take(6); errorMsg = null },
                            label = { Text("Enter 6-Digit Super Admin OTP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> {
                        // Testing PIN side mode — never reveals default PINs in the UI
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFFF8E1),
                            border = BorderStroke(1.dp, Color(0xFFFFE082)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Testing PIN mode (temporary). Turn OFF in Super Admin → Settings & Access before sharing with customers.",
                                fontSize = 11.sp,
                                color = Color(0xFF795548),
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(6); errorMsg = null },
                            label = { Text("Enter Testing PIN", fontSize = 12.sp) },
                            visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecret = !showSecret }) {
                                    Icon(
                                        imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle PIN visibility"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_pin_input")
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = Color(0xFFC62828),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMsg = null
                    when (effectiveMode) {
                        "PHONE" -> {
                            val res = viewModel.loginPortalWithPhonePassword(
                                role = selectedRole,
                                phone = phoneInput,
                                password = passwordInput
                            )
                            res.fold(
                                onSuccess = { role -> onPortalAuthenticated(role) },
                                onFailure = { errorMsg = it.message ?: "Login failed. Check phone & password." }
                            )
                        }
                        "SETUP_SUPER" -> {
                            if (!isVerifiedBootstrappedSuperAdmin) {
                                errorMsg = "Sign in with your verified Super Admin Google account first."
                            } else {
                                val saveRes = viewModel.savePortalCredentials(
                                    role = UserRole.ADMIN,
                                    phone = phoneInput,
                                    newPassword = passwordInput,
                                    actorRole = "Super Admin"
                                )
                                saveRes.fold(
                                    onSuccess = {
                                        val loginRes = viewModel.loginPortalWithPhonePassword(
                                            role = UserRole.ADMIN,
                                            phone = phoneInput,
                                            password = passwordInput
                                        )
                                        loginRes.fold(
                                            onSuccess = { role -> onPortalAuthenticated(role) },
                                            onFailure = { errorMsg = it.message ?: "Login failed" }
                                        )
                                    },
                                    onFailure = { errorMsg = it.message ?: "Failed to save credentials" }
                                )
                            }
                        }
                        "REGISTER" -> {
                            if (passwordInput.trim().length < 6) {
                                errorMsg = "Password must be at least 6 characters for security."
                            } else {
                                val res = viewModel.submitStaffRegistrationRequest(staffName, phoneInput, passwordInput)
                                res.fold(
                                    onSuccess = {
                                        authMode = "OTP"
                                        infoBanner = "Request sent! Ask Super Admin for the 6-digit approval OTP."
                                    },
                                    onFailure = { errorMsg = it.message ?: "Registration failed" }
                                )
                            }
                        }
                        "OTP" -> {
                            val res = viewModel.verifyStaffRegistrationOtp(phoneInput, staffOtp)
                            res.fold(
                                onSuccess = { onPortalAuthenticated(UserRole.STAFF) },
                                onFailure = { errorMsg = it.message ?: "Invalid OTP" }
                            )
                        }
                        else -> {
                            val res = viewModel.loginWithRoleAndPinDetailed(selectedRole, pinInput)
                            res.fold(
                                onSuccess = { role -> onPortalAuthenticated(role) },
                                onFailure = { errorMsg = it.message ?: "Invalid PIN. Please try again." }
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("portal_login_confirm_button")
            ) {
                Text(
                    text = when (effectiveMode) {
                        "SETUP_SUPER" -> "Save & Enter"
                        "REGISTER" -> "Request OTP"
                        "OTP" -> "Verify & Enter"
                        else -> "Unlock Portal"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF6B6366))
            }
        }
    )
}
