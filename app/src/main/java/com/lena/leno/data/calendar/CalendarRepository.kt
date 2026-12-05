package com.lena.leno

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
/*Calendar Contract ist eine Android internen API mit der ich auf den systemweiten Android Kalenderspeicher zugreifen kann
Im systemweiten Kalenderspeicher befindet sich der von DAVx5 heruntergeladene Lehrveranstalltungsplan
https://developer.android.com/reference/kotlin/android/provider/CalendarContract*/


/*ich erstelle eine eigene Klasse (CalendarRepository), die den Kalender mit den Lehrplaninformationen aus dem Kalenderspeicher holt.
Aus dem entsprechenden Kalender kann ich dann die einzelnen Einträge herausfiltern

diese kann ich dann in eine Array-Variable in meiner Klasse speichern?
und dann von anderen Files aus auf diese Atrray-Variable zugreifen
    -> dafür muss ich die klasse als Singleton implementieren oder mit Dependency Injection arbeiten beziehungsweise CalendarRepository als Parameter übergeben ?

Besser:
    CalendarRepository enthält Methoden wie getEventsFromCalendar() → UI oder ViewModel ruft das auf und bekommt eine Liste zurück.
    Nicht dauerhaft im Repository speichern, sondern bei Bedarf laden (dann sind die Daten immer aktuell).
*/

//Data Classes
data class EventInfo(val title: String, val start: Long, val end: Long)
data class CalendarInfo(val id: Long, val name: String, val account: String)

//

class CalendarRepository(private val context: Context) {

    private fun getLvPlanCalendar(): CalendarInfo? { /*returniert den Kalender mit dem Namen LVPlan , wenn es ihn findet, ansonsten retoruniert die Funktion NULL*/

        //Parameter für die Query werden vorbereitet:
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME
        )

        // Filter: Nur DAVx⁵-Kalender UND Name enthält "LVPlan"
        val selection = "${CalendarContract.Calendars.ACCOUNT_TYPE} = ? AND " +
                "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} = ?"
        val selectionArgs = arrayOf(
            "bitfire.at.davdroid", // der DAVx⁵ Kalendertyp
            "LVPlan"               // genau dieser Name
        )

        //QUERY
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,         // 1️⃣ Von wo lesen (FROM)?
            projection,                                     // 2️⃣ Welche Spalten will ich haben (SELECT)? -> Oben festgelegt: wir wollen die Spalten: _ID, CALENDAR_DISPLAY_NAME und ACCOUNT_NAME
            selection,                                      // 3️⃣ Filter-Bedingung (WHERE)
            selectionArgs,                                  // 4️⃣ Werte für den Filter (Platzhalter)
            null                                   // 5️⃣ Sortierung (ORDER BY)
        )?.use { cursor -> //diese Zeile: Führt die Query aus und gibt ein Cursor-Objekt zurück → das ist im Prinzip ein Pointer auf die Ergebnisliste.


            if (cursor.moveToFirst()) { //wenn der Kalender gefunden wurde - aka der curser auf etwas zeigt
                val idIndex = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                val nameIndex = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIndex = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)

                val id = cursor.getLong(idIndex)
                val name = cursor.getString(nameIndex)
                val account = cursor.getString(accountIndex)
                return CalendarInfo(id, name, account)
            }
        }
        return null
    }

    private fun getEventsFromCalendar(calendarId: Long): List<EventInfo> {
        val projection = arrayOf(   /*der Name Projection, weil es sich um eine SQL abfrage hält, wir "Projezieren" einen Auschnitt der eigentlichen Datenbank*/
            CalendarContract.Events._ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND
        )

        val selection = "${CalendarContract.Events.CALENDAR_ID} = ?"
        val selectionArgs = arrayOf(calendarId.toString())

        val events = mutableListOf<EventInfo>()

        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${CalendarContract.Events.DTSTART} ASC"
        )?.use { cursor ->
            val titleIndex = cursor.getColumnIndex(CalendarContract.Events.TITLE)
            val startIndex = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
            val endIndex = cursor.getColumnIndex(CalendarContract.Events.DTEND)

            while (cursor.moveToNext()) {
                val title = cursor.getString(titleIndex) ?: "(Ohne Titel)"
                val start = cursor.getLong(startIndex)
                val end = cursor.getLong(endIndex)
                events.add(EventInfo(title, start, end))
            }
        }

        return events
    }

    /*Diese Methode kann in anderen Files einfach aufgerufen werden und gibt (sofern der Kalender gefunden wurde und er Events enthält) eine Liste der events zurück*/
    fun getLvPlanEvents(): List<EventInfo> {
        val calendar = getLvPlanCalendar()
        return if (calendar != null) {
            getEventsFromCalendar(calendar.id)
        } else {
            emptyList()
        }
    }

    /*Temporäre Testmethode*/
    fun printAllCalendars() {
        val cursor = context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Calendars.ACCOUNT_TYPE
            ),
            null,
            null,
            null
        )

        cursor?.use {
            while (it.moveToNext()) {
                val id = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accountIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)

                val name = cursor.getString(nameIndex)
                val account = cursor.getString(accountIndex)
                val type = cursor.getString(typeIndex)

                println("Kalender: id=$id, name=$name, account=$account, type=$type")
            }
        }
    } /*Ende der Temporären Testmethode*/
}