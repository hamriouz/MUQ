package com.example.muq.di

import android.content.Context
import com.example.muq.data.local.datasource.LocalDataSource
import com.example.muq.data.remote.api.FakeMuqApiService
import com.example.muq.data.remote.datasource.RemoteDataSource
import com.example.muq.data.repository.ExampleRepositoryImpl
import com.example.muq.domain.repository.ExampleRepository
import com.example.muq.domain.usecase.GetHomeContentUseCase

/**
 * Manual dependency container.
 * Replace with Hilt/Koin when the app grows.
 */
class AppContainer(context: Context) {

    private val localDataSource = LocalDataSource(context.applicationContext)
    private val remoteDataSource = RemoteDataSource(FakeMuqApiService())

    val exampleRepository: ExampleRepository by lazy {
        ExampleRepositoryImpl(remoteDataSource, localDataSource)
    }

    val getHomeContentUseCase: GetHomeContentUseCase by lazy {
        GetHomeContentUseCase(exampleRepository)
    }
}
