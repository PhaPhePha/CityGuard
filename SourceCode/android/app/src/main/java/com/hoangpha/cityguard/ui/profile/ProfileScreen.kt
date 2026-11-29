package com.hoangpha.cityguard.ui.profile

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.hoangpha.cityguard.ui.auth.AuthController
import com.hoangpha.cityguard.ui.theme.*
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.tooling.preview.Preview
import com.hoangpha.cityguard.ui.preview.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
private val ProfileCanvas = Color(0xFFFFF8D7)

@Composable
fun ProfileScreen(
    navController: NavController,
    authViewModel: AuthController,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Mở thư viện và nhận Uri của ảnh được chọn.
    val photoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let {
                viewModel.updateAvatar(it)
            }
        }

    // Làm mới hồ sơ khi quay lại màn hình.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!viewModel.state.value.loading) {
            viewModel.load()
        }
    }

    ProfileContent(
        navController = navController,
        authViewModel = authViewModel,
        onLogout = onLogout,
        state = state,
        onRetry = viewModel::load,
        onChangeAvatar = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        },
        onClearAvatarFeedback = viewModel::clearAvatarFeedback
    )
}

// Cùng một phần hiển thị cho app thật và Preview; không thay bố cục/màu sắc.
@Composable
internal fun ProfileContent(
    navController: NavController,
    authViewModel: AuthController,
    onLogout: () -> Unit,
    state: ProfileUiState,
    onRetry: () -> Unit,
    onChangeAvatar: () -> Unit = {},
    onClearAvatarFeedback: () -> Unit = {}
) {
    val profile = state.profile
    val context = LocalContext.current
    var menuInfo by remember { mutableStateOf<Pair<String, String>?>(null) }
    val avatarFeedback =
        state.avatarError ?: state.avatarMessage

    if (avatarFeedback != null) {
        AlertDialog(
            onDismissRequest = onClearAvatarFeedback,
            title = {
                Text(
                    if (state.avatarError != null) {
                        "Không thể cập nhật ảnh"
                    } else {
                        "Thành công"
                    }
                )
            },
            text = {
                Text(avatarFeedback)
            },
            confirmButton = {
                TextButton(
                    onClick = onClearAvatarFeedback
                ) {
                    Text("Đóng")
                }
            }
        )
    }
    var signingOut by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(CityGuardYellow)) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().background(CityGuardYellow).statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp)
            ) {
                Text("Hồ sơ", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = CityGuardBlack)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(88.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(CityGuardWhite)
                                .clickable(
                                    enabled = !state.loading &&
                                            !state.updatingAvatar &&
                                            profile != null &&
                                            !signingOut,
                                    onClick = onChangeAvatar
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatarUrl = profile?.avatarUrl
                                ?.trim()
                                ?.takeIf { it.isNotEmpty() }

                            if (avatarUrl == null) {
                                ProfileAvatarPlaceholder()
                            } else {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(avatarUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Ảnh đại diện",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    loading = { ProfileAvatarPlaceholder() },
                                    error = { ProfileAvatarPlaceholder() }
                                )
                            }

                            if (state.updatingAvatar) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = CityGuardWhite,
                                        strokeWidth = 3.dp
                                    )
                                }
                            }
                        }

                        // Biểu tượng thay đổi ảnh đại diện.
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(CityGuardBlack)
                                .clickable(
                                    enabled = !state.loading &&
                                            !state.updatingAvatar &&
                                            profile != null &&
                                            !signingOut,
                                    onClick = onChangeAvatar
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Thay đổi ảnh đại diện",
                                tint = CityGuardWhite,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            profile?.displayName?.takeIf { it.isNotBlank() }
                                ?: profile?.username?.takeIf { it.isNotBlank() }
                                ?: if (state.loading) "Đang tải hồ sơ…" else "Hồ sơ của bạn",
                            fontWeight = FontWeight.Bold, fontSize = 20.sp, color = CityGuardBlack,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(profile?.email.orEmpty(), fontSize = 13.sp, color = CityGuardBlack.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(
                            onClick = onChangeAvatar,
                            enabled = !state.loading &&
                                    !state.updatingAvatar &&
                                    profile != null &&
                                    !signingOut,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = if (state.updatingAvatar) {
                                    "Đang cập nhật ảnh..."
                                } else {
                                    "Thay đổi ảnh đại diện"
                                },
                                color = CityGuardBlack,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 12.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(ProfileCanvas).verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp).padding(top = 12.dp, bottom = 24.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatCard("Tổng báo cáo", profile?.reportCount?.toString() ?: "—", Modifier.weight(1f))
                ProfileStatCard("Đã xác nhận", profile?.confirmedReports?.toString() ?: "—", Modifier.weight(1f))
                ProfileStatCard("Bị phản hồi", "—", Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))

            if (state.loading && profile == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 12.dp), color = CityGuardBlack)
            }
            state.error?.let { message ->
                Surface(color = CityGuardWhite, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                        TextButton(onClick = onRetry) { Text("Thử lại", color = CityGuardBlack) }
                    }
                }
            }

            ProfileMenuItem("My Reports", "Xem báo cáo của tôi", Icons.AutoMirrored.Filled.ListAlt) {
                navController.navigate("my_reports") { launchSingleTop = true }
            }
            ProfileMenuItem("Xác nhận của tôi", "Các báo cáo tôi đã xác nhận", Icons.Default.CheckCircleOutline) {
                menuInfo = "Xác nhận của tôi" to (profile?.let {
                    "Bạn đã gửi ${it.confirmedReports} lượt xác nhận. Phiên bản hiện tại chưa hỗ trợ xem danh sách báo cáo đã xác nhận."
                } ?: "Chưa tải được số lượt xác nhận. Hãy kiểm tra kết nối rồi thử lại.")
            }
            ProfileMenuItem("Cài đặt", "Thông báo, quyền riêng tư", Icons.Default.Settings) {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
            }
            ProfileMenuItem("Trợ giúp", "Hướng dẫn sử dụng", Icons.Default.HelpOutline) {
                menuInfo = "Trợ giúp" to "• Đăng ký tài khoản, sau đó đăng nhập để sử dụng.\n• Bản đồ: xem sự cố và mở chi tiết.\n• My Reports: xem các báo cáo của tài khoản đang đăng nhập.\n• Khi tải dữ liệu lỗi: kiểm tra mạng rồi chọn Thử lại.\n• Đăng xuất: kết thúc phiên trên thiết bị."
            }
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = !signingOut && !state.updatingAvatar
                    ) {
                        if (!signingOut) {
                            signingOut = true
                            authViewModel.logout(onLogout)
                        }
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CityGuardRed, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(if (signingOut) "Đang đăng xuất…" else "Đăng xuất", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CityGuardRed)
            }
        }
    }
    menuInfo?.let { (title, message) ->
        AlertDialog(
            onDismissRequest = { menuInfo = null },
            title = { Text(title) }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { menuInfo = null }) { Text("Đóng") } }
        )
    }
}

