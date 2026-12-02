package com.example.m7400usbprint.ui

import androidx.compose.runtime.Composable
import com.example.m7400usbprint.model.M7400UiState
import com.example.m7400usbprint.model.PrintUiState
import com.example.m7400usbprint.model.SelectedFile
import com.example.m7400usbprint.ui.screens.DriverSelectionSheet
import com.example.m7400usbprint.ui.screens.ErrorScreen
import com.example.m7400usbprint.ui.screens.FileSelectedScreen
import com.example.m7400usbprint.ui.screens.HomeEmptyScreen
import com.example.m7400usbprint.ui.screens.PrintingScreen
import com.example.m7400usbprint.ui.screens.SuccessScreen
import com.example.m7400usbprint.ui.screens.UsbConnectionSheet
import com.example.m7400usbprint.ui.screens.WordRouteScreen
import com.example.m7400usbprint.ui.theme.M7400Theme

@Composable
fun M7400PrintApp(
    uiState: M7400UiState,
    onPickFile: () -> Unit,
    onOpenExternal: (SelectedFile) -> Unit,
    onAuthorizePrinter: () -> Unit,
    onOpenPrintSettings: () -> Unit,
    onShowDriverSheet: () -> Unit,
    onDismissDriverSheet: () -> Unit,
    onConfirmDriver: (driverId: String, remember: Boolean) -> Unit,
    onCopiesChange: (Int) -> Unit,
    onStartPrint: () -> Unit,
    onDismissUsbSheet: () -> Unit,
    onCheckUsbConnection: () -> Unit,
    onCancelPrinting: () -> Unit,
    onRetryConnection: () -> Unit,
    onDone: () -> Unit,
    onPrintAgain: () -> Unit,
) {
    M7400Theme {
        when (val screen = uiState.screen) {
            PrintUiState.HomeEmpty -> HomeEmptyScreen(onPickFile = onPickFile, onAuthorizePrinter = onAuthorizePrinter, onOpenPrintSettings = onOpenPrintSettings)
            is PrintUiState.FileSelected -> FileSelectedScreen(
                file = screen.file,
                settings = screen.settings,
                onPickFile = onPickFile,
                onDriverClick = onShowDriverSheet,
                onCopiesChange = onCopiesChange,
                onStartPrint = onStartPrint,
            )
            is PrintUiState.WordRoute -> WordRouteScreen(
                file = screen.file,
                onPickFile = onPickFile,
                onOpenExternal = onOpenExternal,
                onAuthorizePrinter = onAuthorizePrinter,
                onOpenPrintSettings = onOpenPrintSettings,
            )
            is PrintUiState.WaitingForUsb -> FileSelectedScreen(
                file = screen.job.file,
                settings = screen.job.settings,
                onPickFile = onPickFile,
                onDriverClick = onShowDriverSheet,
                onCopiesChange = onCopiesChange,
                onStartPrint = onStartPrint,
            )
            is PrintUiState.Printing -> PrintingScreen(
                progress = screen.progress,
                onCancel = onCancelPrinting,
            )
            is PrintUiState.Success -> SuccessScreen(
                summary = screen.summary,
                onDone = onDone,
                onPrintAgain = onPrintAgain,
            )
            is PrintUiState.Error -> ErrorScreen(
                code = screen.code,
                message = screen.message,
                onRetry = onRetryConnection,
                onDone = onDone,
            )
        }

        if (uiState.showDriverSheet) {
            DriverSelectionSheet(
                selectedDriver = uiState.settings.driver,
                onDismiss = onDismissDriverSheet,
                onConfirm = onConfirmDriver,
            )
        }

        if (uiState.showUsbSheet) {
            UsbConnectionSheet(
                notice = uiState.usbNotice,
                onDismiss = onDismissUsbSheet,
                onCheckConnection = onCheckUsbConnection,
            )
        }
    }
}
