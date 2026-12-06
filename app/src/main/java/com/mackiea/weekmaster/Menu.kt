package com.mackiea.weekmaster

import android.content.Context
import android.content.res.Resources
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class Menu(val calendar: GoogleCalendar, val resources: Resources) {
    @Composable
    fun ShowMenu(
        coroutineScope: CoroutineScope,
        days: Array<Day>,
        context: Context,
        pagerState: PagerState,
        config: Configuration,
        snackbarHostState: SnackbarHostState
    ) {
        val today = days[pagerState.currentPage]
        var expanded by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }
        var showAbout by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .padding(16.dp)
        ) {
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_more_vert),
                    contentDescription = "Menu"
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Save this day") },
                    onClick = {
                        calendar.update(today)
                        coroutineScope.launch { snackbarHostState.showSnackbar(message = "Day saved!") }
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Print this day") },
                    onClick = {
                        coroutineScope.launch {
                            Printer().shareForPrinting(
                                context = context,
                                day = today,
                                fileName = "Tasks.pdf",
                                displayMetrics = resources.displayMetrics
                            )
                            expanded = false
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Print all") },
                    onClick = {
                        coroutineScope.launch {
                            Printer().shareForPrinting(
                                context = context,
                                days = days,
                                fileName = "Tasks.pdf",
                                displayMetrics = resources.displayMetrics
                            )
                            expanded = false
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("From config") },
                    onClick = {
                        config.tasks.forEach { today.tasks.add(it.toTask(calendar = calendar)) }
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Settings") },
                    onClick = {
                        showSettings = true
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Copy all to tomorrow") },
                    onClick = {
                        val day = days[pagerState.currentPage]
                        if (pagerState.currentPage < 6) {
                            val tomorrow = days[pagerState.currentPage + 1]

                            day.tasks.forEach { task ->
                                var match = false
                                for ((_, _, name) in tomorrow.tasks) {
                                    if (name == task.name) {
                                        match = true
                                        break
                                    }
                                }
                                if (!match) {
                                    tomorrow.tasks.add(task.copy())
                                }
                            }
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("About") },
                    onClick = {
                        showAbout = true
                        expanded = false
                    }
                )

            }
        }
        if(showSettings) {
            SettingsScreen().ShowSettingsScreen(
                closeDialog = { showSettings = false }, calendarSet = calendar)
        } else if(showAbout) {
            AboutScreen(resources=resources).ShowAboutScreen(closeDialog = { showAbout = false })
        }

    }
}