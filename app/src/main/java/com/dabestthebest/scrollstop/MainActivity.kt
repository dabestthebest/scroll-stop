package com.dabestthebest.scrollstop

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    private val store by lazy { Store(this) }
    private lateinit var scroll: ScrollView
    private lateinit var body: LinearLayout
    private lateinit var todayScrolls: TextView
    private lateinit var todayTime: TextView
    private lateinit var status: TextView
    private lateinit var setupText: TextView
    private lateinit var settingsButton: TextView
    private lateinit var reminders: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        }
        val frame = FrameLayout(this).apply {
            setBackgroundColor(Palette.paper)
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
                }
                insets
            }
        }
        scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isFillViewport = true
        }
        frame.addView(scroll)
        val centered = FrameLayout(this)
        scroll.addView(centered, FrameLayout.LayoutParams(-1, -2))
        val width = minOf(resources.displayMetrics.widthPixels, dp(560))
        body = column().apply { setPadding(dp(22), dp(14), dp(22), dp(36)) }
        centered.addView(body, FrameLayout.LayoutParams(width, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        setContentView(frame)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        refresh()
        status.postDelayed({ if (!isFinishing) refresh() }, 700)
    }

    private fun buildScreen() = with(body) {
        addView(row().apply {
            val icon = ImageView(this@MainActivity).apply { setImageResource(R.drawable.ic_scroll_stop) }
            addView(icon, LinearLayout.LayoutParams(dp(35), dp(35)).apply { marginEnd = dp(10) })
            addView(eyebrow("SCROLL STOP", Palette.forest), LinearLayout.LayoutParams(0, -2, 1f))
            status = text("●  OFF", 10, Palette.forest, 700).apply {
                setPadding(dp(9), dp(6), dp(9), dp(6))
                background = shape(Palette.soft, 20)
            }
            addView(status)
        })
        gap(22)
        addView(text("Break the loop.", 42, Palette.ink, 400, "serif"))
        gap(5)
        addView(text("Less endless scroll. More time for you.", 15, Palette.muted))
        gap(20)
        addView(statsCard())
        gap(12)
        addView(setupCard())
        gap(12)
        addView(action("Try the pause screen  →", Palette.forest, Palette.white) {
            if (ScrollService.connected?.preview() != true) {
                Toast.makeText(this@MainActivity, "Enable Scroll Stop in Accessibility first.", Toast.LENGTH_SHORT).show()
                openAccessibility()
            }
        }, LinearLayout.LayoutParams(-1, -2))

        gap(25)
        header("01  /  PAUSE RULES", "When to pause", "Any enabled rule can trigger a pause.")
        gap(11)
        val rules = card()
        rules.addView(limitRow(
            "Scroll limit", "scrolls", { store.scrollLimit }, { store.scrollLimit = it },
            store.useScrollLimit, 500
        ) { store.useScrollLimit = it })
        rules.divider()
        rules.addView(limitRow(
            "Time limit", "min", { store.timeLimit }, { store.timeLimit = it },
            store.useTimeLimit, 180
        ) { store.useTimeLimit = it })
        addView(rules)

        gap(25)
        header("02  /  APPS", "Where to pause", "Counts only in the apps you select.")
        gap(11)
        val targets = card()
        TARGETS.forEachIndexed { index, target ->
            if (index > 0) targets.divider()
            targets.addView(row().apply {
                val badge = text(target.monogram, 11, Palette.forest, 700).apply {
                    gravity = Gravity.CENTER
                    background = shape(Palette.soft, 12)
                }
                addView(badge, LinearLayout.LayoutParams(dp(35), dp(35)).apply { marginEnd = dp(10) })
                val labels = column().apply {
                    addView(text(target.label, 15, weight = 600))
                    gap(3)
                    addView(text(target.detail, 12, Palette.muted))
                }
                addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
                addView(toggle(target.label, target.packageName in store.targets) { on ->
                    val selected = store.targets
                    store.targets = if (on) selected + target.packageName else selected - target.packageName
                })
            })
        }
        addView(targets)

        gap(25)
        header("03  /  DAILY REMINDERS", "A scheduled pause", "If you’re away when it’s due, it waits for your next visit that day.")
        gap(11)
        reminders = card()
        addView(reminders)
        renderReminders()
        gap(17)
        addView(text("Your counts stay on this device. Scroll Stop doesn’t read or store what you watch.", 12, Palette.muted))
    }

    private fun statsCard() = FrameLayout(this).apply {
        background = shape(Palette.forest, 23)
        clipToOutline = true
        addView(Orbit(this@MainActivity), FrameLayout.LayoutParams(dp(142), dp(129), Gravity.END or Gravity.TOP))
        addView(column().apply {
            setPadding(dp(17), dp(16), dp(17), dp(16))
            addView(eyebrow("TODAY  /  ALL SELECTED APPS", Palette.lime))
            gap(11)
            addView(row().apply {
                todayScrolls = counter("Scrolls")
                todayTime = counter("Screen time")
            })
        })
    }

    private fun LinearLayout.counter(label: String): TextView {
        val number = text("0", 29, Palette.white, 600)
        addView(column().apply {
            addView(number)
            gap(3)
            addView(text(label, 12, Palette.mint))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        return number
    }

    private fun setupCard() = card().apply {
        setupText = text("", 13, weight = 600)
        addView(setupText)
        gap(3)
        addView(text("Counts scroll events and time, not what’s on screen.", 12, Palette.muted))
        gap(7)
        settingsButton = action("Enable Scroll Stop", Palette.soft, Palette.forest, ::openAccessibility)
        addView(settingsButton)
    }

    private fun refresh() {
        val enabled = ScrollService.connected != null
        status.text = if (enabled) "●  ACTIVE" else "○  OFF"
        setupText.text = if (enabled) "Accessibility is on" else "Turn on accessibility to get started"
        settingsButton.text = if (enabled) "Accessibility settings" else "Enable Scroll Stop"
        val totals = store.today()
        todayScrolls.text = totals.scrolls.toString()
        todayTime.text = duration(totals.millis)
    }

    private fun openAccessibility() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun LinearLayout.header(kicker: String, title: String, subtitle: String) {
        addView(eyebrow(kicker))
        gap(4)
        addView(text(title, 27, family = "serif"))
        gap(4)
        addView(text(subtitle, 13, Palette.muted))
    }

    private fun card() = column().apply {
        background = shape(Palette.white, 18, Palette.line)
        setPadding(dp(13), dp(10), dp(13), dp(10))
    }

    private fun LinearLayout.divider() {
        addView(View(context).apply { setBackgroundColor(Palette.line) }, -1, dp(1))
    }

    private fun toggle(label: String, enabled: Boolean, set: (Boolean) -> Unit) = Switch(this).apply {
        minHeight = dp(48)
        contentDescription = label
        isChecked = enabled
        setOnCheckedChangeListener { _, checked -> set(checked) }
    }

    private fun limitRow(
        name: String, unit: String, value: () -> Int, set: (Int) -> Unit,
        enabled: Boolean, maximum: Int, toggle: (Boolean) -> Unit
    ) = row().apply {
        addView(text(name, 15, weight = 600), LinearLayout.LayoutParams(0, -2, 1f))
        val change = action("${value()} $unit", Palette.soft, Palette.forest) {
            editLimit(name, value(), maximum) { new ->
                set(new)
                (getChildAt(1) as TextView).apply {
                    text = "$new $unit"
                    contentDescription = "Change $name, $new $unit"
                }
            }
        }.apply { contentDescription = "Change $name, ${value()} $unit" }
        addView(change, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(11) })
        addView(toggle(name, enabled, toggle))
    }

    private fun editLimit(label: String, current: Int, maximum: Int, save: (Int) -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            selectAll()
        }
        val holder = FrameLayout(this).apply {
            setPadding(dp(20), 0, dp(20), 0)
            addView(input, FrameLayout.LayoutParams(-1, -2))
        }
        val dialog = AlertDialog.Builder(this).setTitle(label).setView(holder)
            .setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = input.text.toString().toIntOrNull()
                if (value != null && value in 1..maximum) {
                    save(value)
                    dialog.dismiss()
                } else input.error = "Enter a number from 1 to $maximum"
            }
        }
        dialog.show()
    }

    private fun renderReminders(): Unit = with(reminders) {
        removeAllViews()
        val alarms = store.alarms
        if (alarms.isEmpty()) {
            addView(text("No reminders set", 13, Palette.muted))
            gap(7)
        }
        alarms.sorted().forEach { minute ->
            addView(row().apply {
                val time = formatTime(minute)
                addView(text(time, 15, weight = 600), LinearLayout.LayoutParams(0, -2, 1f))
                addView(action("Remove", Palette.paper, Palette.forest) {
                    store.alarms = store.alarms - minute
                    ReminderReceiver.cancelReminder(this@MainActivity, minute)
                    renderReminders()
                }.apply { contentDescription = "Remove $time reminder" })
            })
            divider()
        }
        if (alarms.isNotEmpty()) gap(7)
        addView(action("+ Add daily reminder", Palette.soft, Palette.forest) {
            val now = Calendar.getInstance()
            TimePickerDialog(this@MainActivity, { _, hour, minute ->
                val time = hour * 60 + minute
                val existing = store.alarms
                if (time !in existing) {
                    store.alarms = existing + time
                    ReminderReceiver.schedule(this@MainActivity, time)
                    renderReminders()
                }
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
                DateFormat.is24HourFormat(this@MainActivity)).show()
        })
    }

    private fun formatTime(minute: Int): String {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
        }
        val pattern = if (DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(time.time)
    }

    private class Orbit(context: android.content.Context) : View(context) {
        private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            ink.style = Paint.Style.STROKE
            ink.strokeWidth = context.dp(1).toFloat()
            ink.color = 0x447ca78b
            for (i in 1..5) canvas.drawCircle(width * .92f, height * .43f, width * (.15f + i * .12f), ink)
            ink.style = Paint.Style.FILL
            ink.color = Palette.lime
            canvas.drawCircle(width * .73f, height * .16f, context.dp(3).toFloat(), ink)
            ink.color = Palette.mint
            canvas.drawCircle(width * .94f, height * .76f, context.dp(2).toFloat(), ink)
        }
    }
}
