package com.mackiea.weekmaster

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.window.SplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.first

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
                        ShowSplashScreen(navController = navController)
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

    @Composable
    fun ShowSplashScreen(navController: NavController) {
        val scale = remember {
            androidx.compose.animation.core.Animatable(0f)
        }

        // Animation
        LaunchedEffect(key1 = true) {
            scale.animateTo(
                targetValue = 0.7f,
                // tween Animation
                animationSpec = tween(
                    durationMillis = 800,
                    easing = { OvershootInterpolator(4f).getInterpolation(it) }
                )
            )
            // Customize the delay time
            navController.navigate("main_screen")
        }

        // Image
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            // Change the logo
            Image(
                painter = painterResource(id = R.drawable.weekness_icon),
                contentDescription = "Logo",
                modifier = Modifier.scale(scale.value)
            )
        }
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
        val scope = rememberCoroutineScope()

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
                        scope = scope,
                        snackbarHostState = snackbarHostState,
                        pagerState=pagerState
                    )
                }
            }
        }
        val coroutineScope = rememberCoroutineScope()

        ShowMenu(
            coroutineScope = coroutineScope,
            days = days,
            context = LocalContext.current,
            pagerState=pagerState,
            config=configuration,
            snackbarHostState=snackbarHostState
        )
    }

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
            }
        }
        if(showSettings) {
            SettingsScreen().ShowSettingsScreen(
                closeDialog = { showSettings = false }, calendarSet = calendar)
        }

    }

    @Composable
    fun ShowPage(
        days: Array<Day>,
        configuration: Configuration,
        scope: CoroutineScope,
        snackbarHostState: SnackbarHostState,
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
                        ShowTableCell(text = "Task", weight = column1Weight)
                        ShowTableCell(text = "Who", weight = column2Weight, true)
                        ShowTableCell(text = "+-", weight = column3Weight + column4Weight, true)
                    }
                }
                // Set the tasks to a rainbow of colours.
                var iColour = 0
                items(items = day.tasks, key = { task -> "${task.id}${task.name}" }) {
                    // if(it.colour == 0L) it.colour=taskColours[iColour++].toArgb().toLong()
                    if(it.calendarColour == 0) it.calendarColour=iColour++
                    ShowTask(task = it, configuration = configuration, day = day)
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
                AddTaskDialog(calendar=calendar).ShowAddTaskDialog(
                    onDismissRequest = { showAddTaskDialogFlag = false },
                    onAdd = { newTask ->
                        showAddTaskDialogFlag = false
                        day.tasks.add(newTask)
                    },
                    configuration = configuration
                )
            }
            ShowButtonBar(
                days=days,
                scope=scope,
                snackbarHostState=snackbarHostState,
                pagerState=pagerState
            )
        }
    }

    @Composable
    fun ShowButtonBar(
        days: Array<Day>,
        scope: CoroutineScope,
        snackbarHostState: SnackbarHostState,
        pagerState: PagerState
    ) {
        val day = days[pagerState.currentPage]
        val coroutineScope = rememberCoroutineScope()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp), // Adds 8.dp space between buttons
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = {
                calendar.update(day)
                scope.launch { snackbarHostState.showSnackbar(message = "Day saved!") }
            }) { Text("Save") }
            if (pagerState.currentPage < 6) {
                val tomorrow = days[pagerState.currentPage + 1]
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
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
                }) { Text("Copy to tomorrow") }
            }
        }
        }

    @Composable
    fun ShowTask(
        task: Task,
        configuration: Configuration,
        day: Day
    ) {
        var showPeepDialogFlag by remember { mutableStateOf(false) }
        var showAddTaskDialogFlag by remember { mutableStateOf(false) }
        var showDeleteTaskDialogFlag by remember { mutableStateOf(false) }

        val col: Color =
            if(task.people.size == 1)
                task.people[0].getCalendarColour(calendar.GC_COLOURS)
            else
                task.getCalendarColour()

        Row(modifier=Modifier
            .fillMaxWidth()
            .background(color = col)) {
            ShowTableCell(text = task.name, weight = column1Weight)

            TextButton(
                onClick = { showPeepDialogFlag = true },
                modifier = Modifier.weight(column2Weight)
            ) {
                Text(task.people.joinToString { peep -> peep.getShortForm() }.ifEmpty { "Assign" })
            }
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
                    AddTaskDialog(calendar=calendar).ShowAddTaskDialog(
                        onDismissRequest = { showAddTaskDialogFlag =false },
                        onAdd = { newTask ->
                            showAddTaskDialogFlag =false
                            day.tasks.add(day.tasks.indexOf(task), newTask)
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
    fun RowScope.ShowTableCell(
        text: String,
        weight: Float,
        centre: Boolean = false
    ) {
        Text(
            text = text,
            textAlign=(if(centre) TextAlign.Center else TextAlign.Left),
            modifier=Modifier
                .weight(weight)
                .padding(8.dp)
        )
    }
}
