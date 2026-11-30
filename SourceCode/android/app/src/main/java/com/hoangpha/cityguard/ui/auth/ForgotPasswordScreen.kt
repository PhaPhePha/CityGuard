package com.hoangpha.cityguard.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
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
import com.hoangpha.cityguard.data.api.VerifyOtpRequest
import com.hoangpha.cityguard.data.api.requireApiSuccess
import com.hoangpha.cityguard.data.api.userMessage
import com.hoangpha.cityguard.data.local.SessionManager
import com.hoangpha.cityguard.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(navController: NavController) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    var email by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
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

    val handleBack: () -> Unit = {
        if (!loading) {
            if (step > 1) {
                step -= 1
            } else {
                navController.popBackStack()
            }
        }
    }

    BackHandler(enabled = step > 1, onBack = handleBack)

    val titleText = when (step) {
        1 -> "Khôi phục mật khẩu"
        2 -> "Nhập mã xác thực"
        else -> "Đặt mật khẩu mới"
    }
    val subtitleText = when (step) {
        1 -> "Nhập email tài khoản để nhận mã OTP 6 chữ số"
        2 -> "Mã OTP đã được gửi tới\n${email.trim()}"
        else -> "Tạo mật khẩu mới cho tài khoản\n${email.trim()}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CityGuardYellowLight)
    ) {
        IconButton(
            onClick = handleBack,
            enabled = !loading,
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
            Image(
                painter = painterResource(id = R.drawable.logo_cityguard),
                contentDescription = "Logo",
                modifier = Modifier.size(96.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            StepProgressRow(currentStep = step)

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                titleText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CityGuardBlack,
                textAlign = TextAlign.Center
            )
            Text(
                subtitleText,
                fontSize = 14.sp,
                color = CityGuardBlack.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CityGuardWhite.copy(alpha = 0.82f), RoundedCornerShape(18.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (step) {
                    1 -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Email đăng ký", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            enabled = !loading,
                            placeholder = { Text("Nhập email của bạn", color = Color.Gray, fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_email"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CityGuardWhite,
                                unfocusedContainerColor = CityGuardWhite,
                                disabledContainerColor = CityGuardWhite,
                                focusedBorderColor = CityGuardBlack,
                                unfocusedBorderColor = Color(0xFFE0E0E0),
                                disabledBorderColor = Color(0xFFE0E0E0)
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true
                        )
                    }

                    2 -> {
                        OtpSixBoxesField(
                            otp = otp,
                            enabled = !loading,
                            onOtpChange = { otp = it }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        if (cooldownSeconds > 0) {
                            Text(
                                text = "Gửi lại mã sau ${cooldownSeconds}s",
                                fontSize = 13.sp,
                                color = Color.DarkGray
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Chưa nhận được mã? ", fontSize = 13.sp, color = Color.DarkGray)
                                Text(
                                    text = "Gửi lại",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CityGuardBlack,
                                    modifier = Modifier.clickable(enabled = !loading) {
                                        loading = true
                                        scope.launch {
                                            try {
                                                val api = ApiClient.auth(SessionManager(context.applicationContext))
                                                requireApiSuccess(api.sendResetOtp(ForgotPasswordRequest(email.trim())))
                                                otp = ""
                                                cooldownSeconds = 60
                                                snackbarHostState.showSnackbar("Đã gửi lại mã OTP mới qua email.")
                                            } catch (e: Exception) {
                                                snackbarHostState.showSnackbar(e.userMessage())
                                            } finally {
                                                loading = false
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nhập lại email khác",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = CityGuardBlack.copy(alpha = 0.75f),
                            modifier = Modifier.clickable(enabled = !loading) {
                                otp = ""
                                step = 1
                            }
                        )
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mật khẩu mới", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                        }
                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            enabled = !loading,
                            placeholder = { Text("Tối thiểu 6 ký tự", color = Color.Gray, fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_password"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CityGuardWhite,
                                unfocusedContainerColor = CityGuardWhite,
                                disabledContainerColor = CityGuardWhite,
                                focusedBorderColor = CityGuardBlack,
                                unfocusedBorderColor = Color(0xFFE0E0E0),
                                disabledBorderColor = Color(0xFFE0E0E0)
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nhập lại mật khẩu mới", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
                        }
                        OutlinedTextField(
                            value = confirmNewPassword,
                            onValueChange = { confirmNewPassword = it },
                            enabled = !loading,
                            placeholder = { Text("Nhập lại mật khẩu mới", color = Color.Gray, fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("recovery_confirm"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = CityGuardWhite,
                                unfocusedContainerColor = CityGuardWhite,
                                disabledContainerColor = CityGuardWhite,
                                focusedBorderColor = CityGuardBlack,
                                unfocusedBorderColor = Color(0xFFE0E0E0),
                                disabledBorderColor = Color(0xFFE0E0E0)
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
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val primaryButtonLabel = when (step) {
                1 -> "GỬI MÃ OTP"
                2 -> "XÁC NHẬN MÃ OTP"
                else -> "ĐẶT LẠI MẬT KHẨU"
            }
            val primaryButtonTag = when (step) {
                1 -> "recovery_send_otp"
                2 -> "recovery_verify_otp"
                else -> "recovery_submit"
            }

            Button(
                onClick = {
                    when (step) {
                        1 -> {
                            val trimmedEmail = email.trim()
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
                                scope.launch { snackbarHostState.showSnackbar("Vui lòng nhập email hợp lệ.") }
                            } else {
                                loading = true
                                scope.launch {
                                    try {
                                        val api = ApiClient.auth(SessionManager(context.applicationContext))
                                        requireApiSuccess(api.sendResetOtp(ForgotPasswordRequest(trimmedEmail)))
                                        otp = ""
                                        cooldownSeconds = 60
                                        step = 2
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.userMessage())
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }

                        2 -> {
                            val trimmedOtp = otp.trim()
                            if (trimmedOtp.length != 6 || !trimmedOtp.all { it.isDigit() }) {
                                scope.launch { snackbarHostState.showSnackbar("Vui lòng nhập đủ 6 chữ số OTP.") }
                            } else {
                                loading = true
                                scope.launch {
                                    try {
                                        val api = ApiClient.auth(SessionManager(context.applicationContext))
                                        requireApiSuccess(api.verifyResetOtp(VerifyOtpRequest(email.trim(), trimmedOtp)))
                                        step = 3
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.userMessage())
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }

                        else -> {
                            val error = when {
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
                                        requireApiSuccess(
                                            api.resetPassword(
                                                ResetPasswordRequest(email.trim(), otp.trim(), newPassword)
                                            )
                                        )
                                        snackbarHostState.showSnackbar("Đổi mật khẩu thành công. Vui lòng đăng nhập lại.")
                                        navController.navigate("login") {
                                            popUpTo("forgot_password") { inclusive = true }
                                        }
                                    } catch (e: Exception) {
                                        snackbarHostState.showSnackbar(e.userMessage())
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag(primaryButtonTag),
                colors = ButtonDefaults.buttonColors(containerColor = CityGuardBlack),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = CityGuardWhite, strokeWidth = 2.dp)
                } else {
                    Text(primaryButtonLabel, color = CityGuardWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Quay lại Đăng nhập",
                modifier = Modifier.clickable(enabled = !loading) {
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

@Composable
private fun StepProgressRow(currentStep: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        for (index in 1..3) {
            val completed = index < currentStep
            val active = index == currentStep
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            completed || active -> CityGuardBlack
                            else -> CityGuardWhite.copy(alpha = 0.7f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = CityGuardWhite,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = index.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) CityGuardWhite else Color.Gray
                    )
                }
            }
            if (index < 3) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(2.dp)
                        .background(if (index < currentStep) CityGuardBlack else CityGuardBlack.copy(alpha = 0.2f))
                )
            }
        }
    }
}

@Composable
private fun OtpSixBoxesField(
    otp: String,
    enabled: Boolean,
    onOtpChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    BasicTextField(
        value = TextFieldValue(otp, selection = TextRange(otp.length)),
        onValueChange = { fieldValue ->
            val digits = fieldValue.text.filter { it.isDigit() }.take(6)
            onOtpChange(digits)
        },
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("recovery_otp"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                for (i in 0 until 6) {
                    val char = otp.getOrNull(i)?.toString().orEmpty()
                    val isFocusedCell = otp.length == i || (otp.length == 6 && i == 5)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 48.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CityGuardWhite)
                            .border(
                                width = if (isFocusedCell && enabled) 2.dp else 1.dp,
                                color = when {
                                    isFocusedCell && enabled -> CityGuardBlack
                                    char.isNotEmpty() -> CityGuardDarkYellow
                                    else -> Color(0xFFDADCE0)
                                },
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = CityGuardBlack,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
}
