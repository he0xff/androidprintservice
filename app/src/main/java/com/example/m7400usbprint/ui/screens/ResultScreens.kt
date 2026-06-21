package com.example.m7400usbprint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import com.example.m7400usbprint.model.PrintErrorCode
import com.example.m7400usbprint.model.PrintProgress
import com.example.m7400usbprint.model.PrintSummary
import com.example.m7400usbprint.ui.components.AppCard
import com.example.m7400usbprint.ui.components.BadgeIcon
import com.example.m7400usbprint.ui.components.PrimaryButton
import com.example.m7400usbprint.ui.components.ProgressRing
import com.example.m7400usbprint.ui.components.SecondaryButton
import com.example.m7400usbprint.ui.theme.AppColors

@Composable
fun PrintingScreen(
    progress: PrintProgress,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(64.dp))
        BadgeIcon(
            label = "▤",
            background = AppColors.PrimarySoft,
            content = AppColors.Primary,
            size = 58.dp,
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = "正在打印", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Brother DCP-7030 兼容模式",
            color = AppColors.Muted,
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(modifier = Modifier.height(42.dp))
        ProgressRing(percent = progress.percent, color = AppColors.Primary)
        Spacer(modifier = Modifier.height(36.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = progress.stage,
                color = AppColors.Muted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${progress.currentPage.coerceAtMost(progress.totalPages)} / ${progress.totalPages}",
                color = AppColors.Muted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress.fraction },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = AppColors.Primary,
            trackColor = AppColors.Line.copy(alpha = 0.6f),
        )
        AppCard(
            modifier = Modifier.padding(top = 24.dp),
            containerColor = AppColors.SurfaceAlt,
        ) {
            Text(
                text = "请保持手机与打印机连接。数据发送完成前，不要拔出 USB 线或关闭 OTG。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .height(54.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, AppColors.Danger.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Danger),
        ) {
            Text(text = "取消打印", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SuccessScreen(
    summary: PrintSummary,
    onDone: () -> Unit,
    onPrintAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(78.dp))
        BadgeIcon(
            label = "✓",
            background = AppColors.SuccessSoft,
            content = AppColors.Success,
            size = 68.dp,
            fontSize = 28,
        )
        Spacer(modifier = Modifier.height(22.dp))
        Text(text = "打印任务已发送", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "数据已成功发送到 Lenovo M7400 Pro，请等待打印机完成出纸。",
            color = AppColors.Muted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(modifier = Modifier.height(44.dp))
        SummaryCard(summary)
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            text = "完成",
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = "再次打印",
            onClick = onPrintAgain,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 24.dp),
        )
    }
}

@Composable
fun ErrorScreen(
    code: PrintErrorCode,
    message: String,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(78.dp))
        BadgeIcon(
            label = "!",
            background = AppColors.DangerSoft,
            content = AppColors.Danger,
            size = 68.dp,
            fontSize = 30,
        )
        Spacer(modifier = Modifier.height(22.dp))
        Text(text = errorTitle(code), style = MaterialTheme.typography.titleLarge)
        Text(
            text = message,
            color = AppColors.Muted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(modifier = Modifier.height(44.dp))
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryRow("已发送", if (code == PrintErrorCode.USB_DISCONNECTED) "3 / 8 页" else "--")
                SummaryRow("错误代码", code.name)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            text = "重新连接",
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
        )
        SecondaryButton(
            text = "返回首页",
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun SummaryCard(summary: PrintSummary) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryRow("文件", summary.fileName)
            SummaryRow("页数", "${summary.pages} 页")
            SummaryRow("驱动", summary.driverName)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = AppColors.Muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.6f),
        )
    }
}

private fun errorTitle(code: PrintErrorCode): String {
    return when (code) {
        PrintErrorCode.USB_DISCONNECTED -> "USB 连接已断开"
        PrintErrorCode.USB_PERMISSION_DENIED -> "USB 授权未通过"
        PrintErrorCode.NO_USB_PRINTER -> "未发现打印机"
        PrintErrorCode.PRINT_FAILED -> "打印发送失败"
        PrintErrorCode.CANCELLED -> "打印已取消"
    }
}
