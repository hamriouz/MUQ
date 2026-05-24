package com.example.muq.data.remote.dto

import com.example.muq.domain.model.ExampleItem

/**
 * Data transfer object for API responses.
 * Map to domain models in the repository layer.
 */
data class ExampleItemDto(
    val id: String,
    val title: String
)

fun ExampleItemDto.toDomain(): ExampleItem = ExampleItem(
    id = id,
    title = title
)
