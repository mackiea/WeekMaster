package com.mackiea.weekmaster

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class SettingsScreen {
    @Composable
    fun ShowSettingsScreen(closeDialog: () -> Unit, calendarSet: GoogleCalendar) {
        val context = LocalContext.current
        val repository = remember { SettingsRepository(context) }
        val scope = rememberCoroutineScope()

        // Collect values from DataStore
        val isAwesomeMode by repository.isAwesomeModeFlow.collectAsState(initial = true)
        var newAwesomeMode by remember { mutableStateOf(isAwesomeMode) }
        val calendar by repository.calendarFlow.collectAsState(initial = "Daily Checklist")
        var newCalendar by remember { mutableStateOf(calendar) }

        LaunchedEffect(isAwesomeMode) {
            newAwesomeMode = isAwesomeMode
        }
        LaunchedEffect(calendar) {
            newCalendar = calendar
        }

        AlertDialog(
            title = { Text(text = "Settings") },

            onDismissRequest = {
                closeDialog()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.saveSettings(
                                isAwesomeMode = newAwesomeMode,
                                calendar = newCalendar,
                                closeDialog
                            )
                        }
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { closeDialog() }) { Text("Cancel") }
            },
            text = {
                Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
                    Row {
                        Text(text = "Awesome Mode")
                        Switch(
                            checked = newAwesomeMode,
                            onCheckedChange = { checked ->
                                newAwesomeMode = checked
                            }
                        )
                    }

                    Text(text = "Calendar")
                    val isDropDownExpanded = remember { mutableStateOf(false) }
                    Box {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                isDropDownExpanded.value = true
                            }
                        ) {
                            Text(text = calendarSet.currentCalendar.name)
                            Image(
                                painter = painterResource(id = R.drawable.baseline_arrow_drop_down_circle_24),
                                contentDescription = "DropDown Icon"
                            )
                        }

                        DropdownMenu(
                            expanded = isDropDownExpanded.value,
                            onDismissRequest = { isDropDownExpanded.value = false },
                        ) {
                            calendarSet.calendars.forEachIndexed { index, cal ->
                                DropdownMenuItem(
                                    text = { Text(text = cal.name) },
                                    onClick = {
                                        isDropDownExpanded.value = false
                                        calendarSet.currentCalendar = calendarSet.calendars[index]
                                    }
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}