package com.mackiea.weekmaster

import android.Manifest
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.mackiea.weekmaster.ui.theme.WeekMasterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.net.URL
import java.time.LocalDate
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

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

    fun checkCalendarPermissions() {
        val readPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR)
        val writePermission = ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR)

        if (readPermission == PackageManager.PERMISSION_GRANTED &&
            writePermission == PackageManager.PERMISSION_GRANTED) {
            return
        } else {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            val configuration = loadConfig()

            setContent {
                val navController = rememberNavController()
                NavHost(navController = navController,
                    startDestination = "splash_screen") {
                    composable("splash_screen") {
                        SplashScreen().ShowSplashScreen(navController = navController)
                    }

                    // Main Screen
                    composable("main_screen") {
                        WeekMasterTheme {
                            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                                MainFrame(
                                    modifier = Modifier.padding(innerPadding),
                                    configuration = configuration
                                )
                            }
                        }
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
        val settings = SettingsRepository(context=LocalContext.current)
        val days = Array(size = 7, init = {
            Day(date = firstDay.plusDays(
                it.toLong()),
                isAwesomeMode=settings.isAwesomeModeFlow.collectAsState(initial=true).value
            )
        })

        checkCalendarPermissions()
        calendar.init(configuration=configuration, contentResolver=contentResolver)

        for (day in days) {
            day.tasks = calendar.readEvents(
                day=day,
                calendar=settings.calendarFlow.collectAsState(initial="Daily Checklist").value
            )
        }

        val snackbarHostState = remember { SnackbarHostState() }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            ) { innerPadding ->
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues = innerPadding)
                ) { page ->
                    ShowPage(
                        days=days,
                        configuration = configuration,
                        pagerState=pagerState
                    )
                }
            }
        }
        val coroutineScope = rememberCoroutineScope()

        Menu(calendar=calendar, resources=resources).ShowMenu(
            coroutineScope = coroutineScope,
            days = days,
            context = LocalContext.current,
            pagerState=pagerState,
            config=configuration,
            snackbarHostState=snackbarHostState
        )
    }


    @Composable
    fun ShowPage(
        days: Array<Day>,
        configuration: Configuration,
        pagerState: PagerState) {
        var showAddTaskDialogFlag by remember { mutableStateOf(false) }
        val day = days[pagerState.currentPage]

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ShowTitle(day)

            LazyColumn(
                Modifier
                    .padding(16.dp)
            ) {
                item {
                    Row(Modifier.background(Color.Gray)) {
                        Text(text = "Task", modifier=Modifier.weight(column1Weight), textAlign = TextAlign.Center)
                        Text(text = "Who", modifier=Modifier.weight(column2Weight), textAlign = TextAlign.Center)
                        Text(text = "+-", modifier=Modifier.weight(column3Weight + column4Weight), textAlign = TextAlign.Center)
                    }
                }
                // Set the tasks to a rainbow of colours.
                var iColour = 0
                items(items = day.tasks, key = { task -> "${task.id}${task.name}" }) {
                    // if(it.colour == 0L) it.colour=taskColours[iColour++].toArgb().toLong()
                    if(it.calendarColour == 0) it.calendarColour=iColour++
                    ShowTask(
                        task = it,
                        configuration = configuration,
                        day = day,
                        onCopyTaskToTomorrow = {
                            copyTaskToTomorrow(days=days, pagerState=pagerState, task=it)
                        }
                    )
                    // iColour %= taskColours.size
                    iColour %= calendar.GC_COLOURS.size
                }
            }
            if (day.tasks.isEmpty()) {
                TextButton(onClick = { showAddTaskDialogFlag = true }) {
                    Text("New Task")
                }
            }
            if (showAddTaskDialogFlag) {
                TaskDialog(calendar=calendar).ShowAddTaskDialog(
                    onDismissRequest = { showAddTaskDialogFlag = false },
                    onAdd = { newTask ->
                        showAddTaskDialogFlag = false
                        day.tasks.add(newTask)
                    },
                    configuration = configuration
                )
            }
        }
    }

    @Composable
    fun ShowTask(
        task: Task,
        configuration: Configuration,
        day: Day,
        onCopyTaskToTomorrow: () -> Unit
    ) {
        var showPeepDialogFlag by remember { mutableStateOf(false) }
        var showAddTaskDialogFlag by remember { mutableStateOf(false) }
        var showDeleteTaskDialogFlag by remember { mutableStateOf(false) }
        var addTaskAbove by remember { mutableStateOf(true) }

        Row(modifier=Modifier
            .fillMaxWidth()
            .background(color = task.getCalendarColour())) {

            // Task name.
            ShowTableCell(
                weight = column1Weight,
                task=task,
                config=configuration,
                isFirst=day.tasks.indexOf(task) == 0,
                isLast=day.tasks.indexOf(task) == day.tasks.size-1,
                onDelete = { showDeleteTaskDialogFlag = true },
                onCopyTaskToTomorrow=onCopyTaskToTomorrow,
                onAddTask={ above ->
                    addTaskAbove = above
                    showAddTaskDialogFlag = true
                },
                onMoveTask={up->
                    val index = day.tasks.indexOf(task)
                    if(up && index > 0) {
                        day.tasks.removeAt(index)
                        day.tasks.add(index-1, task)
                    } else if(!up && index < day.tasks.size-1) {
                        day.tasks.removeAt(index)
                        day.tasks.add(index+1, task)
                    }
                }
            )

            // Person/people assigned.
            Text(
                text=task.people.joinToString { peep -> peep.getShortForm() },
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(column2Weight)
            )
            if (showPeepDialogFlag) {
                ShowPeepDialog(
                    onDismissRequest = { showPeepDialogFlag =false },
                    configuration=configuration,
                    column2Weight=column2Weight,
                    task=task)
            }

            // Add Task
            TextButton(
                onClick={ showAddTaskDialogFlag = true },
                modifier = Modifier.weight(column3Weight)
            ) {
                Text("+")
                if(showAddTaskDialogFlag) {
                    TaskDialog(calendar=calendar).ShowAddTaskDialog(
                        onDismissRequest = { showAddTaskDialogFlag =false },
                        onAdd = { newTask ->
                            showAddTaskDialogFlag =false
                            day.tasks.add(
                                index=day.tasks.indexOf(task) + (if(addTaskAbove) 0 else 1),
                                element=newTask
                            )
                        },
                        configuration=configuration
                    )
                }
            }

            //Delete Task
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
                LazyColumn(Modifier.fillMaxSize().padding(16.dp)
                ) {
                    items(configuration.people) { peep ->
                        var checked by remember { mutableStateOf(task.people.contains(peep)) }
                        Row(Modifier.fillMaxWidth()) {
                            Text(text = peep.name)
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
    fun RowScope.ShowTableCell(
        weight: Float,
        task: Task,
        config: Configuration,
        isFirst: Boolean,
        isLast: Boolean,
        onDelete: () -> Unit,
        onCopyTaskToTomorrow: () -> Unit,
        onAddTask: (above: Boolean) -> Unit,
        onMoveTask: (up: Boolean) -> Unit
    ) {
        var showEditTaskDialogFlag by remember { mutableStateOf(value=false) }
        var showPopupMenuFlag by remember { mutableStateOf(value=false) }
        LongPressButton(
            modifier = Modifier
                .weight(weight),
            onClick = { showEditTaskDialogFlag = true },
            onLongClick = {
                showPopupMenuFlag = true
            }
        ) { Text(text = task.name) }
        if (showEditTaskDialogFlag) {
            TaskDialog(calendar = calendar).ShowEditTaskDialog(
                task = task,
                onDismissRequest = { showEditTaskDialogFlag = false },
                configuration=config
            )
        }
        DropdownMenu(
            expanded = showPopupMenuFlag,
            onDismissRequest = { showPopupMenuFlag = false }
        ) {
            DropdownMenuItem(
                text = {  Text("Copy to tomorrow") },
                onClick = {
                    onCopyTaskToTomorrow()
                }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = {  Text("Delete") },
                onClick = onDelete
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Insert task above") },
                onClick = { onAddTask(true) }
            )
            DropdownMenuItem(
                text = { Text("Insert task below") },
                onClick = { onAddTask(false) }
            )
            HorizontalDivider()
            if(!isFirst) {
                DropdownMenuItem(
                    text = { Text("Move task up") },
                    onClick = {
                        onMoveTask(true)
                        showPopupMenuFlag = false
                    }
                )
            }

            if(!isLast) {
                DropdownMenuItem(
                    text = { Text("Move task down") },
                    onClick = {
                        onMoveTask(false)
                        showPopupMenuFlag = false
                    }
                )
            }
        }
    }
    fun copyTaskToTomorrow(days: Array<Day>, pagerState: PagerState, task: Task) {
        val tomorrow = days[pagerState.currentPage + 1]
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
}
