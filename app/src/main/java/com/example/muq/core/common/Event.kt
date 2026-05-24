package com.example.muq.core.common

/**
 * Used for one-shot LiveData events (navigation, snackbars, toasts).
 */
open class Event<out T>(private val content: T) {

    private var hasBeenHandled = false

    fun getContentIfNotHandled(): T? =
        if (hasBeenHandled) {
            null
        } else {
            hasBeenHandled = true
            content
        }

    fun peekContent(): T = content
}