@Composable
private fun ProfileAvatarPlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Person, contentDescription = "Ảnh đại diện mặc định",
            modifier = Modifier.size(48.dp), tint = Color(0xFF6689A3))
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier, 
        colors = CardDefaults.cardColors(containerColor = CityGuardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = CityGuardBlack)
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, color = Color.Gray, maxLines = 1)
        }
    }
}

@Composable
fun ProfileMenuItem(title: String, subtitle: String, icon: ImageVector, textColor: Color = CityGuardBlack, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
        shape = RoundedCornerShape(12.dp), 
        colors = CardDefaults.cardColors(containerColor = CityGuardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, fontSize = 12.sp, color = Color.Gray)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
        }
    }
}

@Preview(name = "Profile - Có dữ liệu", group = "TV2 Profile", widthDp = 393, heightDp = 852, showBackground = true, showSystemUi = true)
@Composable
private fun ProfileDataPreview() {
    Tv2PreviewFrame { nav ->
        ProfileContent(nav, remember { PreviewAuthController() }, {}, ProfileUiState(loading = false, profile = previewProfile()), {})
    }
}

@Preview(name = "Profile - Đang tải", group = "TV2 Profile", widthDp = 393, heightDp = 852, showBackground = true, showSystemUi = true)
@Composable
private fun ProfileLoadingPreview() {
    Tv2PreviewFrame { nav -> ProfileContent(nav, remember { PreviewAuthController() }, {}, ProfileUiState(), {}) }
}

@Preview(name = "Profile - Lỗi kết nối", group = "TV2 Profile", widthDp = 393, heightDp = 852, showBackground = true, showSystemUi = true)
@Composable
private fun ProfileErrorPreview() {
    Tv2PreviewFrame { nav ->
        ProfileContent(nav, remember { PreviewAuthController() }, {}, ProfileUiState(loading = false, error = "Không kết nối được máy chủ. Kiểm tra mạng rồi thử lại."), {})
    }
}
