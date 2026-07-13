package com.edgepay.ivr

import android.app.Application
import android.util.Log

/**
 * Application class for EdgePay IVR Assistant.
 */
class EdgePayApp : Application() {

    companion object {
        private const val TAG = "EdgePayApp"
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "EdgePay IVR Assistant initialized")
    }
}
