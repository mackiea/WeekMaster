package com.mackiea.weekmaster

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class Day(
    val date: LocalDate,
    var tasks: SnapshotStateList<Task> = mutableStateListOf<Task>(),
    var deletedIds: MutableList<Long> = mutableListOf(),
    val isAwesomeMode: Boolean
)
{
    fun getFormattedDate(): String {
        val monthName = if(isAwesomeMode)
            date.month.name.replace("BER", "BOO")
        else
            date.month
        return date.dayOfWeek.name + ", " + monthName + " " + date.dayOfMonth + " " + date.year
    }
}