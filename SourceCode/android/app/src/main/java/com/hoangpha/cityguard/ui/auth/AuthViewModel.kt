package com.hoangpha.cityguard.ui.auth

//Quản lý Auth + trạng thái phiên trong ViewModel hiện có; hết hạn yêu cầu Login, không refresh ngầm.

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hoangpha.cityguard.data.api.*
import com.hoangpha.cityguard.data.local.SessionManager
import com.hoangpha.cityguard.data.local.SessionStore
import com.hoangpha.cityguard.data.local.StoredSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Success : AuthState()
    data class Registered(val account: String) : AuthState()
    data class Error(val message: String) : AuthState()
}
sealed class SessionStatus {
    object Checking : SessionStatus()
    object SignedOut : SessionStatus()
    data class SignedIn(val session: StoredSession) : SessionStatus()
}

class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val sessionManager: SessionStore = SessionManager(application),
    private val authApi: AuthApi = ApiClient.auth(sessionManager)
) : AndroidViewModel(application), AuthController {
    private var authJob: Job? = null // TV2: request Auth có thể hủy khi user rời form.
    private var pendingProvider: FirebaseProvider? = null
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()
    val sessionStatus: StateFlow<SessionStatus> = sessionManager.session.map { session ->
        if (session != null && session.expiresAt > System.currentTimeMillis()) SessionStatus.SignedIn(session)
        else SessionStatus.SignedOut
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionStatus.Checking)

    // timer theo vòng đời ViewModel; đổi token/logout sẽ hủy timer cũ qua collectLatest.
    init {
        viewModelScope.launch {
            sessionManager.session.collectLatest { session ->
                if (session != null) {
                    delay((session.expiresAt - System.currentTimeMillis()).coerceAtLeast(0))
                    sessionManager.clearIfTokenMatches(session.accessToken)
                }
            }
        }
    }

    //trim tài khoản nhưng giữ nguyên password; chặn gửi trùng khi request đang chạy.
    override fun login(email: String, password: String) {
        if (_authState.value is AuthState.Loading) return
        if (email.isBlank() || password.isBlank()) {
            _authState.value = AuthState.Error("Vui lòng nhập đầy đủ thông tin")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            _authState.value = AuthState.Error("Email không hợp lệ")
            return
        }
        authenticate { requireApiData(authApi.login(LoginRequest(email.trim(), password))) }
    }

    override fun beginSocialLogin(provider: FirebaseProvider): Boolean {
        if (_authState.value is AuthState.Loading) return false
        pendingProvider = provider
        _authState.value = AuthState.Loading
        return true
    }

    override fun finishSocialLogin(idToken: String, provider: FirebaseProvider) {
        // Ignore callbacks after Back/logout, or a second delivery of the same result.
        if (pendingProvider != provider) return
        pendingProvider = null
        if (idToken.isBlank()) {
            _authState.value = AuthState.Error("Không nhận được mã xác thực. Vui lòng đăng nhập lại.")
            return
        }
        authenticate {
            val response = authApi.loginFirebase(FirebaseLoginRequest(idToken, provider))
            if (response.code() == 404 || response.code() == 501) {
                throw ApiException(response.code(), "Đăng nhập mạng xã hội chưa được máy chủ hỗ trợ.")
            }
            if (response.code() >= 500) {
                // Missing routes on the current backend also return 500 via its catch-all handler.
                // Do not label every 500 as a Firebase error or as a successful login.
                throw ApiException(response.code(), "Máy chủ chưa hoàn tất được đăng nhập mạng xã hội. Vui lòng thử lại sau.")
            }
            requireApiData(response)
        }
    }

    override fun socialLoginFailed(message: String?) {
        if (pendingProvider == null) return
        pendingProvider = null
        _authState.value = if (message == null) AuthState.Idle else AuthState.Error(message)
    }

    // Tên người dùng là tên hiển thị, nên chấp nhận Unicode/tên tiếng Việt có dấu.
    override fun register(username: String, email: String, password: String, confirmPass: String) {
        if (_authState.value is AuthState.Loading) return
        val name = username.trim()
        val mail = email.trim()
        val error = when {
            name.isBlank() || mail.isBlank() || password.isBlank() -> "Vui lòng nhập đầy đủ thông tin"
            name.length > 100 -> "Tên hiển thị không được vượt quá 100 ký tự"
            password.length !in 6..100 -> "Mật khẩu phải có từ 6 đến 100 ký tự"
            password != confirmPass -> "Mật khẩu xác nhận không khớp"
            mail.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(mail).matches() -> "Email không hợp lệ"
            else -> null
        }
        if (error != null) { _authState.value = AuthState.Error(error); return }
        // Backend vẫn giữ username nội bộ; người dùng chỉ cần nhớ email để đăng nhập.
        val internalUsername = mail.substringBefore('@')
            .replace(Regex("[^A-Za-z0-9_]"), "_")
            .let { if (it.length < 3) "user_$it" else it }
            .take(40)
        authenticate(registration = true) { requireApiData(authApi.register(RegisterRequest(internalUsername, mail, password, name))) }
    }

    private fun authenticate(registration: Boolean = false, request: suspend () -> AuthResponse) {
        // Register 201 -> quay về Login; login local/social -> lưu JWT CityGuard.
        // TV5 phải trả users.id cũ khi đăng nhập lại/liên kết; Android không tự gộp user theo email.
        _authState.value = AuthState.Loading
        authJob = viewModelScope.launch {
            try {
                val body = request()
                require(body.userInfo.id > 0 && body.tokenType.equals("Bearer", ignoreCase = true))
                if (registration) {
                    _authState.value = AuthState.Registered(body.userInfo.email)
                } else {
                    sessionManager.saveSession(body.accessToken, body.userInfo.id.toString(), body.refreshToken, body.expiresIn)
                    _authState.value = AuthState.Success
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val message = if (registration && e is java.io.InterruptedIOException)
                    "Chưa xác nhận được kết quả đăng ký. Hãy thử đăng nhập trước khi đăng ký lại."
                else e.userMessage()
                _authState.value = AuthState.Error(message)
            }
        }
    }

    // logout local có hiệu lực ngay cả khi offline; API logout thu hồi refresh token theo best effort.
    override fun logout(onComplete: () -> Unit) {
        cancelPending()
        viewModelScope.launch {
            val refresh = sessionManager.session.first()?.refreshToken
            sessionManager.clearSession()
            _authState.value = AuthState.Idle
            onComplete()
            // Xóa phiên local ngay cả khi server tắt; thu hồi refresh token theo best effort.
            if (!refresh.isNullOrBlank()) {
                try { withTimeoutOrNull(3_000) { authApi.logout(RefreshTokenRequest(refresh)) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* Phiên local đã được xóa. */ }
            }
        }
    }
    override fun cancelPending() {
        pendingProvider = null
        authJob?.cancel()
        authJob = null
        _authState.value = AuthState.Idle
    }
    override fun resetState() { _authState.value = AuthState.Idle }
}
