package com.mackiea.weekmaster

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class Day(val date: LocalDate, var tasks: SnapshotStateList<Task> = mutableStateListOf<Task>())