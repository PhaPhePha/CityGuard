package com.hoangpha.cityguard.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import com.hoangpha.cityguard.R
import com.hoangpha.cityguard.data.api.ApiClient
import com.hoangpha.cityguard.data.api.ForgotPasswordRequest
import com.hoangpha.cityguard.data.api.ResetPasswordRequest
import com.hoangpha.cityguard.data.api.requireApiSuccess
import com.hoangpha.cityguard.data.api.userMessage
import com.hoangpha.cityguard.data.local.SessionManager
import com.hoangpha.cityguard.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(navController: NavController) {
    var email by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var sendingOtp by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var cooldownSeconds by rememberSaveable { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
        }
    }

    val inputsEnabled = !loading && !sendingOtp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CityGuardYellowLight)
    ) {
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .align(Alignment.TopStart)
                .zIndex(1f)
                .systemBarsPadding()
                .padding(start = 8.dp, top = 4.dp)
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Quay lại", tint = CityGuardBlack)
        }
        Image(
            painter = painterResource(id = R.drawable.bg_cityguard_auth),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to CityGuardAuthYellow.copy(alpha = 0.72f),
                    0.42f to CityGuardAuthYellow.copy(alpha = 0.45f),
                    1f to CityGuardAuthYellow.copy(alpha = 0.08f)
                )
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp)
                .padding(top = 48.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Image(
                painter = painterResource(id = R.drawable.logo_cityguard),
                contentDescription = "Logo",
                modifier = Modifier.size(104.dp)
            )

            Text(
                "Khôi phục mật khẩu",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CityGuardBlack,
                textAlign = TextAlign.Center
            )
            Text(
                "Nhận mã OTP qua email để đặt lại mật khẩu",
                fontSize = 15.sp,
                color = CityGuardBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CityGuardWhite.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                // Email xác thực
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Email xác thực", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    enabled = inputsEnabled,
                    placeholder = { Text("Nhập email của bạn", color = Color.Gray, fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_email"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CityGuardWhite,
                        unfocusedContainerColor = CityGuardWhite,
                        disabledContainerColor = CityGuardWhite,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Mã OTP
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mã OTP (6 chữ số)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = otp,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }.take(6)
                            otp = filtered
                        },
                        enabled = inputsEnabled,
                        placeholder = { Text("Nhập 6 số OTP", color = Color.Gray, fontSize = 14.sp) },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("recovery_otp"),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CityGuardWhite,
                            unfocusedContainerColor = CityGuardWhite,
                            disabledContainerColor = CityGuardWhite,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val trimmedEmail = email.trim()
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                                scope.launch { snackbarHostState.showSnackbar("Vui lòng nhập email hợp lệ trước khi gửi OTP.") }
                            } else {
                                sendingOtp = true
                                scope.launch {
                                    try {
                                        val api = ApiClient.auth(SessionManager(context.applicationContext))
                                        requireApiSuccess(api.sendResetOtp(ForgotPasswordRequest(trimmedEmail)))
                                        cooldownSeconds = 60
                                        snackbarHostState.showSnackbar("Mã OTP đã được gửi đến email của bạn.")
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.userMessage())
                                    } finally {
                                        sendingOtp = false
                                    }
                                }
                            }
                        },
                        enabled = inputsEnabled && cooldownSeconds == 0,
                        modifier = Modifier.height(56.dp).testTag("recovery_send_otp"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CityGuardBlack,
                            disabledContainerColor = CityGuardBlack.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        when {
                            sendingOtp -> CircularProgressIndicator(Modifier.size(18.dp), color = CityGuardWhite, strokeWidth = 2.dp)
                            cooldownSeconds > 0 -> Text("${cooldownSeconds}s", color = CityGuardWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            else -> Text("Gửi mã", color = CityGuardWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Mật khẩu mới
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mật khẩu mới", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                }
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    enabled = inputsEnabled,
                    placeholder = { Text("Nhập mật khẩu mới", color = Color.Gray, fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_password"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CityGuardWhite,
                        unfocusedContainerColor = CityGuardWhite,
                        disabledContainerColor = CityGuardWhite,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent
                    ),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        val icon = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = icon, contentDescription = "Hiện/Ẩn mật khẩu", tint = Color.Gray)
                        }
                    },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Nhập lại mật khẩu mới
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nhập lại mật khẩu mới", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                }
                OutlinedTextField(
                    value = confirmNewPassword,
                    onValueChange = { confirmNewPassword = it },
                    enabled = inputsEnabled,
                    placeholder = { Text("Nhập lại mật khẩu mới", color = Color.Gray, fontSize = 14.sp) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_confirm"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CityGuardWhite,
                        unfocusedContainerColor = CityGuardWhite,
                        disabledContainerColor = CityGuardWhite,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent
                    ),
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(
                                if (confirmVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (confirmVisible) "Ẩn mật khẩu xác nhận" else "Hiện mật khẩu xác nhận",
                                tint = Color.Gray
                            )
                        }
                    },
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val trimmedEmail = email.trim()
                    val trimmedOtp = otp.trim()
                    val error = when {
                        !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> "Vui lòng nhập email hợp lệ."
                        trimmedOtp.length != 6 || !trimmedOtp.all { it.isDigit() } -> "Vui lòng nhập mã OTP gồm 6 chữ số."
                        newPassword.length !in 6..100 -> "Mật khẩu mới phải có từ 6 đến 100 ký tự."
                        newPassword != confirmNewPassword -> "Mật khẩu xác nhận không khớp."
                        else -> null
                    }
                    if (error != null) {
                        scope.launch { snackbarHostState.showSnackbar(error) }
                    } else {
                        loading = true
                        scope.launch {
                            try {
                                val api = ApiClient.auth(SessionManager(context.applicationContext))
                                requireApiSuccess(api.resetPassword(ResetPasswordRequest(trimmedEmail, trimmedOtp, newPassword)))
                                snackbarHostState.showSnackbar("Đổi mật khẩu thành công. Vui lòng đăng nhập lại.")
                                navController.navigate("login") { popUpTo("forgot_password") { inclusive = true } }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar(e.userMessage())
                            } finally {
                                loading = false
                            }
                        }
                    }
                },
                enabled = inputsEnabled,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("recovery_submit"),
                colors = ButtonDefaults.buttonColors(containerColor = CityGuardBlack),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = CityGuardWhite, strokeWidth = 2.dp)
                else Text("XÁC NHẬN ĐỔI MẬT KHẨU", color = CityGuardWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Quay lại Đăng nhập",
                modifier = Modifier.clickable(enabled = inputsEnabled) {
                    navController.navigate("login") {
                        popUpTo("forgot_password") { inclusive = true }
                        launchSingleTop = true
                    }
                },
                color = CityGuardBlack,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .zIndex(2f)
        )
    }
}
