package com.mackiea.weekmaster

data class Task(var id: Long=0, var ordinator: String="", val name: String, val people: MutableList<Peep> = mutableListOf()) {
    fun toTitle(ordinator: String): String {
        this.ordinator = ordinator
        return toTitle()
    }
    fun toTitle(): String {
        return "$ordinator $name-" + people.joinToString(separator = ",", transform={it.getShortForm()})
    }

    constructor(task: ConfigTask, people: MutableList<Peep> = mutableListOf())
            : this(name=task.name, people=people)
}
