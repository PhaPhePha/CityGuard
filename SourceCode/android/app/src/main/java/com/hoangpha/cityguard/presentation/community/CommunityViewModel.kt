package com.hoangpha.cityguard.presentation.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hoangpha.cityguard.data.RepositoryProvider
import com.hoangpha.cityguard.domain.repository.ReportRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CommunityViewModel @JvmOverloads constructor(
    // Hôm nay là dữ liệu giả; khi có API chỉ đổi đối tượng này
    private val repository: ReportRepository = RepositoryProvider.reportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommunityUiState())
    val uiState: StateFlow<CommunityUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    fun onTabSelected(tab: CommunityTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    init {
        load()
    }

    // Gọi lần đầu và khi bấm "Thử lại"
    fun load() {
        loadJob?.cancel()                                   // hủy lượt tải cũ, tránh hai luồng chạy song song
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        loadJob = viewModelScope.launch {
            refreshFromServer(showLoading = true)
        }
    }

    /** Refresh nhẹ khi màn Cộng đồng đang mở, không làm mất danh sách hiện tại. */
    fun refreshSilently() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch { refreshFromServer(showLoading = false) }
    }

    /** Forces an immediate refresh when returning to the community tab. */
    fun refreshNow() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { refreshFromServer(showLoading = false) }
    }

    private suspend fun refreshFromServer(showLoading: Boolean) {
        if (showLoading) _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        try {
            val list = repository.reports.first()
            _uiState.update { it.copy(isLoading = false, reports = list, errorMessage = null) }
        } catch (_: Throwable) {
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    errorMessage = if (current.reports.isEmpty())
                        "Không tải được danh sách. Vui lòng thử lại."
                    else current.errorMessage
                )
            }
        }
    }
}
