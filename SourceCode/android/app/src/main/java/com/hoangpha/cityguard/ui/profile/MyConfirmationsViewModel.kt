package com.hoangpha.cityguard.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hoangpha.cityguard.data.api.*
import com.hoangpha.cityguard.data.local.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MyConfirmationsUiState(
    val loading: Boolean = true,
    val reports: List<ReportDto> = emptyList(),
    val voteType: String? = null,
    val error: String? = null
)

class MyConfirmationsViewModel @JvmOverloads constructor(
    application: Application,
    private val api: ProfileApi = ApiClient.profile(SessionManager(application))
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(MyConfirmationsUiState())
    val state = _state.asStateFlow()

    init {
        load(null)
    }

    fun selectTab(voteType: String?) {
        if (voteType == _state.value.voteType) return
        load(voteType)
    }

    fun refresh() {
        load(_state.value.voteType)
    }

    fun load(voteType: String?) {
        _state.value = _state.value.copy(loading = true, voteType = voteType, error = null)
        viewModelScope.launch {
            try {
                val result = requireApiData(api.votes(voteType))
                _state.value = _state.value.copy(
                    loading = false,
                    reports = result,
                    error = null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.userMessage()
                )
            }
        }
    }
}
