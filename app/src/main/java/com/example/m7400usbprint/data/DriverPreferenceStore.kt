package com.example.m7400usbprint.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.m7400usbprint.model.BuiltInDrivers
import com.example.m7400usbprint.model.DriverProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.driverDataStore by preferencesDataStore(name = "driver_settings")

class DriverPreferenceStore(private val context: Context) {
    private val driverKey = stringPreferencesKey("selected_driver_id")

    val selectedDriver: Flow<DriverProfile> = context.driverDataStore.data.map { prefs ->
        when (prefs[driverKey]) {
            in BuiltInDrivers.all.map { it.id } -> {
                BuiltInDrivers.all.first { it.id == prefs[driverKey] }
            }
            "brother-dcp-7080-pjl-hbp" -> BuiltInDrivers.brotherDcp7030
            else -> BuiltInDrivers.brotherDcp7030
        }
    }

    suspend fun saveDriver(profile: DriverProfile) {
        context.driverDataStore.edit { prefs ->
            prefs[driverKey] = profile.id
        }
    }
}
