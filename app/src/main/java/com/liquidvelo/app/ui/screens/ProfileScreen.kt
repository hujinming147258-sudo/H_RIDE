package com.liquidvelo.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.liquidvelo.app.data.RideRepository
import com.liquidvelo.app.model.RideRecord
import com.liquidvelo.app.theme.AccentOption
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.SignalDangerRed
import com.liquidvelo.app.theme.ThemeManager
import com.liquidvelo.app.theme.ThemePreset
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.theme.parseHexColor
import com.liquidvelo.app.ui.components.LiquidSlider
import com.liquidvelo.app.ui.components.PhotoCropDialog
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SpeedTelemetrySummary(
    val curve: List<Float>,
    val maxSpeed: Float,
    val avgSpeed: Float,
    val highZonePct: Int
)

private data class GForceTelemetrySummary(
    val totalGSeries: List<Float>,
    val lateralGSeries: List<Float>,
    val maxTotalG: Float,
    val peakLatG: Float,
    val shockStabilityPct: Int
)

private data class ElevationTelemetrySummary(
    val altProfile: List<Float>,
    val slopeValues: List<Float>,
    val totalClimbM: Double,
    val maxSlopePct: Float,
    val vamMetersPerHour: Int
)

private fun sampleFloatSpline(values: List<Float>, fraction: Float): Float {
    if (values.isEmpty()) return 0f
    if (values.size == 1) return values.first()
    val scaled = fraction.coerceIn(0f, 1f) * (values.size - 1)
    val idx = scaled.toInt().coerceIn(0, values.size - 2)
    val nextIdx = (idx + 1).coerceAtMost(values.size - 1)
    val t = (scaled - idx).coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return values[idx] + (values[nextIdx] - values[idx]) * smooth
}

private fun resampleSeries(raw: List<Float>, targetCount: Int, defaultVal: Float = 0f): List<Float> {
    if (raw.isEmpty()) return List(targetCount) { defaultVal }
    if (raw.size == 1) return List(targetCount) { raw.first() }
    return List(targetCount) { i ->
        val frac = if (targetCount <= 1) 0f else i.toFloat() / (targetCount - 1).toFloat()
        sampleFloatSpline(raw, frac)
    }
}

private fun triggerHapticFeedback(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(VibrationEffect.createOneShot(10L, 55))
    }
}

