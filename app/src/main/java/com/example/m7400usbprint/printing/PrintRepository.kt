package com.example.m7400usbprint.printing

import com.example.m7400usbprint.model.PendingPrintJob
import com.example.m7400usbprint.model.PrintProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface PrintRepository {
    fun submit(job: PendingPrintJob, usbDeviceName: String? = null): Flow<PrintProgress>
}

class FakePrintRepository : PrintRepository {
    override fun submit(job: PendingPrintJob, usbDeviceName: String?): Flow<PrintProgress> = flow {
        val total = job.totalPages.coerceAtLeast(1)
        emit(
            PrintProgress(
                currentPage = 0,
                totalPages = total,
                percent = 8,
                stage = "正在准备打印数据",
            ),
        )
        delay(450)

        for (page in 1..total) {
            val percent = (page * 92 / total + 8).coerceAtMost(96)
            emit(
                PrintProgress(
                    currentPage = page,
                    totalPages = total,
                    percent = percent,
                    stage = "正在发送第 ${page} 页",
                ),
            )
            delay(420)
        }

        emit(
            PrintProgress(
                currentPage = total,
                totalPages = total,
                percent = 100,
                stage = "正在确认任务已发送",
            ),
        )
        delay(350)
    }
}
