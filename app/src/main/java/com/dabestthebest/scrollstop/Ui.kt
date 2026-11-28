package com.dabestthebest.scrollstop

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

internal object Palette {
    val paper = Color.rgb(247, 245, 237)
    val white = Color.rgb(255, 254, 250)
    val ink = Color.rgb(27, 46, 37)
    val muted = Color.rgb(83, 101, 90)
    val soft = Color.rgb(225, 234, 219)
    val line = Color.rgb(226, 228, 216)
    val forest = Color.rgb(23, 56, 45)
    val dark = Color.rgb(16, 39, 31)
    val lime = Color.rgb(214, 245, 147)
    val mint = Color.rgb(173, 204, 184)
}

internal fun Context.dp(n: Int) = (resources.displayMetrics.density * n + .5f).toInt()
internal fun Context.shape(color: Int, radius: Int = 20, stroke: Int? = null) =
    GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

internal fun Context.text(
    value: String, size: Int, color: Int = Palette.ink, weight: Int = 400,
    family: String = "sans-serif"
) = TextView(this).apply {
    text = value
    setTextSize(TypedValue.COMPLEX_UNIT_SP, size.toFloat())
    setTextColor(color)
    typeface = if (Build.VERSION.SDK_INT >= 28) {
        Typeface.create(Typeface.create(family, Typeface.NORMAL), weight, false)
    } else {
        Typeface.create(family, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
    }
    includeFontPadding = false
}

internal fun Context.eyebrow(value: String, color: Int = Palette.muted) =
    text(value, 11, color, 700).apply { letterSpacing = .16f }

internal fun Context.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
internal fun Context.row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
internal fun LinearLayout.gap(dp: Int) = addView(View(context), 1, context.dp(dp))
internal fun Context.action(value: String, surface: Int, foreground: Int, click: () -> Unit) =
    android.widget.Button(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTextColor(foreground)
        isAllCaps = false
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        background = RippleDrawable(ColorStateList.valueOf(0x25000000), shape(surface, 15), null)
        minimumHeight = dp(48)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setOnClickListener { click() }
    }

internal fun duration(millis: Long): String = if (millis < MINUTE) "${millis / 1000}s" else "${millis / MINUTE}m"
