package com.dabestthebest.scrollstop

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class ScrollService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { Store(this) }
    private val session = Session(SystemClock.elapsedRealtime())
    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private var foreground: String? = null
    private var overlay: PauseOverlay? = null
    private var listeningForScreen = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = SystemClock.elapsedRealtime()
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                flush(now)
                session.foreground(false, now)
                closePause()
            } else {
                evaluate(now)
            }
        }
    }
    private val tick = object : Runnable {
        override fun run() {
            evaluate(SystemClock.elapsedRealtime())
            handler.postDelayed(this, 1000)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        connected = this
        if (!listeningForScreen) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
            else registerReceiver(screenReceiver, filter)
            listeningForScreen = true
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val app = event.packageName?.toString() ?: return
        val now = SystemClock.elapsedRealtime()
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                if (app == packageName && overlay != null) return
                foreground = app
                evaluate(now)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (foreground != app || overlay != null || app !in store.targets || !interactive()) return
                if (session.swipe(now)) {
                    store.recordScroll()
                    evaluate(now)
                }
            }
        }
    }

    private fun interactive() = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun flush(now: Long) = store.recordTime(session.advance(now, overlay == null))

    private fun evaluate(now: Long) {
        flush(now)
        val available = interactive()
        val target = available && foreground in store.targets
        val pause = overlay
        if (pause != null && (!available || !pause.preview && !target ||
                pause.preview && foreground != packageName)) closePause()
        session.foreground(target, now)
        if (overlay != null) return
        val reason = session.reason(now, store.limits(), store.reminderPending) ?: return
        if (openPause(reason) && reason == PauseReason.REMINDER) store.clearPendingReminders()
    }

    internal fun checkReminder() = evaluate(SystemClock.elapsedRealtime())

    internal fun preview(): Boolean {
        foreground = packageName
        return openPause(PauseReason.PREVIEW)
    }

    private fun openPause(reason: PauseReason): Boolean {
        if (overlay != null || !interactive()) return false
        val preview = reason == PauseReason.PREVIEW
        val today = store.today()
        val pause = PauseOverlay(
            this, reason, if (preview) Totals(24, 8 * MINUTE) else Totals(session.scrolls, session.elapsed),
            today, canSnooze = !preview && !session.snoozed,
            onSnooze = {
                val now = SystemClock.elapsedRealtime()
                flush(now)
                if (session.snooze(now)) closePause()
            },
            onClose = { closePause() },
            onComplete = {
                if (!preview) {
                    session.reset(SystemClock.elapsedRealtime())
                    foreground = null
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
                closePause()
            }
        )
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.OPAQUE
        ).apply { title = "Scroll Stop pause" }
        try {
            windowManager.addView(pause, params)
        } catch (_: WindowManager.BadTokenException) {
            return false
        }
        overlay = pause
        pause.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
        return true
    }

    private fun closePause() {
        val pause = overlay ?: return
        flush(SystemClock.elapsedRealtime())
        overlay = null
        windowManager.removeViewImmediate(pause)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        stopTracking()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }

    private fun stopTracking() {
        flush(SystemClock.elapsedRealtime())
        closePause()
        handler.removeCallbacksAndMessages(null)
        if (listeningForScreen) {
            unregisterReceiver(screenReceiver)
            listeningForScreen = false
        }
        if (connected === this) connected = null
    }

    companion object {
        internal var connected: ScrollService? = null
            private set
    }
}
