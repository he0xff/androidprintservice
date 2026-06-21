package com.example.m7400usbprint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.m7400usbprint.model.BuiltInDrivers
import com.example.m7400usbprint.model.DriverProfile
import com.example.m7400usbprint.ui.components.AppCard
import com.example.m7400usbprint.ui.components.BadgeIcon
import com.example.m7400usbprint.ui.components.InfoPill
import com.example.m7400usbprint.ui.components.PrimaryButton
import com.example.m7400usbprint.ui.components.SecondaryButton
import com.example.m7400usbprint.ui.theme.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverSelectionSheet(
    selectedDriver: DriverProfile,
    onDismiss: () -> Unit,
    onConfirm: (driverId: String, remember: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rememberDriver by remember { mutableStateOf(true) }
    var selectedDriverId by remember(selectedDriver.id) { mutableStateOf(selectedDriver.id) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(text = "选择打印驱动", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "联想 M7400 Pro 可先按 Brother DCP 系列兼容模式逐个测试。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
            Column(
                modifier = Modifier.padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BuiltInDrivers.all.forEach { driver ->
                    DriverProfileCard(
                        driver = driver,
                        selected = driver.id == selectedDriverId,
                        onClick = { selectedDriverId = driver.id },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = rememberDriver,
                    onCheckedChange = { rememberDriver = it },
                    colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary),
                )
                Text(
                    text = "记住此驱动，下次自动使用",
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SecondaryButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = "确定",
                    onClick = { onConfirm(selectedDriverId, rememberDriver) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsbConnectionSheet(
    notice: String?,
    onDismiss: () -> Unit,
    onCheckConnection: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(text = "连接打印机", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "请使用 USB OTG 数据线连接手机和 Lenovo M7400 Pro。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
            UsbGuideGraphic(modifier = Modifier.padding(top = 20.dp))
            Column(
                modifier = Modifier.padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StepText(index = "1", text = "打开打印机电源，并确认装有 A4 纸。")
                StepText(index = "2", text = "连接 USB-C OTG 转接线和打印机 USB 数据线。")
                StepText(index = "3", text = "系统询问 USB 权限时，点击“允许”。")
            }
            if (notice != null) {
                AppCard(
                    modifier = Modifier.padding(top = 16.dp),
                    containerColor = AppColors.WarningSoft,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Text(
                        text = notice,
                        color = AppColors.Warning,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SecondaryButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = "检测连接",
                    onClick = onCheckConnection,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DriverProfileCard(
    driver: DriverProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(
        modifier = modifier.clickable(onClick = onClick),
        containerColor = if (selected) AppColors.PrimarySoft.copy(alpha = 0.32f) else AppColors.Surface,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(AppColors.Primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(AppColors.White, CircleShape),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = driver.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (driver.id == BuiltInDrivers.brotherDcp7030.id) "推荐先试" else "备用兼容项",
                        color = AppColors.Primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = "生成 Brother DCP 兼容 USB 打印数据，不需要安装 Brother 官方应用。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoPill(text = driver.paper)
                InfoPill(text = "${driver.resolutionDpi} DPI")
                InfoPill(text = driver.protocol)
                InfoPill(text = driver.colorMode)
            }
        }
    }
}

@Composable
private fun UsbGuideGraphic(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .border(BorderStroke(1.dp, AppColors.Line), RoundedCornerShape(16.dp))
            .background(AppColors.PrimarySoft.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val y = size.height * 0.52f
            drawLine(
                color = AppColors.Primary,
                start = Offset(size.width * 0.28f, y),
                end = Offset(size.width * 0.72f, y),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = AppColors.Primary,
                start = Offset(size.width * 0.46f, y),
                end = Offset(size.width * 0.54f, y - 18.dp.toPx()),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(width = 52.dp, height = 84.dp)
                .border(2.dp, AppColors.Neutral.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .background(AppColors.White, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(7.dp)
                    .background(AppColors.Line, CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(width = 64.dp, height = 78.dp)
                .border(2.dp, AppColors.Neutral.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .background(AppColors.White, RoundedCornerShape(10.dp)),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(9.dp)
                    .size(7.dp)
                    .background(Color(0xFF36A269), CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .size(width = 42.dp, height = 18.dp)
                    .border(1.dp, AppColors.Primary.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
            )
        }
    }
}

@Composable
private fun StepText(index: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(AppColors.PrimarySoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index,
                color = AppColors.Primary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, color = AppColors.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}
