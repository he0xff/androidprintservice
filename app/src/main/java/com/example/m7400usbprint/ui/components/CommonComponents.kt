package com.example.m7400usbprint.ui.components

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.m7400usbprint.model.PrintSettings
import com.example.m7400usbprint.model.SelectedFile
import com.example.m7400usbprint.ui.theme.AppColors

@Composable
fun AppTopBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "M7400 USB 打印",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "☼",
            color = AppColors.Muted,
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.size(36.dp),
        )
    }
}

@Composable
fun StatusCard(
    title: String = "打印机未连接",
    subtitle: String = "选择文件后，打印时会提示连接 USB",
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BadgeIcon(
                label = "▣",
                background = AppColors.SurfaceAlt,
                content = AppColors.Neutral,
                size = 44.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = subtitle,
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(text = "›", color = AppColors.Muted, fontSize = 28.sp)
        }
    }
}

@Composable
fun FilePickerCard(onPickFile: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .dashedBorder(AppColors.Line, 14.dp)
                .padding(horizontal = 18.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BadgeIcon(
                label = "□",
                background = AppColors.PrimarySoft,
                content = AppColors.Primary,
                size = 56.dp,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(text = "选择要打印的文件", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "支持 PDF、JPG、PNG、WebP。Word 文档可通过 WPS 或 Word 调用本打印服务。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            PrimaryButton(
                text = "选择文件",
                onClick = onPickFile,
                modifier = Modifier.width(148.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
fun SelectedFileCard(file: SelectedFile, onReplace: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BadgeIcon(
                label = file.kind.badge,
                background = AppColors.PrimarySoft,
                content = AppColors.Primary,
                size = 48.dp,
                fontSize = 11,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val pages = file.pageCount?.let { " · ${it} 页" }.orEmpty()
                Text(
                    text = "${file.kind.label} · ${file.sizeLabel}$pages",
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButtonLike(text = "更换", onClick = onReplace)
        }
    }
}

@Composable
fun PrintSettingsCard(
    settings: PrintSettings,
    onDriverClick: () -> Unit,
    onCopiesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier, contentPadding = PaddingValues(0.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "打印设置",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "基础模式",
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            SettingsRow("打印驱动", settings.driver.name, onClick = onDriverClick)
            SettingsRow("纸张", settings.paper)
            SettingsRow("方向", settings.orientation)
            SettingsRow("打印范围", settings.pageRange)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "份数",
                    color = AppColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                StepperButton(text = "−", onClick = { onCopiesChange(-1) }, enabled = settings.copies > 1)
                Text(
                    text = settings.copies.toString(),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(42.dp),
                )
                StepperButton(text = "+", onClick = { onCopiesChange(1) }, enabled = settings.copies < 99)
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.Primary,
            disabledContainerColor = Color(0xFFA7B6DC),
        ),
        contentPadding = contentPadding,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, AppColors.Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Primary),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    containerColor: Color = AppColors.Surface,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, AppColors.Line.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun BadgeIcon(
    label: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    fontSize: Int = 18,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = content,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun InfoPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.SurfaceAlt)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(text = text, color = AppColors.Muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SettingsRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = AppColors.Muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.3f),
            textAlign = TextAlign.End,
        )
        if (onClick != null) {
            Text(text = "›", color = AppColors.Muted, fontSize = 24.sp)
        }
    }
    HorizontalDivider(color = AppColors.Line.copy(alpha = 0.6f), thickness = 0.7.dp)
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit, enabled: Boolean) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .border(1.dp, AppColors.Line, CircleShape)
            .background(AppColors.White)
            .then(
                if (enabled) {
                    Modifier
                } else {
                    Modifier.background(AppColors.SurfaceAlt, CircleShape)
                },
            )
            .padding(0.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextButtonLike(
            text = text,
            onClick = onClick,
            enabled = enabled,
            color = AppColors.Muted,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
fun TextButtonLike(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = AppColors.Primary,
) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProgressRing(percent: Int, color: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(132.dp)) {
            drawCircle(
                color = AppColors.Line.copy(alpha = 0.55f),
                style = Stroke(width = 12.dp.toPx()),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = percent.coerceIn(0, 100) * 3.6f,
                useCenter = false,
                style = Stroke(width = 12.dp.toPx()),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${percent.coerceIn(0, 100)}%",
                style = MaterialTheme.typography.titleLarge,
                fontSize = 28.sp,
            )
            Text(text = "任务进度", color = AppColors.Muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

fun Modifier.dashedBorder(color: Color, cornerRadius: Dp): Modifier = drawBehind {
    val stroke = Stroke(
        width = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
    )
    drawRoundRect(
        color = color,
        style = stroke,
        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
    )
}
