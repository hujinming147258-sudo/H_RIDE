package com.liquidvelo.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.liquidvelo.app.data.RideRepository
import com.liquidvelo.app.model.RideRecord
import com.liquidvelo.app.theme.LocalThemePalette
import com.liquidvelo.app.theme.SignalDangerRed
import com.liquidvelo.app.theme.glassPanel
import com.liquidvelo.app.ui.components.ElevationChart
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    repository: RideRepository,
    onModalVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalThemePalette.current
    val rides by repository.ridesFlow.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var editingRide by remember { mutableStateOf<RideRecord?>(null) }
    var selectedRideDetail by remember { mutableStateOf<RideRecord?>(null) }
    var rideToDelete by remember { mutableStateOf<RideRecord?>(null) }

    val hasActiveModal = editingRide != null || selectedRideDetail != null || rideToDelete != null
    LaunchedEffect(hasActiveModal) {
        onModalVisibilityChanged(hasActiveModal)
    }

    val filteredRides = remember(rides, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) rides else rides.filter { it.title.contains(q, ignoreCase = true) }
    }

    val totalDistance = remember(rides) { rides.sumOf { it.distanceKm } }
    val maxSpeed = remember(rides) { rides.maxOfOrNull { it.maxSpeedKmh } ?: 0.0 }
    val maxG = remember(rides) { rides.maxOfOrNull { it.maxGForce } ?: 1.0f }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "骑行数据管理",
                    color = palette.primaryText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(shape = RoundedCornerShape(18.dp), color = palette.surface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "搜索",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "搜索骑行记录...",
                                color = palette.secondaryText.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.primaryText,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "清除",
                            tint = palette.secondaryText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                        .padding(vertical = 16.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HistoryStatCol(label = "总记录", value = "${rides.size} 次")
                    HistoryStatCol(
                        label = "累计距离",
                        value = "${String.format(Locale.US, "%.1f", totalDistance)} km",
                        isHighlight = true
                    )
                    HistoryStatCol(
                        label = "极速",
                        value = String.format(Locale.US, "%.1f km/h", maxSpeed)
                    )
                    HistoryStatCol(
                        label = "历史最大G",
                        value = "${String.format(Locale.US, "%.2f", maxG)} G"
                    )
                }
            }

            item {
                Text(
                    text = "近期骑行记录 (${filteredRides.size})",
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (filteredRides.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                            .padding(vertical = 42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "未找到骑行数据",
                            color = palette.secondaryText,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(filteredRides, key = { it.id }) { record ->
                    RideRecordCard(
                        record = record,
                        onClick = { selectedRideDetail = record },
                        onRename = { editingRide = record },
                        onDelete = { rideToDelete = record }
                    )
                }
            }
        }

        editingRide?.let { record ->
            RenameDialog(
                currentTitle = record.title,
                onDismiss = { editingRide = null },
                onConfirm = { newTitle ->
                    if (newTitle.isNotBlank()) {
                        repository.renameRide(record.id, newTitle)
                    }
                    editingRide = null
                }
            )
        }

        rideToDelete?.let { record ->
            AlertDialog(
                onDismissRequest = { rideToDelete = null },
                containerColor = palette.surface,
                title = {
                    Text(
                        text = "删除骑行记录",
                        color = palette.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "确定要永久删除「${record.title}」吗？此操作无法撤销。",
                        color = palette.secondaryText
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            repository.deleteRide(record.id)
                            rideToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SignalDangerRed)
                    ) {
                        Text("确认删除")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { rideToDelete = null }) {
                        Text("取消", color = palette.secondaryText)
                    }
                }
            )
        }

        selectedRideDetail?.let { record ->
            RideDetailView(
                record = record,
                onClose = { selectedRideDetail = null }
            )
        }
    }
}

@Composable
private fun HistoryStatCol(
    label: String,
    value: String,
    isHighlight: Boolean = false
) {
    val palette = LocalThemePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = if (isHighlight) palette.accent else palette.primaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = palette.secondaryText,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun RideRecordCard(
    record: RideRecord,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalThemePalette.current
    val dateStr = remember(record.startTime) {
        SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA).format(Date(record.startTime))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    color = palette.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dateStr,
                    color = palette.secondaryText,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRename, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "重命名",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除",
                        tint = SignalDangerRed.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricItem(label = "距离", value = "${String.format(Locale.US, "%.2f", record.distanceKm)} km")
            MetricItem(label = "均速", value = String.format(Locale.US, "%.1f km/h", record.avgSpeedKmh))
            MetricItem(label = "爬升", value = "+${String.format(Locale.US, "%.0f", record.elevationGainM)} m")
            MetricItem(label = "最大 G", value = "${String.format(Locale.US, "%.2f", record.maxGForce)} G")
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    val palette = LocalThemePalette.current
    Column {
        Text(
            text = label,
            color = palette.secondaryText,
            fontSize = 11.sp
        )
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
private fun RenameDialog(
    currentTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = LocalThemePalette.current
    var text by remember(currentTitle) { mutableStateOf(currentTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = "重命名记录",
                color = palette.primaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                )
            ) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = palette.secondaryText)
            }
        }
    )
}

@Composable
private fun RideDetailView(
    record: RideRecord,
    onClose: () -> Unit
) {
    val palette = LocalThemePalette.current
    val dateStr = remember(record.startTime) {
        SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA).format(Date(record.startTime))
    }
    val hours = record.durationSeconds / 3600L
    val minutes = (record.durationSeconds % 3600L) / 60L
    val seconds = record.durationSeconds % 60L
    val durationStr = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        color = palette.primaryText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$dateStr · $durationStr",
                        color = palette.secondaryText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceContainerHigh)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = palette.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(shape = RoundedCornerShape(20.dp), color = palette.surface)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricItem("距离", "${String.format(Locale.US, "%.2f", record.distanceKm)} km")
                MetricItem("均速", String.format(Locale.US, "%.1f km/h", record.avgSpeedKmh))
                MetricItem("极速", String.format(Locale.US, "%.1f km/h", record.maxSpeedKmh))
                MetricItem("最大 G", "${String.format(Locale.US, "%.2f", record.maxGForce)} G")
            }

            ElevationChart(
                points = record.points,
                elevationGainM = record.elevationGainM
            )
        }
    }
}