private fun copyUriToInternalFile(context: Context, uri: Uri, filename: String): File? {
    return runCatching {
        val dest = File(context.filesDir, filename)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        dest
    }.getOrNull()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    repository: RideRepository,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val rides by repository.ridesFlow.collectAsState()

    val prefs = remember(context) {
        context.getSharedPreferences("h_ride_profile", Context.MODE_PRIVATE)
    }

    var userName by remember { mutableStateOf(prefs.getString("user_name", "骑手") ?: "骑手") }
    var userBio by remember {
        mutableStateOf(prefs.getString("user_bio", "热爱破风与林道探索 · 保持专注") ?: "热爱破风与林道探索 · 保持专注")
    }
    var avatarPath by remember { mutableStateOf(prefs.getString("avatar_path", null)) }
    var bannerPath by remember { mutableStateOf(prefs.getString("banner_path", null)) }
    var isBannerVideo by remember { mutableStateOf(prefs.getBoolean("is_banner_video", false)) }
    var mediaReloadVersion by remember { mutableIntStateOf(0) }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showBannerOptionsDialog by remember { mutableStateOf(false) }
    var showResetBannerConfirm by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val hasModal = showEditProfileDialog ||
        showBannerOptionsDialog ||
        showResetBannerConfirm ||
        pendingCropUri != null ||
        showSettingsDialog

    LaunchedEffect(hasModal) {
        onModalVisibilityChanged(hasModal)
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val file = copyUriToInternalFile(context, uri, "user_avatar.jpg")
            if (file != null) {
                avatarPath = file.absolutePath
                prefs.edit().putString("avatar_path", file.absolutePath).apply()
                mediaReloadVersion++
            }
        }
    }

    val bannerImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    val bannerVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val file = copyUriToInternalFile(context, uri, "header_banner.mp4")
            if (file != null) {
                bannerPath = file.absolutePath
                isBannerVideo = true
                prefs.edit()
                    .putString("banner_path", file.absolutePath)
                    .putBoolean("is_banner_video", true)
                    .apply()
                mediaReloadVersion++
            }
        }
    }

    val speedoImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val file = copyUriToInternalFile(context, uri, "speedometer_bg.jpg")
            if (file != null) {
                ThemeManager.setSpeedometerBackground(file.absolutePath, false, context)
                Toast.makeText(context, "已设置码表背景图片", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val speedoVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val file = copyUriToInternalFile(context, uri, "speedometer_bg.mp4")
            if (file != null) {
                ThemeManager.setSpeedometerBackground(file.absolutePath, true, context)
                Toast.makeText(context, "已设置码表动态视频背景", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val avatarBitmap = remember(avatarPath, mediaReloadVersion) {
        avatarPath?.takeIf { File(it).exists() }?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    }
    val hasValidBanner = remember(bannerPath, mediaReloadVersion) {
        !bannerPath.isNullOrBlank() && File(bannerPath!!).exists()
    }
    val bannerBitmap = remember(bannerPath, isBannerVideo, hasValidBanner, mediaReloadVersion) {
        if (hasValidBanner && !isBannerVideo && bannerPath != null) {
            runCatching { BitmapFactory.decodeFile(bannerPath) }.getOrNull()
        } else {
            null
        }
    }

    val totalDistanceKm = remember(rides) { rides.sumOf { it.distanceKm } }
    val totalRides = rides.size
    val peakSpeedKmh = remember(rides) { rides.maxOfOrNull { it.maxSpeedKmh } ?: 0.0 }
    val peakG = remember(rides) { rides.maxOfOrNull { it.maxGForce } ?: 1.0f }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "个人中心",
                        color = palette.primaryText,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .glassPanel(shape = RoundedCornerShape(999.dp), color = palette.surface)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showSettingsDialog = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = palette.primaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "设置",
                            color = palette.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            item {
                val cardShape = RoundedCornerShape(24.dp)
                val onBannerText = if (hasValidBanner) Color.White else palette.primaryText
                val onBannerSub = if (hasValidBanner) Color.White.copy(alpha = 0.82f) else palette.secondaryText

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(shape = cardShape, color = palette.surface)
                        .clip(cardShape)
                ) {
                    if (hasValidBanner && bannerPath != null) {
                        if (isBannerVideo) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoPath(bannerPath)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            mp.setVolume(0f, 0f)
                                            mp.start()
                                        }
                                    }
                                },
                                update = { vv ->
                                    if (vv.tag != bannerPath) {
                                        vv.tag = bannerPath
                                        vv.setVideoPath(bannerPath)
                                        vv.start()
                                    }
                                },
                                modifier = Modifier.matchParentSize()
                            )
                        } else if (bannerBitmap != null) {
                            Image(
                                bitmap = bannerBitmap.asImageBitmap(),
                                contentDescription = "个人主页背景",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color.Black.copy(alpha = 0.62f)
                                        )
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceContainerHigh)
                                    .border(2.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                                    .clickable { avatarPicker.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap.asImageBitmap(),
                                        contentDescription = "用户头像",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "默认头像",
                                        tint = palette.accent,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userName,
                                    color = onBannerText,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = userBio,
                                    color = onBannerSub,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SymmetricHeaderButton(
                                text = "编辑资料",
                                icon = Icons.Rounded.Edit,
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                            SymmetricHeaderButton(
                                text = "名片背景",
                                icon = Icons.Rounded.Image,
                                onClick = { showBannerOptionsDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileStatItem(
                                label = "累计里程",
                                value = "${String.format(Locale.US, "%.1f", totalDistanceKm)} km",
                                accentColor = palette.accent,
                                solidBg = hasValidBanner,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatItem(
                                label = "骑行次数",
                                value = "$totalRides 次",
                                accentColor = palette.primaryText,
                                solidBg = hasValidBanner,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatItem(
                                label = "极限冲刺",
                                value = String.format(Locale.US, "%.1f km/h", peakSpeedKmh),
                                accentColor = palette.secondaryAccent,
                                solidBg = hasValidBanner,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatItem(
                                label = "历史最大G",
                                value = "${String.format(Locale.US, "%.2f", peakG)} G",
                                accentColor = palette.primaryText,
                                solidBg = hasValidBanner,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item { InteractiveDistanceModule(rides = rides) }
            item { InteractiveSpeedModule(rides = rides) }
            item { InteractiveGForceModule(rides = rides) }
            item { InteractiveElevationModule(rides = rides) }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            requestBatteryOptimizationWhitelist(context)
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "后台高耗电与锁屏常驻权限",
                            color = palette.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "检查并授予后台无限制运行权限",
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (showEditProfileDialog) {
            var draftName by remember(userName) { mutableStateOf(userName) }
            var draftBio by remember(userBio) { mutableStateOf(userBio) }
            AlertDialog(
                onDismissRequest = { showEditProfileDialog = false },
                containerColor = palette.surface,
                title = {
                    Text("编辑个人资料", color = palette.primaryText, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            label = { Text("昵称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftBio,
                            onValueChange = { draftBio = it },
                            label = { Text("个性签名") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val cleanName = draftName.trim().ifEmpty { "骑手" }
                            val cleanBio = draftBio.trim().ifEmpty { "热爱破风与林道探索 · 保持专注" }
                            userName = cleanName
                            userBio = cleanBio
                            prefs.edit()
                                .putString("user_name", cleanName)
                                .putString("user_bio", cleanBio)
                                .apply()
                            showEditProfileDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("保存")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditProfileDialog = false }) {
                        Text("取消", color = palette.secondaryText)
                    }
                }
            )
        }

        if (showBannerOptionsDialog) {
            AlertDialog(
                onDismissRequest = { showBannerOptionsDialog = false },
                containerColor = palette.surface,
                title = {
                    Text("设置名片背景", color = palette.primaryText, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                showBannerOptionsDialog = false
                                bannerImagePicker.launch("image/*")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("选择图片")
                        }
                        Button(
                            onClick = {
                                showBannerOptionsDialog = false
                                bannerVideoPicker.launch("video/*")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.surfaceContainerHigh,
                                contentColor = palette.primaryText
                            )
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("选择视频")
                        }
                        if (hasValidBanner) {
                            TextButton(
                                onClick = {
                                    showBannerOptionsDialog = false
                                    showResetBannerConfirm = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("重置名片背景", color = SignalDangerRed)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showBannerOptionsDialog = false }) {
                        Text("取消", color = palette.secondaryText)
                    }
                }
            )
        }

        if (showResetBannerConfirm) {
            AlertDialog(
                onDismissRequest = { showResetBannerConfirm = false },
                containerColor = palette.surface,
                title = { Text("重置名片背景", color = palette.primaryText, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "确定要移除当前设置的名片背景图片/视频并恢复为默认主题样式吗？",
                        color = palette.secondaryText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            bannerPath = null
                            isBannerVideo = false
                            prefs.edit().remove("banner_path").putBoolean("is_banner_video", false).apply()
                            showResetBannerConfirm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalDangerRed)
                    ) {
                        Text("重置名片背景")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetBannerConfirm = false }) {
                        Text("取消", color = palette.secondaryText)
                    }
                }
            )
        }

        pendingCropUri?.let { uri ->
            PhotoCropDialog(
                imageUri = uri,
                targetAspectRatio = 16f / 9f,
                onCropConfirmed = { file ->
                    bannerPath = file.absolutePath
                    isBannerVideo = false
                    prefs.edit()
                        .putString("banner_path", file.absolutePath)
                        .putBoolean("is_banner_video", false)
                        .apply()
                    mediaReloadVersion++
                    pendingCropUri = null
                },
                onDismiss = { pendingCropUri = null }
            )
        }

        if (showSettingsDialog) {
            SettingsModalDialog(
                onDismiss = { showSettingsDialog = false },
                onPickSpeedoImage = { speedoImagePicker.launch("image/*") },
                onPickSpeedoVideo = { speedoVideoPicker.launch("video/*") }
            )
        }
    }
}

@SuppressLint("BatteryLife")
private fun requestBatteryOptimizationWhitelist(context: Context) {
    runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm != null && pm.isIgnoringBatteryOptimizations(context.packageName)) {
            Toast.makeText(context, "已获得后台无限制运行权限", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsModalDialog(
    onDismiss: () -> Unit,
    onPickSpeedoImage: () -> Unit,
    onPickSpeedoVideo: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current

    var hex1 by remember { mutableStateOf(ThemeManager.customHex1) }
    var hex2 by remember { mutableStateOf(ThemeManager.customHex2) }
    var hex3 by remember { mutableStateOf(ThemeManager.customHex3) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    var showAddAccentDialog by remember { mutableStateOf(false) }
    var newAccentHex by remember { mutableStateOf("#") }
    var deletingAccentIndex by remember { mutableStateOf<Int?>(null) }
    var showResetThemeConfirm by remember { mutableStateOf(false) }

    var emptyTapCount by remember { mutableIntStateOf(0) }
    var lastEmptyTapMs by remember { mutableLongStateOf(0L) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "设置",
                    color = palette.primaryText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.primaryText)
                }
            }

            feedbackMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(text = msg, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Theme Presets
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("主题预设", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                ThemePreset.entries.forEach { preset ->
                    val selected = !ThemeManager.isCustomThemeActive && ThemeManager.currentPreset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.14f) else palette.surfaceContainerHigh)
                            .border(
                                width = if (selected) 1.2.dp else 0.5.dp,
                                color = if (selected) palette.accent else palette.borderHighlight,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                ThemeManager.setPreset(preset, context)
                                feedbackMessage = "已切换至预设：${preset.displayName}"
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.displayName,
                                color = if (selected) palette.accent else palette.primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.subtitle,
                                color = palette.secondaryText,
                                fontSize = 11.sp
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent)
                        }
                    }
                }
            }

            // Quick Accents
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("快速重点色", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (ThemeManager.quickAccents.size < 6) {
                        IconButton(onClick = {
                            newAccentHex = "#"
                            showAddAccentDialog = true
                        }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "添加自定义重点色", tint = palette.accent)
                        }
                    }
                }

                val accents = ThemeManager.quickAccents
                if (accents.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surfaceContainerHigh)
                            .clickable {
                                val now = System.currentTimeMillis()
                                emptyTapCount = if (now - lastEmptyTapMs > 1800L) 1 else emptyTapCount + 1
                                lastEmptyTapMs = now
                                if (emptyTapCount >= 5) {
                                    emptyTapCount = 0
                                    ThemeManager.resetQuickAccents(context)
                                    feedbackMessage = "已连续点击 5 次，快速重点色已重置为默认配色"
                                } else {
                                    feedbackMessage = "快速重点色已清空，连续点击 5 次可重置 ($emptyTapCount/5)"
                                }
                            }
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "快速重点色已清空，连续点击 5 次可重置",
                            color = palette.secondaryText,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        accents.forEachIndexed { idx, option ->
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .border(2.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            ThemeManager.setQuickAccent(option, context)
                                            hex1 = option.hex
                                            feedbackMessage = "已应用重点色：${option.name}"
                                        },
                                        onLongClick = { deletingAccentIndex = idx }
                                    )
                            )
                        }
                    }
                }
            }

            // Liquid Glass Settings
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("液态光学玻璃材质", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = ThemeManager.liquidGlassEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled != ThemeManager.liquidGlassEnabled) {
                                ThemeManager.setGlassEnabled(enabled, context)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                    )
                }
                if (ThemeManager.liquidGlassEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("光学折射强度", color = palette.secondaryText, fontSize = 13.sp)
                        Text(
                            text = "${(ThemeManager.liquidGlassStrength * 100f).roundToInt()}%",
                            color = palette.accent,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LiquidSlider(
                        value = ThemeManager.liquidGlassStrength,
                        onValueChange = { ThemeManager.setGlassStrength(it, context) },
                        valueRange = 0.25f..2.0f
                    )
                }
            }

            // Speedometer Max Speed & Background
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("表盘最大量程", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${ThemeManager.maxSpeedSetting} km/h",
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                LiquidSlider(
                    value = ThemeManager.maxSpeedSetting.toFloat(),
                    onValueChange = { raw ->
                        val limit = (raw / 5f).roundToInt().coerceIn(6, 24) * 5
                        if (limit != ThemeManager.maxSpeedSetting) {
                            ThemeManager.setMaxSpeed(limit, context)
                        }
                    },
                    valueRange = 30f..120f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onPickSpeedoImage,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceContainerHigh,
                            contentColor = palette.primaryText
                        )
                    ) {
                        Text("从相册选择背景图片", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onPickSpeedoVideo,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.surfaceContainerHigh,
                            contentColor = palette.primaryText
                        )
                    ) {
                        Text("选择视频", fontSize = 12.sp)
                    }
                }
                if (!ThemeManager.speedometerBgPath.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            ThemeManager.clearSpeedometerBackground(context)
                            feedbackMessage = "已恢复默认码表背景"
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("移除码表自定义背景", color = SignalDangerRed, fontSize = 12.sp)
                    }
                }
            }

            // Custom HEX Colors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("自定义 HEX 配色", color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                HexColorInputRow("主重点色", hex1) { hex1 = it }
                HexColorInputRow("辅重点色", hex2) { hex2 = it }
                HexColorInputRow("卡片底色", hex3) { hex3 = it }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val ok = ThemeManager.applyCustomHexColors(hex1, hex2, hex3, context)
                            feedbackMessage = if (ok) {
                                "自定义色彩已成功应用并保存！"
                            } else {
                                "请输入有效的 # 开头十六进制色值 (如 #EBE5DA)"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("应用并保存配色", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { showResetThemeConfirm = true }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "重置配色", tint = palette.secondaryText)
                    }
                }
            }
        }
    }

    if (showAddAccentDialog) {
        AlertDialog(
            onDismissRequest = { showAddAccentDialog = false },
            containerColor = palette.surface,
            title = { Text("添加自定义重点色", color = palette.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("输入HEX色值 (例如 #FF5722 或 #00E5FF)：", color = palette.secondaryText, fontSize = 12.sp)
                    OutlinedTextField(
                        value = newAccentHex,
                        onValueChange = { newAccentHex = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            parseHexColor(newAccentHex) == null -> {
                                feedbackMessage = "请输入有效的 #RRGGBB 格式"
                            }
                            ThemeManager.isDuplicateQuickAccent(newAccentHex) -> {
                                feedbackMessage = "调色板中已存在相同颜色，禁止重复添加"
                            }
                            ThemeManager.addQuickAccent(newAccentHex, context) -> {
                                feedbackMessage = "已添加新重点色"
                                showAddAccentDialog = false
                            }
                            else -> {
                                feedbackMessage = "颜色重复或已达 6 个上限"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccentDialog = false }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }

    deletingAccentIndex?.let { idx ->
        val target = ThemeManager.quickAccents.getOrNull(idx)
        if (target != null) {
            AlertDialog(
                onDismissRequest = { deletingAccentIndex = null },
                containerColor = palette.surface,
                title = { Text("确认删除配色", color = palette.primaryText, fontWeight = FontWeight.Bold) },
                text = {
                    Text("确定要删除快速重点色「${target.name} (${target.hex})」吗？", color = palette.secondaryText)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            ThemeManager.removeQuickAccent(idx, context)
                            feedbackMessage = "已删除重点色：${target.name}"
                            deletingAccentIndex = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalDangerRed)
                    ) {
                        Text("删除")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deletingAccentIndex = null }) {
                        Text("取消", color = palette.secondaryText)
                    }
                }
            )
        }
    }

    if (showResetThemeConfirm) {
        AlertDialog(
            onDismissRequest = { showResetThemeConfirm = false },
            containerColor = palette.surface,
            title = { Text("重置配色确认", color = palette.primaryText, fontWeight = FontWeight.Bold) },
            text = {
                Text("确定要将所有自定义配色重置为默认方案（钛金米白）吗？", color = palette.secondaryText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        ThemeManager.applyCustomHexColors("#0A84FF", "#28C2B0", "#FFFFFF", context)
                        ThemeManager.setPreset(ThemePreset.TITANIUM_CREAM, context)
                        ThemeManager.setGlassEnabled(true, context)
                        ThemeManager.setGlassStrength(0.85f, context)
                        hex1 = "#0A84FF"
                        hex2 = "#28C2B0"
                        hex3 = "#FFFFFF"
                        feedbackMessage = "已重置为默认冰川白配色与光学玻璃参数"
                        showResetThemeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text("确认")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetThemeConfirm = false }) {
                    Text("取消", color = palette.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun HexColorInputRow(
    label: String,
    hexValue: String,
    onValueChange: (String) -> Unit
) {
    val palette = LocalThemePalette.current
    val previewColor = parseHexColor(hexValue) ?: palette.surfaceContainerHigh
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.dp, palette.borderHighlight, CircleShape)
        )
        OutlinedTextField(
            value = hexValue,
            onValueChange = onValueChange,
            label = { Text(label, fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TelemetryModuleHeader(
    title: String,
    categoryTag: String,
    primaryReadout: String,
    secondaryBadge: String
) {
    val palette = LocalThemePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = title, color = palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = categoryTag,
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = primaryReadout,
                color = palette.primaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = secondaryBadge,
            color = palette.secondaryText,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun InteractiveDistanceModule(rides: List<RideRecord>) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current
    val dayNames = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    val last7Days = remember(rides) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val dayMs = 86_400_000L
        (6 downTo 0).map { offset ->
            val start = todayStart - offset * dayMs
            val end = start + dayMs
            val dayCal = Calendar.getInstance().apply { timeInMillis = start }
            val label = if (offset == 0) "今天" else dayNames[dayCal.get(Calendar.DAY_OF_WEEK) - 1]
            val dist = rides.filter { it.startTime in start until end }.sumOf { it.distanceKm }.toFloat()
            label to dist
        }
    }

    var selectedDayIdx by remember { mutableStateOf<Int?>(null) }
    val total7d = last7Days.sumOf { it.second.toDouble() }
    val avg7d = total7d / 7.0
    val maxDay = last7Days.maxOfOrNull { it.second } ?: 0f
    val activeDays = last7Days.count { it.second > 0.05f }

    val activeIdx = selectedDayIdx
    val readout = if (activeIdx != null) {
        "${last7Days[activeIdx].first} · ${String.format(Locale.US, "%.2f", last7Days[activeIdx].second)} km"
    } else {
        "7日合计 ${String.format(Locale.US, "%.1f", total7d)} km"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(shape = RoundedCornerShape(22.dp), color = palette.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryModuleHeader(
            title = "总里程走势",
            categoryTag = "近 7 日",
            primaryReadout = readout,
            secondaryBadge = "$activeDays / 7 天"
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .pointerInput(last7Days) {
                    detectTapGestures(
                        onPress = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * 7).toInt().coerceIn(0, 6)
                            if (selectedDayIdx != idx) {
                                triggerHapticFeedback(context)
                                selectedDayIdx = idx
                            }
                            tryAwaitRelease()
                            selectedDayIdx = null
                        }
                    )
                }
                .pointerInput(last7Days) {
                    detectHorizontalDragGestures(
                        onDragEnd = { selectedDayIdx = null },
                        onDragCancel = { selectedDayIdx = null },
                        onHorizontalDrag = { change, _ ->
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * 7).toInt().coerceIn(0, 6)
                            if (selectedDayIdx != idx) {
                                triggerHapticFeedback(context)
                                selectedDayIdx = idx
                            }
                        }
                    )
                }
        ) {
            val maxVal = maxDay.coerceAtLeast(1f)
            val slotW = size.width / 7f
            val barW = (slotW * 0.48f).coerceAtLeast(8f)
            last7Days.forEachIndexed { idx, (_, km) ->
                val ratio = (km / maxVal).coerceIn(0.06f, 1f)
                val barH = size.height * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val isSelected = selectedDayIdx == idx || (selectedDayIdx == null && idx == 6)
                drawRoundRect(
                    color = if (isSelected) palette.accent else palette.accent.copy(alpha = 0.28f),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TelemetryMetricItem("7日日均", "${String.format(Locale.US, "%.1f", avg7d)} km")
            TelemetryMetricItem("单日最高", "${String.format(Locale.US, "%.1f", maxDay)} km")
            TelemetryMetricItem("活跃天数", "$activeDays / 7 天")
        }
    }
}

@Composable
private fun InteractiveSpeedModule(rides: List<RideRecord>) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current

    val summary = remember(rides) {
        val rawSpeeds = rides.flatMap { it.points }.map { it.speedKmh }.ifEmpty {
            rides.map { it.avgSpeedKmh.toFloat() }
        }
        val curve = resampleSeries(rawSpeeds, 40, 0f)
        val maxSpd = rawSpeeds.maxOrNull() ?: 0f
        val avgSpd = if (rawSpeeds.isEmpty()) 0f else rawSpeeds.average().toFloat()
        val highZone = if (rawSpeeds.isEmpty()) 0 else ((rawSpeeds.count { it >= 28f } * 100f) / rawSpeeds.size).roundToInt()
        SpeedTelemetrySummary(curve, maxSpd, avgSpd, highZone)
    }

    var touchFrac by remember { mutableStateOf<Float?>(null) }
    val activeVal = touchFrac?.let { sampleFloatSpline(summary.curve, it) } ?: summary.avgSpeed
    val zoneLabel = when {
        activeVal >= 38f -> "Z5 极限冲刺"
        activeVal >= 30f -> "Z4 阈值巡航"
        activeVal >= 22f -> "Z3 节奏耐力"
        activeVal >= 14f -> "Z2 有氧骑行"
        activeVal >= 4f -> "Z1 热身恢复"
        else -> "待机静止"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(shape = RoundedCornerShape(22.dp), color = palette.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryModuleHeader(
            title = "时速区间",
            categoryTag = zoneLabel,
            primaryReadout = "${String.format(Locale.US, "%.1f", activeVal)} km/h",
            secondaryBadge = "极速 ${String.format(Locale.US, "%.1f", summary.maxSpeed)} km/h"
        )

        InteractiveSplineCanvas(
            series = summary.curve,
            color = palette.accent,
            touchFraction = touchFrac,
            onTouchFractionChange = { next ->
                if (next != null && touchFrac == null) triggerHapticFeedback(context)
                touchFrac = next
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TelemetryMetricItem("Z1 恢复", "<14 km/h")
            TelemetryMetricItem("Z2 有氧", "14-22")
            TelemetryMetricItem("Z3 节奏", "22-30")
            TelemetryMetricItem("Z4 阈值", "30+ (${summary.highZonePct}%)")
        }
    }
}

@Composable
private fun InteractiveGForceModule(rides: List<RideRecord>) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current

    val summary = remember(rides) {
        val pts = rides.flatMap { it.points }
        val totalRaw = pts.map { it.totalG }.ifEmpty { listOf(1.0f) }
        val latRaw = pts.map { abs(it.gX) }.ifEmpty { listOf(0.0f) }
        val maxTotal = totalRaw.maxOrNull() ?: 1.0f
        val peakLat = latRaw.maxOrNull() ?: 0.0f
        val stableCount = totalRaw.count { abs(it - 1.0f) < 0.35f }
        val stabilityPct = ((stableCount * 100f) / totalRaw.size.coerceAtLeast(1)).roundToInt()
        GForceTelemetrySummary(
            totalGSeries = resampleSeries(totalRaw, 40, 1.0f),
            lateralGSeries = resampleSeries(latRaw, 40, 0f),
            maxTotalG = maxTotal,
            peakLatG = peakLat,
            shockStabilityPct = stabilityPct
        )
    }

    var touchFrac by remember { mutableStateOf<Float?>(null) }
    val activeG = touchFrac?.let { sampleFloatSpline(summary.totalGSeries, it) } ?: summary.maxTotalG

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(shape = RoundedCornerShape(22.dp), color = palette.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryModuleHeader(
            title = "G 值力学分布",
            categoryTag = "三轴遥测",
            primaryReadout = "${String.format(Locale.US, "%.2f", activeG)} G",
            secondaryBadge = "稳定度 ${summary.shockStabilityPct}%"
        )

        InteractiveSplineCanvas(
            series = summary.totalGSeries,
            color = palette.secondaryAccent,
            touchFraction = touchFrac,
            onTouchFractionChange = { next ->
                if (next != null && touchFrac == null) triggerHapticFeedback(context)
                touchFrac = next
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TelemetryMetricItem("最大合成G", "${String.format(Locale.US, "%.2f", summary.maxTotalG)} G")
            TelemetryMetricItem("峰值侧向G", "${String.format(Locale.US, "%.2f", summary.peakLatG)} G")
            TelemetryMetricItem("平稳占比", "${summary.shockStabilityPct}%")
        }
    }
}

@Composable
private fun InteractiveElevationModule(rides: List<RideRecord>) {
    val context = LocalContext.current
    val palette = LocalThemePalette.current

    val summary = remember(rides) {
        val pts = rides.flatMap { it.points }
        val altRaw = pts.map { it.altitude.toFloat() }.ifEmpty { listOf(0f) }
        val totalClimb = rides.sumOf { it.elevationGainM }
        val totalHours = (rides.sumOf { it.durationSeconds } / 3600.0).coerceAtLeast(0.01)
        val vam = if (totalClimb <= 0.0) 0 else (totalClimb / totalHours).roundToInt()
        val slopes = if (altRaw.size >= 2) {
            (1 until altRaw.size).map { i -> ((altRaw[i] - altRaw[i - 1]) * 2f).coerceIn(-25f, 25f) }
        } else {
            listOf(0f)
        }
        val maxSlope = slopes.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        ElevationTelemetrySummary(
            altProfile = resampleSeries(altRaw, 40, 0f),
            slopeValues = resampleSeries(slopes, 40, 0f),
            totalClimbM = totalClimb,
            maxSlopePct = maxSlope,
            vamMetersPerHour = vam
        )
    }

    var touchFrac by remember { mutableStateOf<Float?>(null) }
    val activeAlt = touchFrac?.let { sampleFloatSpline(summary.altProfile, it) } ?: (summary.altProfile.lastOrNull() ?: 0f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(shape = RoundedCornerShape(22.dp), color = palette.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryModuleHeader(
            title = "海拔爬升分析",
            categoryTag = "累计爬升",
            primaryReadout = "${String.format(Locale.US, "%.0f", activeAlt)} m",
            secondaryBadge = "+${String.format(Locale.US, "%.0f", summary.totalClimbM)} m"
        )

        InteractiveSplineCanvas(
            series = summary.altProfile,
            color = palette.accent,
            touchFraction = touchFrac,
            onTouchFractionChange = { next ->
                if (next != null && touchFrac == null) triggerHapticFeedback(context)
                touchFrac = next
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TelemetryMetricItem("总爬升", "+${String.format(Locale.US, "%.0f", summary.totalClimbM)} m")
            TelemetryMetricItem("最大坡度", "${String.format(Locale.US, "%.1f", summary.maxSlopePct)}%")
            TelemetryMetricItem("爬升率 VAM", "${summary.vamMetersPerHour} m/h")
        }
    }
}

@Composable
private fun InteractiveSplineCanvas(
    series: List<Float>,
    color: Color,
    touchFraction: Float?,
    onTouchFractionChange: (Float?) -> Unit
) {
    val palette = LocalThemePalette.current
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp)
            .pointerInput(series) {
                detectTapGestures(
                    onPress = { offset ->
                        onTouchFractionChange((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                        tryAwaitRelease()
                        onTouchFractionChange(null)
                    }
                )
            }
            .pointerInput(series) {
                detectHorizontalDragGestures(
                    onDragEnd = { onTouchFractionChange(null) },
                    onDragCancel = { onTouchFractionChange(null) },
                    onHorizontalDrag = { change, _ ->
                        onTouchFractionChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                )
            }
    ) {
        if (series.size < 2) return@Canvas
        val minVal = series.minOrNull() ?: 0f
        val maxVal = (series.maxOrNull() ?: 1f).let { if (it - minVal < 0.01f) minVal + 1f else it }
        val span = (maxVal - minVal).coerceAtLeast(0.01f)
        val w = size.width
        val h = size.height

        fun toY(v: Float): Float {
            val norm = ((v - minVal) / span).coerceIn(0f, 1f)
            return h - norm * (h - 20f) - 10f
        }

        val linePath = Path()
        val fillPath = Path()
        for (i in 0..80) {
            val f = i / 80f
            val x = f * w
            val y = toY(sampleFloatSpline(series, f))
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), 0f, h)
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        touchFraction?.let { frac ->
            val mx = (frac * w).coerceIn(0f, w)
            val my = toY(sampleFloatSpline(series, frac))
            drawLine(
                color = palette.primaryText.copy(alpha = 0.3f),
                start = Offset(mx, 0f),
                end = Offset(mx, h),
                strokeWidth = 1.4f
            )
            drawCircle(color = color.copy(alpha = 0.3f), radius = 9f, center = Offset(mx, my))
            drawCircle(color = color, radius = 4.5f, center = Offset(mx, my))
        }
    }
}

@Composable
private fun TelemetryMetricItem(label: String, value: String) {
    val palette = LocalThemePalette.current
    Column {
        Text(text = label, color = palette.secondaryText, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = palette.primaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun SymmetricHeaderButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceContainerHigh.copy(alpha = 0.85f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, color = palette.primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileStatItem(
    label: String,
    value: String,
    accentColor: Color,
    solidBg: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (solidBg) Color.Black.copy(alpha = 0.38f) else palette.surfaceContainerHigh.copy(alpha = 0.72f)
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = if (solidBg) Color.White else accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (solidBg) Color.White.copy(alpha = 0.78f) else palette.secondaryText,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}
