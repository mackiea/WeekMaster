package com.mackiea.weekmaster

import kotlinx.serialization.Serializable

@Serializable
data class Configuration(val people: Array<Peep>, val tasks: Array<ConfigTask>) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Configuration

        if (!people.contentEquals(other.people)) return false
        if (!tasks.contentEquals(other.tasks)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = people.contentHashCode()
        result = 31 * result + tasks.contentHashCode()
        return result
    }

    fun getPeep(shortForm: String): Peep? {
        return people.find { shortForm == it.getShortForm() }
    }
}
