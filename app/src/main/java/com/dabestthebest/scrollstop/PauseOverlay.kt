package com.dabestthebest.scrollstop

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import kotlin.math.cos
import kotlin.math.sin

internal class PauseOverlay(
    context: Context,
    reason: PauseReason,
    session: Totals,
    today: Totals,
    canSnooze: Boolean,
    private val onSnooze: () -> Unit,
    private val onClose: () -> Unit,
    private val onComplete: () -> Unit
) : FrameLayout(context) {
    val preview = reason == PauseReason.PREVIEW
    private val title = context.text("Take a breath.", 42, Palette.white, 400, "serif")
    private val description = context.text("You reached your limit.\nMake this your last scroll.", 16, Palette.mint)
    private val command = context.text("Hold to finish", 16, Palette.lime, 700)
    private val ring = Ring(context)
    private var holdStart: Long? = null
    private var holdStage = 0
    private val updateHold = object : Runnable {
        override fun run() {
            val start = holdStart ?: return
            val fraction = ((SystemClock.uptimeMillis() - start) / 1250f).coerceAtMost(1f)
            ring.progress = fraction
            if (holdStage == 0 && fraction >= .35f) {
                holdStage++
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            if (holdStage == 1 && fraction >= .72f) {
                holdStage++
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
            if (fraction >= 1f) completeHold() else postOnAnimation(this)
        }
    }
    private var burst: ValueAnimator? = null
    private var finished = false
    private val finish = Runnable(onComplete)
    private val secondary = context.action(
        if (preview) "Close preview" else "5 more minutes",
        Palette.forest, Palette.white
    ) {
        if (!finished) {
            if (preview) onClose() else onSnooze()
        }
    }

    init {
        setBackgroundColor(Palette.dark)
        isClickable = true
        systemUiVisibility = 0
        setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        addView(scroll, LayoutParams(-1, -1))
        val centering = FrameLayout(context)
        scroll.addView(centering, LayoutParams(-1, -2))
        val body = context.column().apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(context.dp(20), context.dp(30), context.dp(20), context.dp(24))
        }
        centering.addView(body, LayoutParams(-1, -2, Gravity.CENTER))
        body.addView(context.eyebrow("SCROLL STOP     /     ${reason.label.uppercase()}", Palette.lime))
        body.gap(15)
        title.gravity = Gravity.CENTER
        body.addView(title)
        body.gap(9)
        if (reason == PauseReason.REMINDER) description.text = "Your reminder is here.\nMake this your last scroll."
        if (preview) description.text = "An intentional end to the endless feed.\nTry the gesture below."
        description.gravity = Gravity.CENTER
        description.setLineSpacing(context.dp(3).toFloat(), 1f)
        body.addView(description)
        body.gap(12)

        body.addView(FrameLayout(context).apply {
            addView(ring, LayoutParams(-1, -1))
            addView(command, LayoutParams(-2, -2, Gravity.CENTER))
            command.gravity = Gravity.CENTER
            command.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            contentDescription = "Finish session"
            isFocusable = true
            isClickable = true
            isLongClickable = true
            setOnClickListener { if (context.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
                    .isTouchExplorationEnabled || !isInTouchMode) startHold(autoComplete = true) }
            setOnLongClickListener { startHold(autoComplete = true); true }
            accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = android.widget.Button::class.java.name
                }
            }
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        view.parent.requestDisallowInterceptTouchEvent(true)
                        startHold()
                    }
                    MotionEvent.ACTION_MOVE -> if (event.x !in 0f..view.width.toFloat() ||
                        event.y !in 0f..view.height.toFloat()) cancelHold()
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        cancelHold()
                        view.parent.requestDisallowInterceptTouchEvent(false)
                    }
                }
                true
            }
        }, LinearLayout.LayoutParams(context.dp(202), context.dp(202)))
        body.gap(8)
        val stats = context.row().apply {
            background = context.shape(Palette.forest, 18)
            setPadding(context.dp(10), context.dp(15), context.dp(10), context.dp(15))
            statistic(session.scrolls.toString(), "SCROLLS")
            statistic(duration(session.millis), "SESSION TIME")
            statistic(duration(today.millis), "TODAY")
        }
        body.addView(stats, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = context.dp(4); marginEnd = context.dp(4)
        })
        body.gap(12)
        if (preview || canSnooze) body.addView(secondary)
        else body.addView(context.eyebrow("SNOOZE USED", Palette.mint))
    }

    private fun LinearLayout.statistic(value: String, label: String) {
        val box = context.column().apply {
            gravity = Gravity.CENTER
            addView(context.text(value, 25, Palette.white, 600).apply { gravity = Gravity.CENTER })
            gap(5)
            addView(context.text(label, 9, Palette.mint, 700).apply {
                letterSpacing = .10f
                gravity = Gravity.CENTER
            })
        }
        addView(box, LinearLayout.LayoutParams(0, -2, 1f))
    }

    private fun startHold(autoComplete: Boolean = false) {
        if (finished || holdStart != null) return
        holdStart = SystemClock.uptimeMillis()
        holdStage = 0
        command.text = if (autoComplete) "Finishing…" else "Keep holding"
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        postOnAnimation(updateHold)
    }

    private fun cancelHold() {
        if (finished) return
        holdStart = null
        removeCallbacks(updateHold)
        ring.progress = 0f
        command.text = "Hold to finish"
    }

    private fun completeHold() {
        if (finished) return
        finished = true
        val vibrator = context.getSystemService(Vibrator::class.java)
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(75, 220))
        } else {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        title.text = "Nicely done."
        description.text = if (preview) "That’s what an intentional stop feels like."
            else "Session closed. Your time is yours again."
        title.announceForAccessibility(title.text)
        command.text = "✓"
        command.textSize = 48f
        secondary.visibility = View.INVISIBLE
        burst = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1050
            addUpdateListener { ring.burst = it.animatedFraction }
            start()
        }
        postDelayed(finish, 1650)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (preview && event.action == KeyEvent.ACTION_UP) onClose()
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(finish)
        removeCallbacks(updateHold)
        burst?.cancel()
        super.onDetachedFromWindow()
    }

    private class Ring(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        var progress = 0f
            set(value) { field = value; invalidate() }
        var burst = -1f
            set(value) { field = value; invalidate() }

        override fun onDraw(canvas: Canvas) {
            val x = width / 2f
            val y = height / 2f
            val radius = width * .37f
            paint.color = Palette.forest
            paint.style = Paint.Style.FILL
            canvas.drawCircle(x, y, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = context.dp(5).toFloat()
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = 0xff406452.toInt()
            canvas.drawCircle(x, y, radius, paint)
            rect.set(x - radius, y - radius, x + radius, y + radius)
            paint.color = Palette.lime
            canvas.drawArc(rect, -90f, maxOf(2f, progress * 360f), false, paint)

            paint.style = Paint.Style.FILL
            if (burst >= 0f && burst < 1f) {
                for (i in 0 until 18) {
                    val angle = i * Math.PI / 9
                    val travel = radius + (width * .13f) * burst
                    val px = x + cos(angle).toFloat() * travel
                    val py = y + sin(angle).toFloat() * travel
                    paint.color = if (i % 3 == 0) Palette.white else if (i % 2 == 0) Palette.mint else Palette.lime
                    paint.alpha = ((1f - burst) * 255).toInt()
                    canvas.drawCircle(px, py, context.dp(2 + i % 3).toFloat(), paint)
                }
            }
            paint.alpha = 255
        }
    }
}
