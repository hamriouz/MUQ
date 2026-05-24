package com.example.muq.data.remote.api

import com.example.muq.data.remote.dto.ExampleItemDto

/**
 * Retrofit API interface — add annotations when you wire networking.
 *
 * Example:
 * @GET("items")
 * suspend fun getItems(): List<ExampleItemDto>
 */
interface MuqApiService {
    suspend fun getItems(): List<ExampleItemDto>
}
