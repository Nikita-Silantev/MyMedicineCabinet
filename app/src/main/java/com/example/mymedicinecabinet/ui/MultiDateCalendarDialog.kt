package com.example.mymedicinecabinet.ui

import android.app.TimePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.formatTime
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

/** Месячный календарь с произвольным набором дат и отдельным временем для каждой. */
object MultiDateCalendarDialog {
    fun show(context: Context, initial: Map<Long, Int>, onSave: (Map<Long, Int>) -> Unit) {
        val selected = initial.toMutableMap()
        val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()
        var newDateTime = 12 * 60

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        val previous = MaterialButton(context).apply { text = "‹"; minWidth = dp(42) }
        val title = TextView(context).apply {
            gravity = Gravity.CENTER
            textSize = 18f
            setTextColor(context.getColor(R.color.text_primary))
        }
        val next = MaterialButton(context).apply { text = "›"; minWidth = dp(42) }
        header.addView(previous, LinearLayout.LayoutParams(dp(52), dp(48)))
        header.addView(title, LinearLayout.LayoutParams(0, dp(48), 1f))
        header.addView(next, LinearLayout.LayoutParams(dp(52), dp(48)))
        column.addView(header)

        val newTimeButton = MaterialButton(context).apply { text = "Время новых дат: ${formatTime(newDateTime)}" }
        column.addView(newTimeButton)
        val grid = GridLayout(context).apply { columnCount = 7 }
        column.addView(grid)
        val selectedTitle = TextView(context).apply {
            textSize = 15f
            setTextColor(context.getColor(R.color.text_primary))
            setPadding(0, dp(16), 0, dp(8))
        }
        column.addView(selectedTitle)
        val selectedList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        column.addView(selectedList)

        fun renderSelected() {
            selectedTitle.text = "Выбрано дат: ${selected.size}"
            selectedList.removeAllViews()
            selected.toSortedMap().forEach { (day, minute) ->
                val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
                row.addView(TextView(context).apply {
                    text = DayNumbers.format(day)
                    textSize = 14f
                    setTextColor(context.getColor(R.color.text_primary))
                }, LinearLayout.LayoutParams(0, dp(42), 1f))
                row.addView(MaterialButton(context).apply {
                    text = formatTime(minute)
                    setOnClickListener {
                        TimePickerDialog(context, { _, hour, minuteOfHour ->
                            selected[day] = hour * 60 + minuteOfHour
                            renderSelected()
                        }, minute / 60, minute % 60, true).show()
                    }
                })
                selectedList.addView(row)
            }
        }

        var renderMonth: () -> Unit = {}
        fun dayCell(day: Int?, selectedDay: Long? = null) {
            val cell = TextView(context).apply {
                gravity = Gravity.CENTER
                text = day?.toString().orEmpty()
                textSize = 15f
                setTextColor(if (selectedDay != null && selected.containsKey(selectedDay)) Color.WHITE else context.getColor(R.color.text_primary))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (selectedDay != null && selected.containsKey(selectedDay)) context.getColor(R.color.medical_red) else Color.TRANSPARENT)
                }
                if (day != null && selectedDay != null) setOnClickListener {
                    if (selected.containsKey(selectedDay)) selected.remove(selectedDay) else selected[selectedDay] = newDateTime
                    renderMonth()
                    renderSelected()
                }
            }
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = dp(40)
                height = dp(42)
            })
        }

        renderMonth = {
            val names = DateFormatSymbols(Locale.forLanguageTag("ru-RU")).months
            title.text = "${names[month.get(Calendar.MONTH)].replaceFirstChar { it.titlecase() }} ${month.get(Calendar.YEAR)}"
            grid.removeAllViews()
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { label ->
                grid.addView(TextView(context).apply {
                    text = label
                    gravity = Gravity.CENTER
                    textSize = 12f
                    setTextColor(context.getColor(R.color.text_muted))
                }, GridLayout.LayoutParams().apply { width = dp(40); height = dp(30) })
            }
            val offset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
            repeat(offset) { dayCell(null) }
            val count = month.getActualMaximum(Calendar.DAY_OF_MONTH)
            for (day in 1..count) dayCell(day, DayNumbers.of(month.get(Calendar.YEAR), month.get(Calendar.MONTH), day))
        }

        previous.setOnClickListener { month.add(Calendar.MONTH, -1); renderMonth() }
        next.setOnClickListener { month.add(Calendar.MONTH, 1); renderMonth() }
        newTimeButton.setOnClickListener {
            TimePickerDialog(context, { _, hour, minute ->
                newDateTime = hour * 60 + minute
                newTimeButton.text = "Время новых дат: ${formatTime(newDateTime)}"
            }, newDateTime / 60, newDateTime % 60, true).show()
        }
        renderMonth()
        renderSelected()
        val scroll = ScrollView(context).apply { addView(column) }
        MaterialAlertDialogBuilder(context)
            .setTitle("План в календаре")
            .setView(scroll)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить даты") { _, _ -> onSave(selected.toMap()) }
            .show()
    }
}
