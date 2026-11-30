package com.hoangpha.cityguard.ui.profile

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.hoangpha.cityguard.data.api.ReportDto
import com.hoangpha.cityguard.ui.theme.*
import java.time.Instant
import androidx.compose.ui.tooling.preview.Preview
import com.hoangpha.cityguard.ui.preview.*

private val ReportsCanvas = Color(0xFFFFF8D7)

@Composable
fun MyConfirmationsScreen(navController: NavController, viewModel: MyConfirmationsViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!state.loading) viewModel.refresh()
    }
    MyConfirmationsContent(
        navController = navController,
        state = state,
        onTabSelected = viewModel::selectTab,
        onRetry = viewModel::refresh
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MyConfirmationsContent(
    navController: NavController,
    state: MyConfirmationsUiState,
    onTabSelected: (String?) -> Unit,
    onRetry: () -> Unit
) {
    val tabs = listOf("Tất cả", "Xác nhận", "Phản đối")
    val voteTypes = listOf(null, "CONFIRMED", "NO_LONGER")

    Column(Modifier.fillMaxSize().background(CityGuardYellow)) {
        TopAppBar(
            title = {
                Column {
                    Text("Xác nhận của tôi", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("Xem các báo cáo bạn đã xác nhận hoặc không còn nữa.", fontSize = 12.sp, color = CityGuardBlack.copy(alpha = 0.7f))
                }
            },
            navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = CityGuardYellow)
        )

        Column(
            Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(ReportsCanvas)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val selected = state.voteType == voteTypes[index]
                    FilterChip(
                        selected = selected,
                        onClick = { onTabSelected(voteTypes[index]) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        label = {
                            Text(
                                title,
                                Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CityGuardWhite,
                            selectedContainerColor = CityGuardYellow,
                            labelColor = Color.Gray,
                            selectedLabelColor = CityGuardBlack
                        ),
                        border = BorderStroke(1.dp, if (selected) CityGuardDarkYellow else Color.Transparent)
                    )
                }
            }

            when {
                state.loading -> {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CityGuardBlack)
                    }
                }
                state.reports.isEmpty() && state.error == null -> {
                    Column(
                        Modifier.fillMaxWidth().weight(1f).padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            when (state.voteType) {
                                "CONFIRMED" -> Icons.Default.ThumbUp
                                "NO_LONGER" -> Icons.Default.ThumbDown
                                else -> Icons.AutoMirrored.Filled.ListAlt
                            },
                            contentDescription = null,
                            tint = CityGuardDarkYellow,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            when (state.voteType) {
                                "CONFIRMED" -> "Chưa có báo cáo nào đã xác nhận"
                                "NO_LONGER" -> "Chưa có báo cáo nào đã phản đối"
                                else -> "Bạn chưa tương tác với báo cáo nào"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = CityGuardBlack,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Các báo cáo bạn xác nhận hoặc phản đối sẽ xuất hiện tại đây.",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.reports, key = { it.id }) { report ->
                            MyConfirmationCard(report) {
                                navController.navigate("report_detail/${Uri.encode(report.id)}") { launchSingleTop = true }
                            }
                        }
                        state.error?.let { message ->
                            item {
                                Surface(shape = RoundedCornerShape(12.dp), color = CityGuardWhite, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                                        TextButton(onClick = onRetry) { Text("Thử lại", color = CityGuardBlack) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyConfirmationCard(report: ReportDto, onClick: () -> Unit) {
    val isConfirmed = report.userVote == "CONFIRMED"
    val statusColor = if (isConfirmed) CityGuardGreen else CityGuardRed
    val statusText = if (isConfirmed) "Đã xác nhận" else "Không còn nữa"
    val icon = if (isConfirmed) Icons.Default.ThumbUp else Icons.Default.ThumbDown

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CityGuardWhite,
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = statusColor, modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = CityGuardWhite, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        report.type.categoryLabel(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = if (isConfirmed) Color(0xFFE4F5DF) else Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            statusText,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, Modifier.size(13.dp), tint = Color.Gray)
                    Spacer(Modifier.width(2.dp))
                    Text(
                        report.addressSnapshot.orEmpty().ifBlank { "Chưa có địa chỉ" },
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, Modifier.size(13.dp), tint = Color.Gray)
                    Spacer(Modifier.width(2.dp))
                    Text(report.createdAt.reportTimeLabel(), fontSize = 11.sp, color = Color.Gray)
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
        }
    }
}

private fun String.categoryLabel(): String = when (this) {
    "TRAFFIC_JAM" -> "Kẹt xe"; "FLOOD" -> "Ngập nước"; "ROAD_DAMAGE" -> "Đường hư hỏng"
    "ROAD_BLOCK" -> "Vật cản"; "FALLEN_TREE" -> "Cây đổ"; "BROKEN_TRAFFIC_LIGHT" -> "Đèn giao thông hỏng"
    else -> this
}

private fun String.reportTimeLabel(): String = runCatching {
    val minutes = ((System.currentTimeMillis() - Instant.parse(this).toEpochMilli()) / 60_000).coerceAtLeast(0)
    when { minutes < 1 -> "Vừa xong"; minutes < 60 -> "$minutes phút trước"; minutes < 1_440 -> "${minutes / 60} giờ trước"; else -> "${minutes / 1_440} ngày trước" }
}.getOrDefault(this)
