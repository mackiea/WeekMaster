package com.mackiea.weekmaster

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import kotlin.collections.mutableListOf

class TaskDialog(val calendar: GoogleCalendar) {
    @Composable
    fun ShowPeeps(peep: Peep, peeps: MutableList<Peep>, setChecked: Boolean=false) {
        var checked by remember { mutableStateOf(setChecked) }
        Row(Modifier.fillMaxWidth()) {
            Checkbox(
                checked = checked,
                onCheckedChange = {
                    checked = it
                    if (checked) {
                        peeps.add(element = peep)
                    } else {
                        peeps.remove(element = peep)
                    }
                }
            )
            Text(
                text = peep.name,
            )
        }
    }

    @Composable
    fun showColours(defaultId: Int=0) : Pair<Int, Color> {
        val isDropDownExpanded = remember { mutableStateOf(false) }
        var colour by remember { mutableStateOf(calendar.GC_COLOURS.toList()[defaultId]) }
        Box {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    isDropDownExpanded.value = true
                }
            ) {
                Text(text="Colour")
                Icon(
                    imageVector = ImageVector.vectorResource(
                        id = R.drawable.baseline_album_24
                    ),
                    contentDescription = colour.first.toHexString(),
                    tint = colour.second
                )
                Image(
                    painter = painterResource(id = R.drawable.baseline_arrow_drop_down_circle_24),
                    contentDescription = "DropDown Icon"
                )
                DropdownMenu(
                    expanded = isDropDownExpanded.value,
                    onDismissRequest = { isDropDownExpanded.value = false },
                ) {
                    calendar.GC_COLOURS.toList().forEach { col ->
                        DropdownMenuItem(
                            text = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(
                                        id = R.drawable.baseline_album_24
                                    ),
                                    contentDescription = col.first.toHexString(),
                                    tint = col.second
                                )
                            },
                            onClick = {
                                isDropDownExpanded.value = false
                                colour = col
                            }
                        )
                    }
                }
            }
        }
        return colour
    }


    @Composable
    fun ShowAddTaskDialog(
        onDismissRequest: () -> Unit,
        onAdd: (Task) -> Unit,
        configuration: Configuration
    ) {
        val nameState = rememberTextFieldState()
        val focusRequester = remember { FocusRequester() }

        val peeps = mutableListOf<Peep>()
        var colour = calendar.GC_COLOURS.toList()[0]

        AlertDialog(
            title = {
                Text(text = "Add Task")
            },
            text = {
                LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        OutlinedTextField(
                            state = nameState,
                            label = { Text("Name") },
                            modifier = Modifier.focusRequester(focusRequester)
                        )
                    }
                    items(configuration.people) { peep -> ShowPeeps(peep=peep, peeps=peeps) }
                    item {
                        colour = showColours()
                    }
                }
            },
            onDismissRequest = {
                onDismissRequest()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAdd(
                            Task(
                            name=nameState.text.toString(),
                            calendar=calendar,
                            people=peeps,
                            calendarColour=colour.first
                        ))
                    },
                    enabled = nameState.text.isNotEmpty()
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDismissRequest()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    @Composable
    fun ShowEditTaskDialog(
        task: Task,
        onDismissRequest: () -> Unit,
        configuration: Configuration
    ) {
        val nameState = rememberTextFieldState(initialText=task.name)
        val focusRequester = remember { FocusRequester() }

        val peeps = mutableListOf<Peep>()
        var colour = calendar.GC_COLOURS.toList()[0]

        AlertDialog(
            title = {
                Text(text = "Edit Task")
            },
            text = {
                LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        OutlinedTextField(
                            state = nameState,
                            label = { Text("Name") },
                            modifier = Modifier.focusRequester(focusRequester)

                        )
                    }
                    items(configuration.people) { peep ->
                        ShowPeeps(peep=peep, peeps=peeps, setChecked = (task.people.contains(peep)))
                    }
                    item {
                        colour = showColours(defaultId=task.calendarColour)
                    }
                }
            },
            onDismissRequest = {
                onDismissRequest()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        task.name=nameState.text.toString()
                        task.calendar=calendar
                        task.people=peeps
                        task.calendarColour=colour.first
                        onDismissRequest()
                    },
                    enabled = nameState.text.isNotEmpty()
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton( onClick = { onDismissRequest() } ) {
                    Text("Cancel")
                }
            }
        )
    }
}