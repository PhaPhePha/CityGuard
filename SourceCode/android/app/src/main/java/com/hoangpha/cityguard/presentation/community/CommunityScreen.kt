package com.hoangpha.cityguard.presentation.community

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import coil.compose.AsyncImage
import com.hoangpha.cityguard.domain.model.IncidentCategory
import com.hoangpha.cityguard.domain.model.Report
import com.hoangpha.cityguard.ui.theme.CityGuardAppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.content.MediaType.Companion.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.hoangpha.cityguard.presentation.map.components.markerColor
import com.hoangpha.cityguard.presentation.map.components.markerIconRes
import com.hoangpha.cityguard.ui.theme.CityGuardDarkYellow
import com.hoangpha.cityguard.ui.theme.CityGuardGreen
import com.hoangpha.cityguard.ui.theme.CityGuardRed
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.hoangpha.cityguard.ui.theme.CityGuardYellow
import com.hoangpha.cityguard.ui.theme.CityGuardBlack
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.Image
// "Route": nối ViewModel với màn hình
@Composable
fun CommunityRoute(
    onReportClick: (String) -> Unit,      // truyền ID report được bấm
    viewModel: CommunityViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshNow()
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(5_000)
            viewModel.refreshSilently()
        }
    }
    CommunityScreen(
        state = state,
        onReportClick = onReportClick,
        onTabSelected = viewModel::onTabSelected,
        onRetry = viewModel::load

    )
}

// "Screen": chỉ vẽ theo state
// Màu nền tờ nội dung (kem nhạt, lấy gần đúng theo prototype). Khi leader chốt token chung thì chuyển về theme.
private val SheetBackground = Color(0xFFFFF8E1)

@Composable
fun CommunityScreen(
    state: CommunityUiState,
    onReportClick: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onTabSelected: (CommunityTab) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize().background(CityGuardYellow)) {
        // Phần đầu nền vàng
        Column(
            modifier = Modifier.statusBarsPadding().padding(start = 24.dp, top = 20.dp, bottom = 16.dp)
        ) {
            Text("Cộng đồng", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
        }

        // Tờ nội dung kem, bo tròn hai góc trên
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SheetBackground, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(horizontal = 14.dp)
        ) {
            CommunityTabs(
                selected = state.selectedTab.ordinal,
                onSelect = { onTabSelected(CommunityTab.entries[it]) }
            )

            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CityGuardBlack)
                    }
                }

                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(state.errorMessage, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRetry) { Text("Thử lại") }
                    }
                }

                state.reports.isEmpty() -> {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Chưa có báo cáo nào")
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.visibleReports(), key = { it.id }) { report ->
                            ReportCard(report = report, onClick = { onReportClick(report.id) })
                        }
                    }
                }
            }
        }
    }
}

// Hai tab của prototype. HIỆN CHƯA PHÂN BIỆT: cả hai tab đều hiện cùng một danh sách
// (mới tạo nằm trên cùng). "Gần đây" cần vị trí người dùng và API từ backend.
@Composable
private fun CommunityTabs(selected: Int, onSelect: (Int) -> Unit) {
    val titles = listOf("Gần đây", "Mới nhất")
    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        titles.forEachIndexed { index, title ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    title,
                    fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .height(2.dp)
                        .background(if (selected == index) CityGuardDarkYellow else Color.Transparent)
                )
            }
        }
    }
}
@Composable
fun ReportCard(report: Report, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cột trái: loại sự cố, vị trí, thời gian, độ tin cậy
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Icon của nhóm đã có sẵn hình tròn màu + biểu tượng trắng, nên dùng Image, không tô màu
                    Image(
                        painter = painterResource(id = report.category.markerIconRes()),
                        contentDescription = report.category.displayName,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        report.category.displayName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("📍 ${report.address}", fontSize = 12.sp, maxLines = 2)
                Text("🕒 ${report.createdAtLabel}", fontSize = 11.sp, color = Color.Gray)
                Spacer(Modifier.height(6.dp))
                val (badgeBackground, badgeText) = trustColors(report.trustLabel)
                Text(
                    "Độ tin cậy: ${report.trustLabel.toVietnameseTrustLabel()}",
                    modifier = Modifier
                        .background(badgeBackground, RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    color = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Cột phải: ảnh và số vote
            Column(horizontalAlignment = Alignment.End) {
                val uri = report.imageUri
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Ảnh sự cố",
                        modifier = Modifier
                            .size(width = 92.dp, height = 104.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(width = 92.dp, height = 104.dp)
                            .background(Color(0xFFE8E2D7), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Chưa có ảnh", fontSize = 11.sp, color = Color.DarkGray)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("👍 ${report.confirmCount}   👎 ${report.noLongerCount}", fontSize = 12.sp)
            }
        }
    }
}

// Chuyển đổi mã tiếng Anh sang tiếng Việt
private fun String?.toVietnameseTrustLabel(): String = when (this) {
    "HIGH", "Cao" -> "Cao"
    "MEDIUM", "Trung bình" -> "Trung bình"
    "LOW", "Thấp" -> "Thấp"
    "PENDING_VERIFY", "Đang xác minh", null -> "Đang xác minh"
    else -> this ?: ""
}

// Màu huy hiệu độ tin cậy. Khi API trả mã (HIGH, MEDIUM...) thì đổi phần so sánh chuỗi này.
private fun trustColors(label: String): Pair<Color, Color> = when (label) {
    "Cao", "HIGH" -> Pair(Color(0xFFE4F5DF), Color(0xFF388E3C))
    "Thấp", "LOW" -> Pair(Color(0xFFFFEBEE), CityGuardRed)
    else -> Pair(Color(0xFFFFF0BA), Color(0xFF8C6C00))   // "Trung bình", "Đang xác minh"
}
// ----- Xem thử trong Android Studio -----
private val sampleReports = listOf(
    Report("R001", IncidentCategory.TRAFFIC_JAM, "Các phương tiện di chuyển chậm.",
        "Khu vực A", "5 phút trước", "Cao", 9, 1, null),
    Report("R003", IncidentCategory.FLOODING, "Nước ngập gây khó khăn di chuyển.",
        "Khu vực C", "15 phút trước", "Đang xác minh", 0, 0, null)
)

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Có dữ liệu")
@Composable
private fun CommunityContentPreview() {
    CityGuardAppTheme {
        CommunityScreen(CommunityUiState(isLoading = false, reports = sampleReports), {}, {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Đang tải")
@Composable
private fun CommunityLoadingPreview() {
    CityGuardAppTheme {
        CommunityScreen(CommunityUiState(isLoading = true), {}, {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Rỗng")
@Composable
private fun CommunityEmptyPreview() {
    CityGuardAppTheme {
        CommunityScreen(CommunityUiState(isLoading = false), {}, {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, name = "Lỗi")
@Composable
private fun CommunityErrorPreview() {
    CityGuardAppTheme {
        CommunityScreen(
            CommunityUiState(isLoading = false, errorMessage = "Không tải được danh sách. Vui lòng thử lại."),
            {}, {}
        )
    }
}
