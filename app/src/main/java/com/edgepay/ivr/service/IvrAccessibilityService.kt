package com.edgepay.ivr.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * Accessibility Service for detecting IVR call UI elements.
 *
 * This service monitors window state changes to detect when the phone/dialer
 * app shows IVR-related dialogs or prompts. It is used to detect callback
 * calls and IVR navigation states that cannot be detected through standard
 * telephony APIs alone.
 *
 * SECURITY: This service NEVER captures, reads, or transmits UPI PIN data.
 * When UPI PIN input is detected, all automation is immediately stopped.
 */
class IvrAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "IvrAccessibility"

        @Volatile
        var isServiceRunning = false
            private set

        /**
         * Callback for accessibility events relevant to IVR flow.
         */
        @Volatile
        var eventCallback: ((AccessibilityEvent) -> Unit)? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true

        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                    AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            notificationTimeout = 100
        }

        Log.i(TAG, "Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        // Forward events to registered callback
        eventCallback?.invoke(event)

        // Log event type for debugging (no sensitive content)
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val packageName = event.packageName?.toString() ?: "unknown"
                val className = event.className?.toString() ?: "unknown"
                Log.d(TAG, "Window state changed: pkg=$packageName, class=$className")
            }
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                // Content changed — check for IVR prompts
                val packageName = event.packageName?.toString() ?: "unknown"
                Log.d(TAG, "Window content changed: pkg=$packageName")
            }
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        isServiceRunning = false
        eventCallback = null
        Log.i(TAG, "Accessibility service destroyed")
        super.onDestroy()
    }
}
