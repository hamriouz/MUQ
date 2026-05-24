package com.example.muq.data.remote.datasource

import com.example.muq.data.remote.api.MuqApiService
import com.example.muq.data.remote.dto.ExampleItemDto

class RemoteDataSource(
    private val api: MuqApiService
) {
    suspend fun fetchItems(): List<ExampleItemDto> = api.getItems()
}
