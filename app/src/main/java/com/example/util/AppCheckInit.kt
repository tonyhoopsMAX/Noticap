package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Fallback FirebaseOptions derived from provisioned google-services.json.
 * Ensures FirebaseApp is reliably initialized even if resource generation was bypassed in CI.
 */
private val FALLBACK_FIREBASE_OPTIONS by lazy {
    FirebaseOptions.Builder()
        .setApplicationId("1:196589731154:android:8cd75c243cc3a346754e8b")
        .setApiKey("AIzaSyDFTFIwbSlwnalPsl6NbkeSl1RMwmcHn8A")
        .setProjectId("gen-lang-client-0342752130")
        .setGcmSenderId("196589731154")
        .setStorageBucket("gen-lang-client-0342752130.firebasestorage.app")
        .build()
}

/**
 * Ensures the default FirebaseApp is initialized in the process.
 * First checks existing instances, then attempts resource-based auto-init,
 * and finally falls back to explicit FirebaseOptions.
 */
fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val existing = FirebaseApp.getApps(context).firstOrNull()
    if (existing != null) {
        return existing
    }

    val autoApp = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
    if (autoApp != null) {
        Log.d(TAG, "FirebaseApp auto-initialized from resources.")
        return autoApp
    }

    return runCatching {
        val fallbackApp = FirebaseApp.initializeApp(context.applicationContext ?: context, FALLBACK_FIREBASE_OPTIONS)
        Log.d(TAG, "FirebaseApp initialized with explicit fallback options.")
        fallbackApp
    }.onFailure { e ->
        Log.e(TAG, "Failed to initialize FirebaseApp with fallback options", e)
    }.getOrNull()
}

/**
 * Configures Firebase App Check before Compose UI or any Firebase AI Logic call.
 * Uses synchronous SharedPreferences commit() in debug mode so the token is
 * persisted before DebugAppCheckProviderFactory reads it.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val app = ensureFirebaseInitialized(context)
        if (app == null) {
            Log.e(TAG, "Cannot configure App Check because FirebaseApp is not initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName,
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
