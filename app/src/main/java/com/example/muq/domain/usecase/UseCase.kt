package com.example.muq.domain.usecase

/**
 * Base contract for domain use cases (single responsibility per class).
 */
interface UseCase<in P, out R> {
    suspend operator fun invoke(parameters: P): R
}

interface NoParamUseCase<out R> {
    suspend operator fun invoke(): R
}
