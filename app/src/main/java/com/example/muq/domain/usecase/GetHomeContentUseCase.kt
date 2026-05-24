package com.example.muq.domain.usecase

import com.example.muq.domain.repository.ExampleRepository

class GetHomeContentUseCase(
    private val repository: ExampleRepository
) : NoParamUseCase<Result<String>> {

    override suspend fun invoke(): Result<String> = repository.getHomeContent()
}
