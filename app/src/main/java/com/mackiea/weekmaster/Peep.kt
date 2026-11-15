package com.mackiea.weekmaster

class Peep(val name: String, val colour: String) {

    fun getShortForm() : String {
        val x = name.split(delimiters=" ".toCharArray())
        val x2 = x.joinToString(separator="") { it.subSequence(0, 1) }
        return x2
    }
}