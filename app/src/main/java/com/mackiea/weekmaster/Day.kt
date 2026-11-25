package com.mackiea.weekmaster

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class Day(
    val date: LocalDate,
    var tasks: SnapshotStateList<Task> = mutableStateListOf<Task>(),
    var deletedIds: MutableList<Long> = mutableListOf()
)
{
    fun getFormattedDate(): String {
        return date.dayOfWeek.name + ", " + date.month.name.replace(
            "BER",
            "BOO"
        ) + " " + date.dayOfMonth + " " + date.year
    }
}