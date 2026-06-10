package com.example.muq.di

import android.content.Context
import com.example.muq.data.repository.MockBrewingRepositoryImpl
import com.example.muq.data.repository.MockDeviceRepositoryImpl
import com.example.muq.domain.repository.BrewingRepository
import com.example.muq.domain.repository.DeviceRepository
import com.example.muq.domain.usecase.ConnectToDeviceUseCase
import com.example.muq.domain.usecase.DisconnectFromDeviceUseCase
import com.example.muq.domain.usecase.ObserveBrewingStateUseCase
import com.example.muq.domain.usecase.ObserveConnectedDeviceUseCase
import com.example.muq.domain.usecase.ScanForDevicesUseCase
import com.example.muq.domain.usecase.SetTargetTemperatureUseCase
import com.example.muq.domain.usecase.StartHeatingUseCase
import com.example.muq.domain.usecase.StopHeatingUseCase

/**
 * Manual dependency container.
 * Replace mock repositories with real Bluetooth implementations later.
 */
class AppContainer(context: Context) {

    val applicationContext = context.applicationContext

    private val deviceRepository: DeviceRepository by lazy {
        MockDeviceRepositoryImpl()
    }

    private val brewingRepository: BrewingRepository by lazy {
        MockBrewingRepositoryImpl()
    }

    val scanForDevicesUseCase: ScanForDevicesUseCase by lazy {
        ScanForDevicesUseCase(deviceRepository)
    }

    val connectToDeviceUseCase: ConnectToDeviceUseCase by lazy {
        ConnectToDeviceUseCase(deviceRepository)
    }

    val disconnectFromDeviceUseCase: DisconnectFromDeviceUseCase by lazy {
        DisconnectFromDeviceUseCase(deviceRepository)
    }

    val observeConnectedDeviceUseCase: ObserveConnectedDeviceUseCase by lazy {
        ObserveConnectedDeviceUseCase(deviceRepository)
    }

    val observeBrewingStateUseCase: ObserveBrewingStateUseCase by lazy {
        ObserveBrewingStateUseCase(brewingRepository)
    }

    val setTargetTemperatureUseCase: SetTargetTemperatureUseCase by lazy {
        SetTargetTemperatureUseCase(brewingRepository)
    }

    val startHeatingUseCase: StartHeatingUseCase by lazy {
        StartHeatingUseCase(brewingRepository)
    }

    val stopHeatingUseCase: StopHeatingUseCase by lazy {
        StopHeatingUseCase(brewingRepository)
    }
}
