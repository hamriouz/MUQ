package com.example.muq.core.common

/**
 * Wrapper for async data exposed to the UI.
 * ViewModels map repository [Result] values into [Resource] for the View layer.
 */
sealed class Resource<out T> {
    data class Success<T>(val data: T) : Resource<T>()
    data class Error(
        val message: String,
        val throwable: Throwable? = null
    ) : Resource<Nothing>()
    data object Loading : Resource<Nothing>()
}
