package io.github.mistyrinka.miria.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import io.github.mistyrinka.miria.core.model.CalendarEvent
import io.github.mistyrinka.miria.core.model.PendingCalendarEvent
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

class CalendarRepository(private val context: Context) {

    fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun listEvents(startMs: Long, endMs: Long, limit: Int = 30): List<CalendarEvent> {
        if (!hasReadPermission()) return emptyList()
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, startMs)
        ContentUris.appendId(builder, endMs)
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME
        )
        val results = mutableListOf<CalendarEvent>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { c ->
                while (c.moveToNext() && results.size < limit) {
                    val title = c.getString(2)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    results += CalendarEvent(
                        id = c.getLong(0).toString(),
                        calendarId = c.getLong(1),
                        title = title,
                        startMs = c.getLong(3),
                        endMs = c.getLong(4),
                        allDay = c.getInt(5) != 0,
                        location = c.getString(6)?.trim().orEmpty(),
                        description = c.getString(7)?.trim().orEmpty(),
                        calendarName = c.getString(8)?.trim().orEmpty()
                    )
                }
            }
        }
        return results
    }

    fun todayEvents(zone: ZoneId = ZoneId.systemDefault()): List<CalendarEvent> {
        val today = LocalDate.now(zone)
        val startMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return listEvents(startMs, endMs)
    }

    fun upcomingEvents(hoursAhead: Long = 48L, nowMs: Long = System.currentTimeMillis()): List<CalendarEvent> {
        return listEvents(nowMs, nowMs + hoursAhead * 3_600_000L)
    }

    /** Creates an event in the user's primary writable calendar. Caller must obtain explicit user confirmation first. */
    fun createEvent(draft: PendingCalendarEvent): Result<CalendarEvent> {
        if (!hasWritePermission()) {
            return Result.failure(SecurityException("WRITE_CALENDAR not granted"))
        }
        val calendarId = findPrimaryWritableCalendarId()
            ?: return Result.failure(IllegalStateException("No writable calendar found on device"))
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, draft.title.trim())
            put(CalendarContract.Events.DTSTART, draft.startMs)
            put(CalendarContract.Events.DTEND, draft.endMs.coerceAtLeast(draft.startMs + 30 * 60_000L))
            put(CalendarContract.Events.ALL_DAY, if (draft.allDay) 1 else 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            if (draft.location.isNotBlank()) put(CalendarContract.Events.EVENT_LOCATION, draft.location.trim())
            if (draft.notes.isNotBlank()) put(CalendarContract.Events.DESCRIPTION, draft.notes.trim())
        }
        return runCatching {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                ?: error("Calendar insert returned null")
            val eventId = uri.lastPathSegment ?: draft.id
            CalendarEvent(
                id = eventId,
                calendarId = calendarId,
                title = draft.title.trim(),
                startMs = draft.startMs,
                endMs = draft.endMs.coerceAtLeast(draft.startMs + 30 * 60_000L),
                allDay = draft.allDay,
                location = draft.location.trim(),
                description = draft.notes.trim()
            )
        }
    }

    private fun findPrimaryWritableCalendarId(): Long? {
        if (!hasReadPermission()) return null
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Calendars.VISIBLE
        )
        var fallback: Long? = null
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
                arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
                null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val isPrimary = c.getInt(1) != 0
                    val visible = c.getInt(3) != 0
                    if (isPrimary && visible) return id
                    if (fallback == null && visible) fallback = id
                }
            }
        }
        return fallback
    }
}
