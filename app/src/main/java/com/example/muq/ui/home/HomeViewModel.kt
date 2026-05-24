package com.example.muq.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Resource
import com.example.muq.domain.usecase.GetHomeContentUseCase
import kotlinx.coroutines.launch

class HomeViewModel(
    private val getHomeContentUseCase: GetHomeContentUseCase
) : BaseViewModel() {

    private val _content = MutableLiveData<Resource<String>>()
    val content: LiveData<Resource<String>> = _content

    init {
        loadContent()
    }

    fun loadContent() {
        viewModelScope.launch {
            setLoading(true)
            _content.value = Resource.Loading
            getHomeContentUseCase()
                .onSuccess { message ->
                    _content.value = Resource.Success(message)
                }
                .onFailure { error ->
                    postError(error.message ?: "Unknown error")
                    _content.value = Resource.Error(error.message ?: "Unknown error", error)
                }
            setLoading(false)
        }
    }
}
