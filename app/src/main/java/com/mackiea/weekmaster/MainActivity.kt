package com.mackiea.weekmaster

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.mackiea.weekmaster.ui.theme.WeekMasterTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.net.URL
import java.time.LocalDate
import androidx.compose.ui.res.painterResource

class MainActivity : ComponentActivity() {
    val calendar = GoogleCalendar()
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.READ_CALENDAR] == true &&
            permissions[Manifest.permission.WRITE_CALENDAR] == true) {
            // Permissions granted, you can now add or read events
            // calendar.readEvents()
        }
    }

    fun checkCalendarPermissions(configuration: Configuration, day: Day) : SnapshotStateList<Task> {
        val readPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
        val writePermission = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR)

        if (readPermission == PackageManager.PERMISSION_GRANTED &&
            writePermission == PackageManager.PERMISSION_GRANTED) {
            calendar.init(configuration=configuration, contentResolver=contentResolver)
            return calendar.readEvents(day=day)
        } else {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
            )
        }
        return SnapshotStateList()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            val configuration = loadConfig()

            setContent {
                WeekMasterTheme {
                    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        MainFrame(
                            modifier = Modifier.padding(innerPadding),
                            configuration=configuration
                        )
                    }
                }
            }
        }
    }

    suspend fun loadConfig() : Configuration {
        val url = URL("https://mack7400.neocities.org/tasks.json")
        val reader2 = InputStreamReader(withContext(Dispatchers.IO) {
            url.openStream()
        })
        val configuration = Gson().fromJson(reader2, Configuration::class.java)
        return configuration
    }

    val column1Weight = .6f
    val column2Weight = .25f
    val column3Weight = .075f
    val column4Weight = .075f

    @Composable
    fun MainFrame(configuration: Configuration, modifier: Modifier = Modifier) {
        val pagerState = rememberPagerState(pageCount = { 7 })
        val firstDay = LocalDate.now()
        val days = Array(size=7, init={
            Day(date= firstDay.plusDays(it.toLong()))
        })

        for (day in days) {
            day.tasks = checkCalendarPermissions(configuration=configuration, day=day)
        }

        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        Column(horizontalAlignment=Alignment.CenterHorizontally, modifier=modifier) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().padding(paddingValues = innerPadding)
                ) { page ->
                    ShowPage(
                        day = days[page],
                        configuration = configuration,
                        scope = scope,
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }
        val coroutineScope = rememberCoroutineScope()
        // ShowPrintButton(coroutineScope=coroutineScope, days=days, context=LocalContext.current)
        ShowMenu(coroutineScope=coroutineScope, days=days, context=LocalContext.current)
    }

    @Composable
    fun ShowMenu(coroutineScope: CoroutineScope, days: Array<Day>, context: Context) {
        var expanded by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .padding(16.dp)
        ) {
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_more_vert),
                    contentDescription = "More options"
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Print") },
                    onClick = {
                        coroutineScope.launch {
                            Printer().shareForPrinting(
                                context = context,
                                days = days,
                                fileName = "Tasks.pdf",
                                displayMetrics = resources.displayMetrics
                            )
                        }
                    }
                )
                DropdownMenuItem(
                    text = { Text("Copy to tomorrow") },
                    onClick = { /* Do something... */ }
                )
            }
        }
    }

    @Composable
    fun ShowPage(
        day: Day,
        configuration: Configuration,
        scope: CoroutineScope,
        snackbarHostState: SnackbarHostState) {
        var showAddTaskDialogFlag by remember { mutableStateOf(false) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ShowTitle(day)

            LazyColumn(
                Modifier
                    .padding(16.dp)
            ) {
                item {
                    Row(Modifier.background(Color.Gray)) {
                        ShowTableCell(text = "Task", weight = column1Weight)
                        ShowTableCell(text = "Who", weight = column2Weight, true)
                        ShowTableCell(text = "+-", weight = column3Weight+column4Weight, true)
                    }
                }
                var odd = true
                items(items=day.tasks, key = { task -> "${task.id}${task.name}" }) {
                    ShowTask(task=it, configuration=configuration, day=day, odd=odd)
                    odd = !odd
                }
            }
            if(day.tasks.isEmpty()) {
                TextButton(onClick={ showAddTaskDialogFlag = true }) {
                    Text("New Task")
                }
            }
            if(showAddTaskDialogFlag) {
                ShowAddTaskDialog(
                    onDismissRequest = { showAddTaskDialogFlag =false },
                    onAdd = { newTask ->
                        showAddTaskDialogFlag =false
                        day.tasks.add( newTask)
                    },
                    configuration=configuration
                )
            }

            Button(onClick={
                calendar.update(day)
                scope.launch { snackbarHostState.showSnackbar(message = "Day saved!") }
            }
            ) { Text("Save") }
        }
    }

    @Composable
    fun ShowTask(
        task: Task,
        configuration: Configuration,
        day: Day,
        odd: Boolean
    ) {
        var showPeepDialogFlag by remember { mutableStateOf(false) }
        var showAddTaskDialogFlag by remember { mutableStateOf(false) }
        var showDeleteTaskDialogFlag by remember { mutableStateOf(false) }

        val background = Color(red=0x70, green=0x70, blue=0xDD)
        Row(modifier=if(odd) Modifier.fillMaxWidth().background(background) else Modifier) {
            ShowTableCell(text = task.name, weight = column1Weight)

            TextButton(
                onClick = { showPeepDialogFlag = true },
                modifier = Modifier.weight(column2Weight)
            ) {
                Text(task.people.joinToString { peep -> peep.getShortForm() })
            }
            if (showPeepDialogFlag) {
                ShowPeepDialog(
                    onDismissRequest = { showPeepDialogFlag =false },
                    configuration=configuration,
                    column2Weight=column2Weight,
                    task=task)
            }

            TextButton(
                onClick={ showAddTaskDialogFlag = true },
                modifier = Modifier.weight(column3Weight)
            ) {
                Text("+")
                if(showAddTaskDialogFlag) {
                    ShowAddTaskDialog(
                        onDismissRequest = { showAddTaskDialogFlag =false },
                        onAdd = { newTask ->
                            showAddTaskDialogFlag =false
                            day.tasks.add(day.tasks.indexOf(task), newTask)
                        },
                        configuration=configuration
                    )
                }
            }
            TextButton(
                onClick={
                    showDeleteTaskDialogFlag = true },
                        modifier = Modifier.weight(column4Weight)
            ) { Text("-") }
            if(showDeleteTaskDialogFlag) {
                ShowDeleteTaskDialog(
                    task=task,
                    onClick={
                        if(task.id != 0L) day.deletedIds.add(task.id)
                        day.tasks.remove(task)
                        showDeleteTaskDialogFlag = false
                    },
                    onCancel={ showDeleteTaskDialogFlag = false }
                )
            }
        }
    }

    @Composable
    fun ShowDeleteTaskDialog(
        task: Task,
        onClick: () -> Unit,
        onCancel: () -> Unit) {
        AlertDialog(
            title = {
                Text(text = "Delete task")
            },
            text = {
                Text(text = "Delete '${task.name}'?")
            },
            onDismissRequest = {
            },
            confirmButton = {
                TextButton(
                    onClick = onClick
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        )
    }

    @Composable
    fun ShowTitle(day: Day) {
        Text(
            text = day.getFormattedDate(),
            textAlign = TextAlign.Center,
            fontSize = 24.sp,
        )
    }


    @Composable
    fun ShowPeepDialog(
        onDismissRequest: () -> Unit,
        configuration: Configuration,
        column2Weight: Float,
        task: Task
    ) {
        Dialog(onDismissRequest = { onDismissRequest() }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                LazyColumn(Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                ) {
                    items(configuration.people) { peep ->
                        var checked by remember { mutableStateOf(task.people.contains(peep)) }
                        Row(Modifier.fillMaxWidth()) {
                            ShowTableCell(
                                text = peep.name,
                                weight = 0.8f
                            )
                            Box(
                                modifier = Modifier
                                    .weight(column2Weight)
                                    .border(1.dp, Color.Gray),
                                contentAlignment = Alignment.Center
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        checked = it
                                        if (checked) {
                                            task.people.add(element=peep)
                                        } else {
                                            task.people.remove(element=peep)
                                        }
                                    }
                                )
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onDismissRequest() }) {
                                Text(text = "OK")
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ShowAddTaskDialog(
        onDismissRequest: () -> Unit,
        onAdd: (Task) -> Unit,
        configuration: Configuration,
    ) {
        val nameState = rememberTextFieldState()
        val focusRequester = remember { FocusRequester() }
        AlertDialog(
            title = {
                Text(text = "Add Task")
            },
            text = {
                OutlinedTextField(
                    state=nameState,
                    label = { Text("Name") },
                    modifier = Modifier.focusRequester(focusRequester)
                )
            },
            onDismissRequest = {
                onDismissRequest()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAdd(Task(name=nameState.text.toString()))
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
    fun RowScope.ShowTableCell(
        text: String,
        weight: Float,
        centre: Boolean = false
    ) {
        Text(
            text = text,
            textAlign=(if(centre) TextAlign.Center else TextAlign.Left),
            modifier=Modifier.weight(weight).padding(8.dp)
        )
    }

    @Preview(showBackground = true)
    @Composable
    fun MainFramePreview() {
        val a = Peep(name="A", colour="red")
        val b = Peep(name="B", colour="green")
        val c = Peep(name="C", colour="blue")
        WeekMasterTheme {
            MainFrame(configuration = Configuration(
                people=arrayOf(a, b, c),
                tasks=arrayOf(ConfigTask(name="Task A", pperiod=emptyArray<String>()))
            ))
        }
    }
}
