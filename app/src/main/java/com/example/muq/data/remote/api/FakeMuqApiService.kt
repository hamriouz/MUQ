package com.example.muq.data.remote.api

import com.example.muq.data.remote.dto.ExampleItemDto

/**
 * In-memory API stub until Retrofit is configured.
 */
class FakeMuqApiService : MuqApiService {
    override suspend fun getItems(): List<ExampleItemDto> = emptyList()
}
