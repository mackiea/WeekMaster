package com.mackiea.weekmaster

import kotlinx.serialization.Serializable

@Serializable
data class ConfigTask(val name: String, val pperiod: Array<String>?) {
    private val _period: Array<String>? = pperiod
    val period: Array<String>
        get() = _period ?: emptyArray()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ConfigTask

        if (name != other.name) return false
        if (!period.contentEquals(other.period)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + period.contentHashCode()
        return result
    }

    fun toTask(calendar: GoogleCalendar): Task {
        return Task(name=name, calendar=calendar)
    }

}
