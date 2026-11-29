package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffUserAccount
import com.example.ui.components.KhushiButton
import com.example.ui.components.KhushiTextField
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldSecondary
import com.example.ui.theme.RosePrimary

@Composable
fun StaffSignupScreen(
    staffList: List<StaffMember>,
    onStaffLoginSelected: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    onRegisterStaff: (String, String, String, String, Int, String, (Boolean, String?) -> Unit) -> Unit,
    onSubmitStaffRequest: (String, String, String) -> Result<StaffRegistrationRequest> = { _, _, _ ->
        Result.failure(IllegalStateException("Staff registration unavailable"))
    },
    onVerifyStaffOtp: (String, String) -> Result<StaffUserAccount> = { _, _ ->
        Result.failure(IllegalStateException("OTP verification unavailable"))
    },
    onLoginStaffPhonePassword: (String, String) -> Result<StaffUserAccount> = { _, _ ->
        Result.failure(IllegalStateException("Phone login unavailable"))
    },
    onStaffVerifiedLoginSuccess: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isNewRegistration by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var adminOtp by remember { mutableStateOf("") }
    var awaitingAdminOtp by remember { mutableStateOf(false) }
    var loginPhone by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("staff_auth_back")
            ) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isNewRegistration) "Staff Registration" else "Staff & Stylist Portal",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !isNewRegistration,
                onClick = { isNewRegistration = false },
                label = { Text("Active Staff Login") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = isNewRegistration,
                onClick = { isNewRegistration = true },
                label = { Text("New Stylist Signup") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isNewRegistration) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Verified Staff Phone + Password Login
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFF3DCE2)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Staff Phone & Password Login",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1A1D)
                        )
                        KhushiTextField(
                            value = loginPhone,
                            onValueChange = {
                                loginPhone = it.filter { ch -> ch.isDigit() }.take(10)
                                errorMessage = null
                            },
                            label = "10-Digit Phone Number",
                            leadingIcon = Icons.Default.Phone,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            testTag = "staff_screen_login_phone"
                        )
                        KhushiTextField(
                            value = loginPassword,
                            onValueChange = {
                                loginPassword = it
                                errorMessage = null
                            },
                            label = "Password",
                            leadingIcon = Icons.Default.Lock,
                            visualTransformation = PasswordVisualTransformation(),
                            testTag = "staff_screen_login_password"
                        )
                        KhushiButton(
                            text = "Login to Staff Panel",
                            onClick = {
                                errorMessage = null
                                onLoginStaffPhonePassword(loginPhone, loginPassword).fold(
                                    onSuccess = { onStaffVerifiedLoginSuccess() },
                                    onFailure = { err -> errorMessage = err.message ?: "Login failed." }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "staff_screen_login_submit"
                        )
                        TextButton(
                            onClick = {
                                isNewRegistration = true
                                errorMessage = null
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "New Staff? Register Here",
                                color = RosePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFF0E4E7))

                Text(
                    text = "Or select an active stylist profile:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                staffList.forEach { staff ->
                    StaffProfileItem(
                        staff = staff,
                        onClick = {
                            if (staff.isApproved) {
                                onStaffLoginSelected(staff.id)
                            } else {
                                errorMessage = "Staff profile #${staff.id} is pending Admin approval."
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        } else {
            // New Staff Registration + 6-digit Admin OTP Verification
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enter your 10-digit Phone Number and create a Password. The Salon Owner will see a 6-digit Admin OTP under Staff Approvals to verify your account.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            color = Color(0xFF2E7D32),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!awaitingAdminOtp) {
                    KhushiTextField(
                        value = name,
                        onValueChange = { name = it; errorMessage = null },
                        label = "Full Name (Optional)",
                        leadingIcon = Icons.Default.Person
                    )
                    KhushiTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { ch -> ch.isDigit() }.take(10)
                            errorMessage = null
                        },
                        label = "10-Digit Phone Number",
                        leadingIcon = Icons.Default.Phone,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    KhushiTextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null },
                        label = "Create Password",
                        leadingIcon = Icons.Default.Lock,
                        visualTransformation = PasswordVisualTransformation()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    KhushiButton(
                        text = "Submit & Request Admin OTP",
                        onClick = {
                            errorMessage = null
                            onSubmitStaffRequest(name, phone, password).fold(
                                onSuccess = {
                                    awaitingAdminOtp = true
                                    statusMessage = "Pending request saved! Ask the Salon Owner for the 6-digit OTP shown under Staff Approvals."
                                },
                                onFailure = { err ->
                                    errorMessage = err.message ?: "Unable to submit request."
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    KhushiTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { ch -> ch.isDigit() }.take(10)
                            errorMessage = null
                        },
                        label = "Registered 10-Digit Phone",
                        leadingIcon = Icons.Default.Phone,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    KhushiTextField(
                        value = adminOtp,
                        onValueChange = {
                            adminOtp = it.filter { ch -> ch.isDigit() }.take(6)
                            errorMessage = null
                        },
                        label = "6-Digit Admin OTP",
                        leadingIcon = Icons.Default.Sms,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )

                    KhushiButton(
                        text = "Verify Admin OTP & Activate",
                        onClick = {
                            errorMessage = null
                            onVerifyStaffOtp(phone, adminOtp).fold(
                                onSuccess = { onStaffVerifiedLoginSuccess() },
                                onFailure = { err -> errorMessage = err.message ?: "Invalid 6-digit OTP." }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(onClick = { awaitingAdminOtp = false }) {
                        Text("Back to Edit Registration", color = RosePrimary, fontSize = 12.sp)
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffProfileItem(
    staff: StaffMember,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("staff_item_${staff.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (staff.isApproved) RoseContainer else Color(0xFFFFF3E0)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = staff.fullName.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = if (staff.isApproved) RosePrimary else Color(0xFFE65100),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = staff.fullName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = staff.specialization,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            if (staff.isApproved) {
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Approved",
                        color = Color(0xFF2E7D32),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            } else {
                Surface(
                    color = Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Pending",
                        color = Color(0xFFE65100),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AdminLoginScreen(
    onAdminLoginSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("1234") }
    var isError by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Owner & Admin Portal",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF211D1F)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Parlour Administration",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Enter secure administrator PIN or passcode",
                fontSize = 13.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(30.dp))

            KhushiTextField(
                value = pin,
                onValueChange = {
                    pin = it
                    isError = false
                },
                label = "Admin PIN",
                placeholder = "Enter 1234 or admin",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = isError,
                errorMessage = "Incorrect PIN. Use '1234' for admin demo.",
                testTag = "admin_pin_input"
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Default test PIN: 1234",
                fontSize = 12.sp,
                color = RosePrimary,
                fontWeight = FontWeight.Medium
            )
        }

        KhushiButton(
            text = "Enter Admin Hub",
            onClick = {
                if (onVerifyPin(pin)) {
                    onAdminLoginSuccess()
                } else {
                    isError = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "admin_login_submit"
        )
    }
}
