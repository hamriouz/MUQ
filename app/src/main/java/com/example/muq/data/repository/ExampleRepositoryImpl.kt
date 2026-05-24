package com.example.muq.data.repository

import com.example.muq.data.local.datasource.LocalDataSource
import com.example.muq.data.remote.datasource.RemoteDataSource
import com.example.muq.data.remote.dto.toDomain
import com.example.muq.domain.model.ExampleItem
import com.example.muq.domain.repository.ExampleRepository

class ExampleRepositoryImpl(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource
) : ExampleRepository {

    override suspend fun getHomeContent(): Result<String> = runCatching {
        localDataSource.getCachedHomeMessage()
            ?: "This is home Fragment".also { localDataSource.cacheHomeMessage(it) }
    }

    override suspend fun getExampleItems(): Result<List<ExampleItem>> = runCatching {
        remoteDataSource.fetchItems().map { it.toDomain() }
    }
}
