package com.mackiea.weekmaster

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.snapshots.SnapshotStateList
import java.time.LocalDate
import java.time.ZoneId

class GoogleCalendar() {

    private lateinit var contentResolver: ContentResolver
    private lateinit var configuration: Configuration
    var calendarId = -1L

    fun init(configuration: Configuration, contentResolver: ContentResolver) {
        this.configuration = configuration
        this.contentResolver = contentResolver
    }

    fun getCalendarId(name: String): Long {
        if (calendarId != -1L) {
            return calendarId
        }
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
                if (it.getString(1).equals(name)) {
                    calendarId = it.getLong(0)
                    break
                }
            }
        }
        return calendarId
    }

    fun readEvents(day: Day): SnapshotStateList<Task> {
        val id = getCalendarId(name = "Daily Checklist")

        val projection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.RRULE,
            CalendarContract.Events.DTSTART
        )

        // Only get recurring events that aren't deleted
        /*
        val selection = """
         ${CalendarContract.Events.RRULE} IS NOT NULL
         AND ${CalendarContract.Events.RRULE} != ''
         AND ${CalendarContract.Events.DELETED} = 0
         AND ${CalendarContract.Events.CALENDAR_ID} = $id
        """
        */
        val selection = """
         ${CalendarContract.Events.DELETED} = 0
         AND ${CalendarContract.Events.CALENDAR_ID} = $id
        """

        val cursor = contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            null,
            null
        )

        val eventsData = mutableListOf<Array<String>>()
        cursor?.use {
            while (it.moveToNext()) {
                val s = it.getString(1)
                val id = readInstance(
                    eventId = it.getInt(0),
                    day = day
                )
                if (id.isNotEmpty()) {
                    eventsData.add(element = id)
                }
            }
        }
        cursor?.close()
        eventsData.sortWith(compareBy { idtitle -> idtitle[1] })

        val tasks = SnapshotStateList<Task>()
        eventsData.forEach { eventData ->
            println(eventData[1])
            val titleSplit = eventData[1].split(' ', limit = 2)
            val ordinator = titleSplit[0].trim()
            val name = titleSplit[1].substringBeforeLast('-').trim()
            val who = titleSplit[1].substringAfterLast('-').split(',')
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
                    people = peeps
                )
            )

        }
        return tasks
    }

    fun readInstance(eventId: Int, day: Day): Array<String> {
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
            val data = arrayOf(eventId.toString(), cur.getString(0))
            cur.close()
            return data
        }
        cur?.close()
        return emptyArray()
    }

    fun updateTask(task: Task) {
        val values = ContentValues().apply {
            put(CalendarContract.Events.TITLE, task.toTitle())
        }
        val updateUri: Uri =
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, task.id)
        val rows: Int = contentResolver.update(updateUri, values, null, null)
        println("$rows updated.")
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
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.ALL_DAY, 1)
                put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
            }

            val uri = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if(uri?.lastPathSegment != null) {
                task.id = uri.lastPathSegment?.toLong()!!
                println("Saved '${task.name}'")
            }
        }
    }
}