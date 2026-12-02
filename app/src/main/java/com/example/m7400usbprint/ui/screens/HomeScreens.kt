package com.example.m7400usbprint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.m7400usbprint.model.PrintSettings
import com.example.m7400usbprint.model.SelectedFile
import com.example.m7400usbprint.ui.components.AppCard
import com.example.m7400usbprint.ui.components.AppTopBar
import com.example.m7400usbprint.ui.components.FilePickerCard
import com.example.m7400usbprint.ui.components.PrimaryButton
import com.example.m7400usbprint.ui.components.PrintSettingsCard
import com.example.m7400usbprint.ui.components.SelectedFileCard
import com.example.m7400usbprint.ui.components.StatusCard
import com.example.m7400usbprint.ui.theme.AppColors

@Composable
fun HomeEmptyScreen(
    onPickFile: () -> Unit,
    onAuthorizePrinter: () -> Unit,
    onOpenPrintSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        AppTopBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusCard()
            FilePickerCard(onPickFile = onPickFile)
            PrimaryButton(text = "授权 USB 打印机", onClick = onAuthorizePrinter, modifier = Modifier.fillMaxWidth())
            PrimaryButton(text = "打开系统打印设置", onClick = onOpenPrintSettings, modifier = Modifier.fillMaxWidth())
        }
        PrimaryButton(
            text = "选择文件后打印",
            onClick = onPickFile,
            enabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
        )
    }
}

@Composable
fun FileSelectedScreen(
    file: SelectedFile,
    settings: PrintSettings,
    onPickFile: () -> Unit,
    onDriverClick: () -> Unit,
    onCopiesChange: (Int) -> Unit,
    onStartPrint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        AppTopBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusCard()
            SelectedFileCard(file = file, onReplace = onPickFile)
            PrintSettingsCard(
                settings = settings,
                onDriverClick = onDriverClick,
                onCopiesChange = onCopiesChange,
            )
            Text(
                text = "将使用 ${settings.paper}、${settings.driver.resolutionDpi} DPI、${settings.driver.colorMode}、${settings.driver.duplex}模式打印。",
                color = AppColors.Muted,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        PrimaryButton(
            text = "开始打印",
            onClick = onStartPrint,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
        )
    }
}

@Composable
fun WordRouteScreen(
    file: SelectedFile,
    onPickFile: () -> Unit,
    onOpenExternal: (SelectedFile) -> Unit,
    onAuthorizePrinter: () -> Unit,
    onOpenPrintSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        AppTopBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusCard()
            SelectedFileCard(file = file, onReplace = onPickFile)
            AppCard(containerColor = AppColors.WarningSoft) {
                Text(
                    text = "Word 需要排版引擎处理。为保证字体、分页和表格正确，请通过 WPS 或 Microsoft Word 调用本打印服务。",
                    color = AppColors.Warning,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                )
            }
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(text = "使用文档应用继续", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "先授权 USB 打印机，并在系统打印设置中启用 M7400 USB 打印。然后在 WPS 中打开文档并选择打印机。",
                        color = AppColors.Muted,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    PrimaryButton(
                        text = "授权 USB 打印机",
                        onClick = onAuthorizePrinter,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryButton(
                        text = "打开系统打印设置",
                        onClick = onOpenPrintSettings,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryButton(
                        text = "使用 WPS / Word 打开",
                        onClick = { onOpenExternal(file) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "PDF 和图片可在本 App 内直接打印",
                        color = AppColors.Muted,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
