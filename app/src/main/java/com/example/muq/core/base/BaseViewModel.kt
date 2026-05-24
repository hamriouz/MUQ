package com.example.muq.core.base

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.muq.core.common.Event

abstract class BaseViewModel : ViewModel() {

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<Event<String>>()
    val errorMessage: LiveData<Event<String>> = _errorMessage

    protected fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    protected fun postError(message: String) {
        _errorMessage.value = Event(message)
    }
}
