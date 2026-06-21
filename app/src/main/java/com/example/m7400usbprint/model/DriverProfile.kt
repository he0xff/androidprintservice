package com.example.m7400usbprint.model

data class DriverProfile(
    val id: String,
    val name: String,
    val protocol: String,
    val resolutionDpi: Int,
    val paper: String,
    val colorMode: String,
    val duplex: String,
)

object BuiltInDrivers {
    val brotherDcp7030 = DriverProfile(
        id = "brother-dcp-7030-pjl-pcl-raster",
        name = "Brother DCP-7030 兼容驱动",
        protocol = "PJL/PCL Raster",
        resolutionDpi = 300,
        paper = "A4",
        colorMode = "黑白",
        duplex = "单面",
    )

    val brotherDcp7040 = brotherDcp7030.copy(
        id = "brother-dcp-7040-pjl-pcl-raster",
        name = "Brother DCP-7040 兼容驱动",
    )

    val brotherDcp7055 = brotherDcp7030.copy(
        id = "brother-dcp-7055-pjl-pcl-raster",
        name = "Brother DCP-7055 兼容驱动",
    )

    val brotherDcp7080 = brotherDcp7030.copy(
        id = "brother-dcp-7080-pjl-pcl-raster",
        name = "Brother DCP-7080 兼容驱动",
    )

    val all = listOf(
        brotherDcp7030,
        brotherDcp7040,
        brotherDcp7055,
        brotherDcp7080,
    )
}
