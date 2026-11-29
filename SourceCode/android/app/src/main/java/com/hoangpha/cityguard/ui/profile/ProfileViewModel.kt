package com.hoangpha.cityguard.ui.profile

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hoangpha.cityguard.data.api.*
import com.hoangpha.cityguard.data.local.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException

data class ProfileUiState(
    val loading: Boolean = true,
    val profile: ProfileSummaryDto? = null,
    val error: String? = null,
    val updatingAvatar: Boolean = false,
    val avatarError: String? = null,
    val avatarMessage: String? = null
)

class ProfileViewModel @JvmOverloads constructor(
    application: Application,
    private val api: ProfileApi =
        ApiClient.profile(SessionManager(application))
) : AndroidViewModel(application) {

    private companion object {
        const val MAX_AVATAR_BYTES = 5 * 1024 * 1024
        const val TARGET_AVATAR_BYTES = 4 * 1024 * 1024
        const val MAX_AVATAR_SIDE = 1024
    }

    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()

    private var job: Job? = null

    init {
        load()
    }

    // Tải và làm mới hồ sơ cá nhân.
    fun load() {
        if (job?.isActive == true ||
            _state.value.updatingAvatar
        ) return

        _state.value = _state.value.copy(
            loading = true,
            error = null
        )

        job = viewModelScope.launch {
            try {
                val profile = requireApiData(api.summary())

                ensureActive()

                _state.value = _state.value.copy(
                    loading = false,
                    profile = profile,
                    error = null
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                ensureActive()

                _state.value = _state.value.copy(
                    loading = false,
                    error = e.userMessage()
                )
            }
        }
    }

    // Cập nhật ảnh đại diện.
    fun updateAvatar(uri: Uri) {
        if (_state.value.updatingAvatar ||
            _state.value.profile == null
        ) return

        // Hủy request refresh cũ để tránh ghi đè avatar mới.
        job?.cancel()

        _state.value = _state.value.copy(
            loading = false,
            updatingAvatar = true,
            avatarError = null,
            avatarMessage = null
        )

        viewModelScope.launch {
            try {
                val file = prepareAvatarPart(uri)

                val updatedProfile = requireApiData(
                    api.updateAvatar(file)
                )

                ensureActive()

                _state.value = _state.value.copy(
                    profile = updatedProfile,
                    avatarMessage =
                        "Cập nhật ảnh đại diện thành công"
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                ensureActive()

                _state.value = _state.value.copy(
                    avatarError = e.userMessage()
                )

            } finally {
                _state.value = _state.value.copy(
                    updatingAvatar = false
                )
            }
        }
    }

    // Kiểm tra và chuẩn bị file ảnh.
    private suspend fun prepareAvatarPart(
        uri: Uri
    ): MultipartBody.Part = withContext(Dispatchers.IO) {

        val resolver =
            getApplication<Application>().contentResolver

        val mimeType = resolver.getType(uri)?.lowercase()
            ?: throw ApiException(
                400,
                "Không xác định được định dạng ảnh"
            )

        val extension = when (mimeType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"

            else -> throw ApiException(
                400,
                "Chỉ hỗ trợ ảnh JPG hoặc PNG"
            )
        }

        val bytes = try {
            resolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    ensureActive()
                    val count = input.read(buffer)
                    if (count == -1) break
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: throw ApiException(
                400,
                "Không thể đọc ảnh đã chọn"
            )
        } catch (e: IOException) {
            throw ApiException(
                400,
                "Không thể đọc ảnh đã chọn"
            )
        } catch (e: SecurityException) {
            throw ApiException(
                400,
                "Không có quyền đọc ảnh đã chọn"
            )
        }

        if (bytes.isEmpty()) {
            throw ApiException(
                400,
                "Ảnh đã chọn không hợp lệ"
            )
        }

        val prepared = if (bytes.size < MAX_AVATAR_BYTES) {
            PreparedUploadImage(bytes, mimeType, "avatar.$extension")
        } else {
            val compressed = try {
                compressImageToMaxBytes(bytes, TARGET_AVATAR_BYTES, MAX_AVATAR_SIDE)
            } catch (e: IllegalStateException) {
                throw ApiException(400, e.message ?: "Ảnh quá lớn, vui lòng chọn ảnh khác")
            }
            PreparedUploadImage(compressed, "image/jpeg", "avatar.jpg")
        }

        val requestBody = prepared.bytes.toRequestBody(
            prepared.mimeType.toMediaType()
        )

        MultipartBody.Part.createFormData(
            name = "file",
            filename = prepared.filename,
            body = requestBody
        )
    }

    // Xóa thông báo sau khi người dùng nhấn Đóng.
    fun clearAvatarFeedback() {
        _state.value = _state.value.copy(
            avatarError = null,
            avatarMessage = null
        )
    }
}