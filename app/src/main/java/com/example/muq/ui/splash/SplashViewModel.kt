package com.example.muq.ui.splash

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.muq.core.base.BaseViewModel
import com.example.muq.core.common.Event
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashViewModel : BaseViewModel() {

    private val _navigateToMain = MutableLiveData<Event<Unit>>()
    val navigateToMain: LiveData<Event<Unit>> = _navigateToMain

    init {
        startSplashTimer()
    }

    private fun startSplashTimer() {
        viewModelScope.launch {
            delay(SPLASH_DURATION_MS)
            _navigateToMain.value = Event(Unit)
        }
    }

    companion object {
        private const val SPLASH_DURATION_MS = 2_000L
    }
}
