package com.mackiea.weekmaster

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.time.ZoneId

class GoogleCalendar {
    private lateinit var contentResolver: ContentResolver
    private lateinit var configuration: Configuration

    lateinit var currentCalendar: Entry

    var GC_COLOURS: MutableMap<Int, Color> = mutableMapOf()

    class Entry(val id: Long, val name: String) {
        override fun toString(): String {
            return name
        }
    }

    fun init(configuration: Configuration, contentResolver: ContentResolver) {
        this.configuration = configuration
        this.contentResolver = contentResolver
        getColours()
        readAvailableCalendars()
    }

    var calendars: MutableList<Entry> = mutableListOf()
    fun readAvailableCalendars() {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
        )
        val cursor = contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            null
        )

        cursor?.use {
            while (it.moveToNext()) {
                calendars.add(Entry(id=it.getLong(0), name=it.getString(1)))
            }
            calendars.sortBy { entry -> entry.name }
            println(calendars)
        }
    }
    fun getCalendar(name: String): Entry? {
        for(calendar in calendars) {
            if (calendar.name == name) {
                currentCalendar = calendar
                return currentCalendar
            }
        }
        return null
    }

    fun readEvents(day: Day, calendar: String): SnapshotStateList<Task> {
        val tasks = SnapshotStateList<Task>()
        val cal: Entry = getCalendar(name = "Daily Checklist") ?: return tasks

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.EVENT_COLOR_KEY
        )

        // Only get recurring events that aren't deleted
        val selection = """
         ${CalendarContract.Events.DELETED} = 0
         AND ${CalendarContract.Events.CALENDAR_ID} = ${cal.id}
        """

        val cursor = contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            null,
            null
        )

        val eventsData = mutableListOf<MutableList<String>>()
        cursor?.use {
            while (it.moveToNext()) {
                val data = readInstance(
                    eventId = it.getInt(0),
                    day = day
                )
                if (data.isNotEmpty()) {
                    val taskColour = it.getString(4)
                    if(taskColour != null)  data.add(taskColour)
                    eventsData.add(element = data)
                }
            }
        }
        cursor?.close()
        eventsData.sortWith(compareBy { idTitle -> idTitle[1] })

        eventsData.forEach { eventData ->
            println(eventData[1])
            val titleSplit = eventData[1].split(' ', limit = 2)

            val ordinator = if(titleSplit.size == 2) titleSplit[0].trim() else ""
            val nameAndWho = if(titleSplit.size == 2) titleSplit[1].trim() else titleSplit[0].trim()
            val name =
                if(nameAndWho.contains('-'))
                    nameAndWho.substringBeforeLast('-').trim()
                else
                    nameAndWho
            val who =
            if(nameAndWho.contains('-'))
                nameAndWho.substringAfterLast('-').split(',')
            else
                emptyList()
            val peeps = mutableListOf<Peep>()
            who.forEach {
                val peep = configuration.getPeep(it.trim())
                if (peep != null) {
                    peeps.add(peep)
                }
            }
            tasks.add(
                Task(
                    id = eventData[0].toLong(),
                    ordinator = ordinator,
                    name = name,
                    people = peeps,
                    calendarColour = if(eventData.size > 2) eventData[2].toInt() else 0,
                    this
                )
            )

        }
        return tasks
    }

    fun readInstance(eventId: Int, day: Day): MutableList<String> {
        val projection: Array<String> = arrayOf(
            CalendarContract.Instances.TITLE
        )
        // Specify the date range you want to search for recurring
        // event instances
        val start = day.date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli() + 1
        val end = day.date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli() - 1

        val selection = "${CalendarContract.Instances.EVENT_ID} = ?"
        val selectionArgs: Array<String> = arrayOf(eventId.toString())

        val builder: Uri.Builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, start)
        ContentUris.appendId(builder, end)

        val cur: Cursor? = contentResolver.query(
            builder.build(),
            projection,
            selection,
            selectionArgs, null
        )
        if (cur?.moveToNext() == true) {
            val data = mutableListOf<String>(eventId.toString(), cur.getString(0))
            cur.close()
            return data
        }
        cur?.close()
        return mutableListOf()
    }

    fun deleteAll(day: Day) {
        var rows = 0
        day.tasks.forEach {
            if (it.id > 0) {
                val deleteUri: Uri =
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it.id)
                rows += contentResolver.delete(deleteUri, null, null)
            }
        }
        day.deletedIds.forEach {
            val deleteUri: Uri =
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, it)
            rows += contentResolver.delete(deleteUri, null, null)
        }
        println("$rows deleted.")
    }

    fun update(day: Day) {
        deleteAll(day = day)
        var ordinator = 'A'
        day.tasks.forEach { task ->
            val startMillis = day.date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()


            val endMillis = day.date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

            val values = ContentValues().apply {
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.TITLE, task.toTitle(ordinator=ordinator++.toString()))
                put(CalendarContract.Events.CALENDAR_ID, currentCalendar.id)
                put(CalendarContract.Events.ALL_DAY, 1)
                put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                if(task.calendarColour != 0)
                    put(CalendarContract.Events.EVENT_COLOR_KEY, task.calendarColour)
            }

            println("Saving ${task.calendarColour} which is ${GC_COLOURS[task.calendarColour]!!.toArgb().toHexString()}")
            val uri = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if(uri?.lastPathSegment != null) {
                task.id = uri.lastPathSegment?.toLong()!!
                println("Saved '${task.name}'")
            }
        }
    }

    fun getColours() {
        contentResolver.query(
            CalendarContract.Colors.CONTENT_URI,
            arrayOf(
                CalendarContract.Colors.ACCOUNT_NAME,
                CalendarContract.Colors.COLOR_KEY,
                CalendarContract.Colors.COLOR,
            ),
            "${CalendarContract.Colors.COLOR_TYPE} = ?",
            arrayOf(1.toString()),
            null
        )?.use { cursor ->
            println("CalColors: Total colors found: ${cursor.count}")
            while (cursor.moveToNext()) {
                println("CalColors: Account: ${cursor.getString(0)}, Key: ${cursor.getString(1)}, Color: ${cursor.getInt(2)}")
                GC_COLOURS[cursor.getInt(1)] = Color(cursor.getInt(2))
            }
        }
    }

    /*
    fun getAvailableCalendarColors(
        contentResolver: ContentResolver,
        accountName: String
    ): List<CalendarPaletteColor> {
        val colors = mutableListOf<CalendarPaletteColor>()
        val projection = arrayOf(
            CalendarContract.Colors.COLOR_KEY,
            CalendarContract.Colors.COLOR
        )

        // Filter for a specific Google account and only calendar-type colors (not event colors)
        val selection = "${CalendarContract.Colors.ACCOUNT_NAME} = ? AND " +
                "${CalendarContract.Colors.ACCOUNT_TYPE} = ? AND " +
                "${CalendarContract.Colors.COLOR_TYPE} = ?"
        val selectionArgs = arrayOf(
            accountName,
            "com.google",
            CalendarContract.Colors.TYPE_CALENDAR.toString()
        )

        contentResolver.query(
            CalendarContract.Colors.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            val keyIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.COLOR_KEY)
            val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Colors.COLOR)

            while (cursor.moveToNext()) {
                colors.add(
                    CalendarPaletteColor(
                        colorKey = cursor.getString(keyIdx),
                        colorInt = cursor.getInt(colorIdx)
                    )
                )
            }
        }
        return colors
    }
    */
}