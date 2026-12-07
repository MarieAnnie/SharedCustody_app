package com.project.sharedcustodycalendar.utils

import com.project.sharedcustodycalendar.model.CalendarDayData
import com.project.sharedcustodycalendar.objects.CalendarTypes
import com.project.sharedcustodycalendar.objects.Day

class CalendarBuilder(
    private val days: MutableMap<Int, Day> = mutableMapOf(),
    private val mode: CalendarTypes,
    private val seedMorningParentID: Int
) {
    var lastEveningParentId: Int? = null

    fun build(): List<CalendarDayData> {
        val result = mutableListOf<CalendarDayData>()
        var currentMorning = seedMorningParentID

        for (key in days.keys.sorted()) {
            val day = days[key] ?: continue
            val calendarDay = buildDay(day, currentMorning)
            result.add(calendarDay)
            currentMorning = calendarDay.eveningParentID
        }

        lastEveningParentId = currentMorning
        return result
    }

    fun getLastEvening(): Int {
        return requireNotNull(lastEveningParentId) {
            "Calendar has not been built"
        }
    }

    private fun buildDay(
        day: Day,
        morningParentID: Int
    ): CalendarDayData {

        val calendarDayData = day.getCalendarData(mode)
        calendarDayData.setMorningParentID(morningParentID)

        return calendarDayData.validate()
    }

}