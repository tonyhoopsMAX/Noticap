package com.example

import android.app.Application
import android.util.Log
import com.example.util.configureAppCheck
import com.example.util.ensureFirebaseInitialized

class NotiCapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            ensureFirebaseInitialized(this)
            configureAppCheck(this, null)
        } catch (e: Exception) {
            Log.e("NotiCapApplication", "Failed to initialize Firebase in Application.onCreate", e)
        }
    }
}
