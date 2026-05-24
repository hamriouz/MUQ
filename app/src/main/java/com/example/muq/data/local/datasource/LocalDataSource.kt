package com.example.muq.data.local.datasource

import android.content.Context
import androidx.core.content.edit
import com.example.muq.core.util.Constants

/**
 * Local persistence (SharedPreferences stub).
 * Replace or complement with Room when you need structured local storage.
 */
class LocalDataSource(context: Context) {

    private val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedHomeMessage(): String? = prefs.getString(KEY_HOME_MESSAGE, null)

    fun cacheHomeMessage(message: String) {
        prefs.edit { putString(KEY_HOME_MESSAGE, message) }
    }

    companion object {
        private const val KEY_HOME_MESSAGE = "home_message"
    }
}
