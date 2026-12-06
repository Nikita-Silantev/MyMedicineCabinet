package com.example.mymedicinecabinet.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

/** День без времени: дата ввода не меняется при смене часового пояса. */
object DayNumbers {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun of(year: Int, monthZeroBased: Int, day: Int): Long =
        GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day)
        }.timeInMillis / MILLIS_PER_DAY

    fun today(): Long = Calendar.getInstance().let {
        of(it.get(Calendar.YEAR), it.get(Calendar.MONTH), it.get(Calendar.DAY_OF_MONTH))
    }

    fun calendar(dayNumber: Long): Calendar = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dayNumber * MILLIS_PER_DAY
    }

    fun format(dayNumber: Long): String = SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("ru-RU")).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.format(Date(dayNumber * MILLIS_PER_DAY))
}
