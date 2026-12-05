package com.mackiea.weekmaster

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class Task(
    var id: Long=0,
    var ordinator: String="",
    var name: String,
    var people: MutableList<Peep> = mutableListOf(),
    // var colour: Long=0x00000000
    var calendarColour: Int=0,
    var calendar: GoogleCalendar
) {
    fun toTitle(ordinator: String): String {
        this.ordinator = ordinator
        return toTitle()
    }
    fun toTitle(): String {
        return "$ordinator $name-" + getPeepList()
    }

    fun getPeepList(): String {
        return people.joinToString(separator = ",", transform={it.getShortForm()})
    }

    fun getCalendarColour(): Color {
            if(people.size == 1)
                return people[0].getCalendarColour(calendar.GC_COLOURS)
            else
                return (if(calendar.GC_COLOURS.contains(calendarColour))
                    calendar.GC_COLOURS[calendarColour]
                else
                    Color(0xFF777777L))!!
    }
}
