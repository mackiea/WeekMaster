package com.mackiea.weekmaster

import androidx.compose.ui.graphics.Color


class Peep(val name: String, val calendarColour: Int) {

    fun getShortForm() : String {
        val x = name.split(delimiters=" ".toCharArray())
        val x2 = x.joinToString(separator="") { it.subSequence(0, 1) }
        return x2
    }



    /*
    fun getColour(): Color {
        return Color(java.lang.Long.parseLong(colour.substring(startIndex=2), 16))
    }
    */

    fun getCalendarColour(colours: MutableMap<Int, Color>): Color {
        println("Finding colour $calendarColour for ${colours.size}")
        return (if (colours.contains(calendarColour)) colours[calendarColour] else Color(0xFF777777L))!!
    }
}