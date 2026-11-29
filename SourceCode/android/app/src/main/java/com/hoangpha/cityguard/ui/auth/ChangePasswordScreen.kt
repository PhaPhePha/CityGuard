package com.hoangpha.cityguard.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavController
import com.hoangpha.cityguard.data.api.ApiClient
import com.hoangpha.cityguard.data.api.ChangePasswordRequest
import com.hoangpha.cityguard.data.api.requireApiSuccess
import com.hoangpha.cityguard.data.api.userMessage
import com.hoangpha.cityguard.data.local.SessionManager
import com.hoangpha.cityguard.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ChangePasswordScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    fun submit() {
        val error = when {
            current.isBlank() -> "Nhập mật khẩu hiện tại."
            newPassword.length !in 6..100 -> "Mật khẩu mới phải có từ 6 đến 100 ký tự."
            current == newPassword -> "Mật khẩu mới cần khác mật khẩu hiện tại."
            newPassword != confirm -> "Mật khẩu xác nhận không khớp."
            else -> null
        }
        if (error != null) { scope.launch { snackbar.showSnackbar(error) }; return }
        if (loading) return
        loading = true
        scope.launch {
            try {
                //val api = ApiClient.auth(SessionManager(context.applicationContext))
                //requireApiSuccess(api.changePassword(ChangePasswordRequest(current, newPassword))) // lúc test local gỡ ra nha
                // Giả lập gọi API đổi mật khẩu thành công để test UI
                kotlinx.coroutines.delay(1000)
                current = ""; newPassword = ""; confirm = ""
                snackbar.showSnackbar("Đã đổi mật khẩu thành công.")
            } catch (e: Exception) {
                snackbar.showSnackbar(e.userMessage())
            } finally { loading = false }
        }
    }

    Column(Modifier.fillMaxSize().background(CityGuardYellowLight)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }, enabled = !loading) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại", tint = CityGuardBlack)
            }
            Text("Đổi mật khẩu", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = CityGuardBlack)
        }
        
        Column(
            Modifier.weight(1f).fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(20.dp))
            Text("Nhập mật khẩu hiện tại và chọn mật khẩu mới.", fontSize = 15.sp, color = CityGuardBlack, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CityGuardWhite.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PasswordField("Mật khẩu hiện tại", current, { current = it }, currentVisible, { currentVisible = !currentVisible }, loading, "current_password")
                PasswordField("Mật khẩu mới", newPassword, { newPassword = it }, newVisible, { newVisible = !newVisible }, loading, "new_password")
                PasswordField("Nhập lại mật khẩu mới", confirm, { confirm = it }, confirmVisible, { confirmVisible = !confirmVisible }, loading, "confirm_password")
            }
            
            Spacer(Modifier.height(24.dp))
            
            Button(onClick = ::submit, enabled = !loading, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = CityGuardBlack), shape = RoundedCornerShape(18.dp)) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = CityGuardWhite, strokeWidth = 2.dp)
                else Text("XÁC NHẬN ĐỔI MẬT KHẨU", color = CityGuardWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        SnackbarHost(snackbar, Modifier.navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp).zIndex(2f))
    }
}

@Composable
private fun PasswordField(label: String, value: String, onValueChange: (String) -> Unit, visible: Boolean, onToggle: () -> Unit, enabled: Boolean, tag: String) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CityGuardBlack)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CityGuardBlack)
        }
        OutlinedTextField(
            value = value, onValueChange = onValueChange, enabled = enabled,
            placeholder = { Text(label, color = Color.Gray, fontSize = 14.sp) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(tag), shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton(onClick = onToggle) { Icon(if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = if (visible) "Ẩn mật khẩu" else "Hiện mật khẩu", tint = Color.Gray) } },
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = CityGuardWhite, unfocusedContainerColor = CityGuardWhite, focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, disabledContainerColor = CityGuardWhite.copy(alpha = 0.5f))
        )
    }
}
