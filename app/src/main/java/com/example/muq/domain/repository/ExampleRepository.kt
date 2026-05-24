package com.example.muq.domain.repository

import com.example.muq.domain.model.ExampleItem

interface ExampleRepository {
    suspend fun getHomeContent(): Result<String>
    suspend fun getExampleItems(): Result<List<ExampleItem>>
}
