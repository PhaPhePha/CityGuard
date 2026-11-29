package com.hoangpha.cityguard.presentation.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hoangpha.cityguard.data.mock.FakeReportData
import com.hoangpha.cityguard.domain.model.IncidentCategory
import com.hoangpha.cityguard.presentation.map.components.*
import kotlinx.coroutines.launch
import com.hoangpha.cityguard.presentation.map.components.ReportSummaryCard
import androidx.compose.ui.platform.LocalInspectionMode
import com.hoangpha.cityguard.domain.model.ReportSummary
import androidx.compose.foundation.shape.RoundedCornerShape
import com.hoangpha.cityguard.domain.location.LocationResult
import com.hoangpha.cityguard.presentation.map.components.MapStatusOverlay
import com.hoangpha.cityguard.domain.model.MapBounds
import com.hoangpha.cityguard.presentation.map.components.MapStatusBanner
/** M1: UI mock. Navigation thật thuộc Main Navigation của nhóm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    uiState: MapUiState,
    modifier: Modifier = Modifier,
    onOpenProfile: (() -> Unit)? = null,
    onOpenReportDetails: ((String) -> Unit)? = null,
    onSelectReport: (String) -> Unit,
    locationUiState: LocationUiState = LocationUiState.Idle,
    hasLocationPermission: Boolean = false,
    onLocationClick: () -> Unit = {},
    onOpenLocationSettings: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {},
    onRetry: (() -> Unit)? = null,
    onViewportReady: (MapBounds) -> Unit = {},
    filters: MapFilters = MapFilters(),
    onFiltersApplied: (MapFilters) -> Unit = {},
    avatarUrl: String? = null,
    mapContent: (@Composable (
        List<ReportSummary>,
        String?,
        (String) -> Unit
    ) -> Unit)? = null
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val successState = uiState as? MapUiState.Success
    val reports = successState?.reports.orEmpty()
    val visibleReports = reports.filter { report ->

        searchQuery.isBlank() ||
                listOf(
                    report.title,
                    report.description,
                    report.address
                ).any {
                    it.contains(
                        searchQuery,
                        ignoreCase = true
                    )
                }
    }
    val selectedReportId = successState?.selectedReportId
    val selectedReport = visibleReports.firstOrNull { it.id == selectedReportId }
    val locationFinished = locationUiState as? LocationUiState.Finished
    val locationResult = locationFinished?.result
    val currentFix = locationResult as? LocationResult.Success
    val locationMessage = when (locationResult) {
        LocationResult.PermissionDenied ->
            "Chưa có quyền vị trí. Bạn vẫn có thể xem bản đồ."
        LocationResult.ServicesDisabled ->
            "Dịch vụ vị trí đang tắt. Hãy bật vị trí và thử lại."
        LocationResult.Stale ->
            "Tọa độ đã quá cũ. Hãy thử lấy lại vị trí."
        LocationResult.Unavailable ->
            "Không tìm được tọa độ. Hãy di chuyển đến nơi thoáng và thử lại."
        is LocationResult.Failure ->
            "Lấy vị trí thất bại. Vui lòng thử lại."
        is LocationResult.Success -> when {
            locationResult.approximate ->
                "Đang dùng vị trí gần đúng. Vòng vị trí có thể không chính xác."
            locationResult.fromCache ->
                "Đang dùng vị trí gần đây được lưu trên thiết bị."
            else -> null
        }
        null -> null
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .background(MapColors.Sand)
        ) {
            MapHeader(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                avatarUrl = avatarUrl,
                onProfileClick = {
                    if (onOpenProfile != null) onOpenProfile()
                    else scope.launch { snackbarHostState.showSnackbar("Hồ sơ: sẽ tích hợp Navigation của nhóm") }
                }
            )

            Box(Modifier.fillMaxSize()) {

                // Vẽ bản đồ trước, các nút và card nằm phía trên.

                val markerClick: (String) -> Unit = { reportId ->
                    onSelectReport(reportId)
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }

                if (mapContent != null) {
                    mapContent(
                        visibleReports,
                        selectedReportId,
                        markerClick
                    )
                } else if (LocalInspectionMode.current) {
                    FakeMap(
                        reports = visibleReports,
                        selectedReportId = selectedReportId,
                        onMarkerClick = markerClick,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ReportMap(
                        reports = visibleReports,
                        selectedReportId = selectedReportId,
                        onMarkerClick = markerClick,
                        modifier = Modifier.fillMaxSize(),
                        deviceLocation = currentFix?.point,
                        locationRequestId = if (currentFix != null) {
                            locationFinished?.requestId ?: 0
                        } else {
                            0
                        },
                        hasLocationPermission = hasLocationPermission,
                        onViewportReady = onViewportReady
                    )
                }

                when (uiState) {

                    MapUiState.Loading -> {
                        MapStatusBanner(
                            message = "Đang tải dữ liệu...",
                            isLoading = true,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 64.dp, start = 12.dp)
                        )
                    }

                    MapUiState.Empty -> {
                        MapStatusBanner(
                            message = "Chưa có báo cáo sự cố trong khu vực",
                            onRefresh = onRetry,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 64.dp, start = 12.dp)
                        )
                    }

                    is MapUiState.Error -> {
                        MapStatusOverlay(
                            title = "Không tải được dữ liệu",
                            message = uiState.message,
                            onRetry = onRetry,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    is MapUiState.Success -> {

                        if (uiState.isRefreshing) {

                            MapStatusBanner(
                                message = "Đang cập nhật bản đồ...",
                                isLoading = true,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 64.dp, start = 12.dp)
                            )

                        } else if (visibleReports.isEmpty()) {

                            MapStatusBanner(
                                message = "Không tìm thấy sự cố phù hợp",
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 64.dp, start = 12.dp)
                            )
                        }
                    }
                }

                // Nút lọc và GPS chỉ mở UI / thông báo ở milestone này.
                FilledTonalButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 12.dp).testTag("filter_open"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White, contentColor = MapColors.Dark
                    )
                ) { Text("☷ Lọc") }

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {

                    FilledTonalButton(
                        onClick = onLocationClick,
                        enabled = locationUiState != LocationUiState.Loading,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White,
                            contentColor = MapColors.Blue
                        ),
                        modifier = Modifier.testTag("gps_my_location")
                    ) {
                        if (locationUiState == LocationUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Đang lấy vị trí...")
                        } else {
                            Text("◎ Vị trí của tôi")
                        }
                    }

                    if (locationMessage != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = locationMessage,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                when (locationResult) {
                                    LocationResult.ServicesDisabled -> {
                                        TextButton(
                                            onClick = onOpenLocationSettings
                                        ) {
                                            Text("Bật dịch vụ vị trí")
                                        }
                                    }

                                    LocationResult.PermissionDenied -> {
                                        TextButton(
                                            onClick = onOpenAppSettings
                                        ) {
                                            Text("Mở cài đặt quyền")
                                        }
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    }
                        if (selectedReport != null) {
                            Spacer(Modifier.height(6.dp))

                            ReportSummaryCard(
                                report = selectedReport,
                                onOpenDetails = {
                                    if (onOpenReportDetails != null) {
                                        onOpenReportDetails(selectedReport.id)
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Chi tiết báo cáo đang phát triển"
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }


    if (showFilterSheet) {

        var draftFilters by remember(filters) {
            mutableStateOf(filters)
        }

        ModalBottomSheet(
            onDismissRequest = {
                showFilterSheet = false
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                Text(
                    text = "Bộ lọc sự cố",
                    style = MaterialTheme.typography.titleLarge
                )

                Text("Lọc theo loại sự cố")

                FilterChip(
                    selected = draftFilters.category == null,
                    onClick = {
                        draftFilters = draftFilters.copy(
                            category = null
                        )
                    },
                    label = { Text("Tất cả") },
                    modifier = Modifier.fillMaxWidth()
                )

                IncidentCategory.entries.forEach { category ->

                    FilterChip(
                        selected =
                            draftFilters.category == category,

                        onClick = {
                            draftFilters = draftFilters.copy(
                                category = category
                            )
                        },

                        label = {
                            Text(category.displayName)
                        },

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()

                Text("Lọc theo trạng thái")

                FilterChip(
                    selected = draftFilters.status == null,
                    onClick = {
                        draftFilters = draftFilters.copy(
                            status = null
                        )
                    },
                    label = { Text("Tất cả trạng thái") },
                    modifier = Modifier.fillMaxWidth()
                )

                MapReportStatus.entries.forEach { status ->

                    FilterChip(
                        selected =
                            draftFilters.status == status,

                        onClick = {
                            draftFilters = draftFilters.copy(
                                status = status
                            )
                        },

                        label = {
                            Text(status.displayName)
                        },

                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedButton(
                    onClick = {
                        searchQuery = ""
                        onFiltersApplied(MapFilters())
                        showFilterSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Xóa bộ lọc")
                }

                Button(
                    onClick = {
                        onFiltersApplied(draftFilters)
                        showFilterSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Áp dụng")
                }
            }
        }
    }
}

@Composable
private fun CenterMessage(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(name = "Home Map - M1", showBackground = true, widthDp = 390, heightDp = 780)
@Composable
private fun HomeMapFigmaPreview() {
    MaterialTheme {
        Column(Modifier.fillMaxSize()) {
            MapScreen(
                uiState = MapUiState.Success(FakeReportData.reports),
                modifier = Modifier.weight(1f),
                onSelectReport = {}
            )
            // Demo riêng cho Preview, KHÔNG thay thế bottom navigation thật.
            Row(
                Modifier.fillMaxWidth().height(68.dp).background(MapColors.BottomYellow),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("▥\nBản đồ", "⊕\nTạo báo cáo", "♟\nCộng đồng", "♙\nHồ sơ").forEach { label ->
                    Text(label, fontWeight = FontWeight.SemiBold, color = MapColors.Dark)
                }
            }
        }
    }
}

@Preview(name = "Loading", showBackground = true)
@Composable
private fun LoadingPreview() { MaterialTheme { MapScreen(MapUiState.Loading,onSelectReport = {}) } }

@Preview(name = "Empty", showBackground = true)
@Composable
private fun EmptyPreview() { MaterialTheme { MapScreen(MapUiState.Empty,onSelectReport = {}) } }

@Preview(name = "Error", showBackground = true)
@Composable
private fun ErrorPreview() { MaterialTheme { MapScreen(MapUiState.Error("Không thể tải dữ liệu"),onSelectReport = {}) } }
