package com.lena.leno

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment


import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.widget.Button
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.lena.leno.data.dataClasses.Subject
import com.lena.leno.storage.SubjectStorage


import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.properties.Delegates


data class CalenderEvent(
    val subject: String,
    val room: String,
    val startTimeFormatted: String,
    val endTimeFormatted: String,
    val startLocalDateTime: LocalDateTime,
    val endLocalDateTime: LocalDateTime,
    val isExam: Boolean
    )

class CalendarFragment : Fragment(), GestureDetector.OnGestureListener {
    /*--------------------------------------*/
    /*------------  MEMBER  ----------------*/
    /*--------------------------------------*/
    private val originalCurrentMonday: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY) //später für Button um zur current week zu gelangen
    private var currentMonday: LocalDate = LocalDate.now().with(DayOfWeek.MONDAY)

    private lateinit var calendarRepository: CalendarRepository

    //Member Variablen für Gesture Listener (Scrollen)
    private lateinit var gestureDetector: GestureDetector

    companion object{
        private const val SWIPE_THRESHOLD = 150 //mein Finger muss mindestens SWIPE_THRESHOLD pixel zurücklegen damit ein swipe erkannt wird -> je kleiner die Zahl desto weniger Weg muss zurück gelegt werden
        private const val SWIPE_VELOCITY_THRESHOLD = 100 //Mindestgeschwindigkeit mit der gewischt werden muss -> je kleiner die Zahl desto langsamere Bewegungen werden erkannt
    }

    //Für das Erstellen und löschen von Event-Textviews
    private var eventCounter = 0

    /*---------------------------------------*/
    /*-----------  LIFECYCLE  ---------------*/
    /*---------------------------------------*/
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        calendarRepository = CalendarRepository(requireContext())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        view.post {
            checkCalendarPermissionAndLoad()
        }

        setDates(getDatesThisWeek())
        val btnBack: Button = view.findViewById(R.id.btn_backToThisWeek)
        btnBack.setOnClickListener {
            loadThisWeek()
        }



        gestureDetector = GestureDetector(requireContext(), this)



        /*nur 1x zum Anlegen der Liste:
        val subjects: List<Subject> = listOf(
            Subject("SWEN1", "limeGreen"),
            Subject("AI", "mauve"),
            Subject("ITSEC", "yellow"),
            Subject("PM", "turquoise"),
            Subject("RECHT", "orange"),
            Subject("AWS", "mermaid"),
            Subject("HCD", "LightGreen"),
            Subject("CLCOM", "violet"),
            Subject("VERTS", "lila"),
            Subject("Privat", "blue")
        )

        SubjectStorage.saveSubjects(requireContext(), subjects)

        val subject_List: List<Subject> = SubjectStorage.loadSubjects(requireContext())

        for(subject in subject_List)
        {
            val subject_debugging_string = subject.name + ": " + subject.color
            Log.d("debugging", subject_debugging_string)
        }
        */

        // Touch-Listener auf das Fragment-Root setzen und Events an den GestureDetector weiterreichen
        view.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true // Event konsumiert; wenn du Bereiche hast, die weiterhin Touchs brauchen (Buttons/RecyclerView),
            // musst du ggf. feinere Logik einbauen (z. B. false zurückgeben

        }

    }

    /*------------------------------------*/
    /*--          PERMISSIONS           --*/
    /*------------------------------------*/

    /* Weil der Systemweite Kalenderspeicher geschützt ist muss eine Anfrage an die Userin gestellt werden,
    ob die App darauf zugreifen darf

    Wenn die Nutzerin den Zugriff erlaubt, wird die Berechtigung in Androids Permissions-Manager gespeichert.
    Ich muss diese Entscheidung also nicht selbst verwalten (wäre dann wohl auch zu leicht manipulierbar)
    */
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                //loadCalendarEvents()
            } else {
                Toast.makeText(requireContext(), "Kalender-Berechtigung verweigert", Toast.LENGTH_LONG).show()
            }
        }

    private fun checkCalendarPermissionAndLoad() {
        when {
            // 1️⃣ Permission schon erlaubt → direkt laden
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED -> {
                //Toast.makeText(requireContext(), "Erlaubnis auf Kalender zuzugreifen bereits erteilt", Toast.LENGTH_LONG).show()
                loadCalendarEvents()
            }

            // 2️⃣ User hat schon mal abgelehnt → Hinweis geben
            shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR) -> {
                Toast.makeText(requireContext(), "Bitte erlaube den Kalenderzugriff", Toast.LENGTH_LONG).show()
                requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            }

            // 3️⃣ Noch nie gefragt → direkt fragen
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
            }
        }
    }

    /*------------------------------------*/
    /*--             DATUM              --*/
    /*------------------------------------*/
    private fun setDates(weekDates: List<LocalDate>)
    {
        val dateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.") // z.B. 16.08.

        if (weekDates.isNotEmpty()) {
            currentMonday = weekDates[0]
        }

        val textViewMonday = view?.findViewById<TextView>(R.id.textViewDateMo)
        textViewMonday?.text = weekDates[0].format(dateTimeFormatter)

        val textViewTuesday = view?.findViewById<TextView>(R.id.textViewDateTu)
        textViewTuesday?.text = weekDates[1].format(dateTimeFormatter)

        val textViewWednesday = view?.findViewById<TextView>(R.id.textViewDateWe)
        textViewWednesday?.text = weekDates[2].format(dateTimeFormatter)

        val textViewThursday = view?.findViewById<TextView>(R.id.textViewDateTh)
        textViewThursday?.text = weekDates[3].format(dateTimeFormatter)

        val textViewFriday = view?.findViewById<TextView>(R.id.textViewDateFr)
        textViewFriday?.text = weekDates[4].format(dateTimeFormatter)

        val textViewSaturday = view?.findViewById<TextView>(R.id.textViewDateSa)
        textViewSaturday?.text = weekDates[5].format(dateTimeFormatter)

        val textViewSunday = view?.findViewById<TextView>(R.id.textViewDateSu)
        textViewSunday?.text = weekDates[6].format(dateTimeFormatter)
    }

    private fun getDatesThisWeek(): List<LocalDate>
    {
        return (0..6).map { currentMonday.plusDays(it.toLong()) }
    }

    private fun getDatesNextWeek(): List<LocalDate>
    {
        currentMonday = currentMonday.plusWeeks(1)
        return getDatesThisWeek()
    }

    private fun getDatesLastWeek():List<LocalDate>
    {
        currentMonday = currentMonday.minusWeeks(1)
        return getDatesThisWeek()
    }

    private fun loadThisWeek() {
        currentMonday = originalCurrentMonday;
        clearCalendar();
        loadCalendarEvents();
        setDates(getDatesThisWeek());
    }

    /*------------------------------------*/
    /*--             EVENTS             --*/
    /*------------------------------------*/
    private fun loadCalendarEvents() {
        val events: List<CalenderEvent> = filterEvents()
        val firstTime: LocalDateTime = currentMonday.atTime(LocalTime.MIN)
        val lastTime: LocalDateTime = currentMonday.plusDays(6).atTime(LocalTime.MAX)

        /*Höhe Idee: ich finde die Größe einer Stunde, rechne diese durch 60 damit ich die höhe einer Minute habe, finde heraus wie viele Minuten ein Event hat und berechne so die Höhe
                heightOneMinute habe ich außerhalb des IfScope damit ich es auch bei der berechnung der Verschiebung (margin) zur Verfügung habe*/
        var heightPx = 0
        var heightOneMinutePx = 0
        val heightOneHourPx = view?.findViewById<TextView>(R.id.textViewTime7)?.height

        if(LocalDate.now() in getDatesThisWeek())
        {
            markToday();
        }

        for(event in events)
        {
            if(event.startLocalDateTime > firstTime && event.endLocalDateTime < lastTime)
            {
                //Event Eigenschaften (Position und Textinhalt und sowas) extrahieren
                val weekDayID = getWeekdayID(event.startLocalDateTime)
                val timeID = getTimeID(event.startLocalDateTime)

                //Höhe des Events berechnen
                if(heightOneHourPx != null)
                {
                    //var debugging: String = "height of 1 hour: " + heightOneHourPx
                    //Log.d("debugging", debugging)
                    heightOneMinutePx = heightOneHourPx/60
                    val durationInMinutes: Int = Duration.between(event.startLocalDateTime, event.endLocalDateTime).toMinutes().toInt()

                    heightPx = heightOneMinutePx * durationInMinutes
                    //debugging = "height of this subject: " + heightPx
                    //Log.d("debugging", debugging)
                }
                else
                {
                    heightPx = 125 //Höhe einer Stunde auf meinem Handy lol
                }


                /*Verschiebung*/
                val minutesOfTime : Int = event.startLocalDateTime.minute
                val marginTop = minutesOfTime * heightOneMinutePx

                /*color*/
                val colorInt = SubjectStorage.getSubjectColor(requireContext(), event.subject)

                /*text*/
                val viewText = event.startTimeFormatted + "\n" + event.subject + "\n" + event.room + "\n" + event.endTimeFormatted //ToDo Überarbeiten sehr einfache Form zum testen

                var textColor = R.color.white

                var borderColor = R.color.white

                if(event.isExam)
                {
                    borderColor = R.color.important
                }

                //das neue Event mit den Korrekten Eigenschaften als textview erstellen
                val newEventTextView = TextView(requireContext()).apply {
                    layoutParams = ConstraintLayout.LayoutParams(
                        0, // ="0dp"(ich gebe es in Pixeln an und es wird dann in dp übersetzt
                        heightPx //
                    ).apply {
                        tag = "TextViewEvent$eventCounter"
                        // Constraints
                        topToTop = timeID
                        startToStart = weekDayID
                        endToEnd = weekDayID

                        // Margins - > Top margin ändern um es innerhalb der Stunde zu verschieben.
                        setMargins(0, marginTop, 8, 0)
                    }
                    setOnLongClickListener {
                        showEventDetailedView(event)
                        true // sagt Android: "ich habe den LongClick verarbeitet"
                    }

                }
                //Border-Farbe - Examen Markieren
                val drawable = GradientDrawable().apply {
                    setColor(colorInt) // Hintergrundfarbe
                    setStroke(4, ContextCompat.getColor(requireContext(), borderColor)) // Rahmenfarbe
                }
                newEventTextView.background = drawable

                newEventTextView.setTextColor(ContextCompat.getColor(requireContext(), textColor))
                newEventTextView.text = viewText
                newEventTextView.textAlignment = View.TEXT_ALIGNMENT_CENTER
                newEventTextView.textSize = 12f

                (view as ViewGroup).addView(newEventTextView)
            }
            eventCounter++
        }

    }


    private fun clearCalendar() {
        val parentLayout = view as ViewGroup
        val childrenToRemove = mutableListOf<View>()

        for (i in 0 until parentLayout.childCount) {
            val child = parentLayout.getChildAt(i)
            if (child.tag?.toString()?.startsWith("TextViewEvent") == true
                || child.tag?.toString() == "TodayHighlight") {
                childrenToRemove.add(child)
            }
        }

        childrenToRemove.forEach { parentLayout.removeView(it) }
        eventCounter = 0 // Zähler zurücksetzen

    }


    private fun markToday() {
        val (startId, endId) = getWeekdayBounds(LocalDateTime.now())

        val todayBlock = View(requireContext()).apply {
            layoutParams = ConstraintLayout.LayoutParams(
                0, // 0 damit durch Constraint bestimmt
                0  // 0 damit durch Constraint bestimmt
            ).apply {
                // Constraints:
                topToTop = R.id.textViewDateMo /*so ist datum auch markiert andere Option: R.id.textViewTime7  = momentan niedrigste Zeit */
                bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID
                startToStart = startId
                endToEnd = endId
            }

            setBackgroundColor(
                ContextCompat.getColor(requireContext(), R.color.soft_blue)
            )
            alpha = 0.2f // Hintergrundfarbe transparent gemacht

            tag = "TodayHighlight"
        }

        (view as ViewGroup).addView(todayBlock)
    }



    /*--------------------------------------------------------------------*/
    /*--          HILFSFUNKTIONEN FÜR EVENT-TEXTVIEW-ERSTELLUNG         --*/
    /*--------------------------------------------------------------------*/

    private fun getWeekdayID(dateTime: LocalDateTime): Int {
        return when (dateTime.dayOfWeek) {
            DayOfWeek.MONDAY -> R.id.textViewMonday
            DayOfWeek.TUESDAY -> R.id.textViewTuesday
            DayOfWeek.WEDNESDAY -> R.id.textViewWednesday
            DayOfWeek.THURSDAY -> R.id.textViewThursday
            DayOfWeek.FRIDAY -> R.id.textViewFriday
            DayOfWeek.SATURDAY -> R.id.textViewSaturday
            DayOfWeek.SUNDAY -> R.id.textViewSunday
        }
    }

    private fun getWeekdayBounds(dateTime: LocalDateTime): Pair<Int, Int> {
        return when (dateTime.dayOfWeek) {
            DayOfWeek.MONDAY -> Pair(R.id.lineLeftToMo, R.id.textViewMonday)
            DayOfWeek.TUESDAY -> Pair(R.id.lineLeftToTu, R.id.textViewTuesday)
            DayOfWeek.WEDNESDAY -> Pair(R.id.lineLeftToWe, R.id.textViewWednesday)
            DayOfWeek.THURSDAY -> Pair(R.id.lineLeftToTh, R.id.textViewThursday)
            DayOfWeek.FRIDAY -> Pair(R.id.lineLeftToFr, R.id.textViewFriday)
            DayOfWeek.SATURDAY -> Pair(R.id.lineLeftToSa, R.id.textViewSaturday)
            DayOfWeek.SUNDAY -> Pair(R.id.lineLeftToSu, R.id.textViewSunday)
        }
    }

    private fun getTimeID(dateTime: LocalDateTime): Int {
        return when (dateTime.hour) {
            7 -> R.id.textViewTime7
            8 -> R.id.textViewTime8
            9 -> R.id.textViewTime9
            10 -> R.id.textViewTime10
            11 -> R.id.textViewTime11
            12 -> R.id.textViewTime12
            13 -> R.id.textViewTime13
            14 -> R.id.textViewTime14
            15 -> R.id.textViewTime15
            16 -> R.id.textViewTime16
            17 -> R.id.textViewTime17
            18 -> R.id.textViewTime18
            19 -> R.id.textViewTime19
            20 -> R.id.textViewTime20
            else -> R.id.textViewTime7 // Default, falls Stunde außerhalb 7–20
        }
    }

    private fun filterEvents() : List<CalenderEvent>
    {
        val filteredEvents = mutableListOf<CalenderEvent>()
        val events = calendarRepository.getLvPlanEvents() /*ich bekomme eine Liste mit EventInfo-Objekten: data class EventInfo(val title: String, val start: Long, val end: Long)*/

        for(event in events)
        {
            //Extraktion der relevanten Parts aus den Events
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            var startRaw = event.start
            var endRaw = event.end
            var titleRaw = event.title

            //Log.d("Debugging", titleRaw)
            var isExam = false
            if(titleRaw.contains("EXAM"))
            {
                isExam = true

                titleRaw = titleRaw.replace("EXAM-", "")
                titleRaw = titleRaw.replace("-EXAM", "")
                titleRaw = titleRaw.replace("EXAM", "")
            }

            val startTimestamp = Date(startRaw)
            val startFormatted = timeFormat.format(startTimestamp)
            val startLocalDateTime: LocalDateTime = Instant.ofEpochMilli(startRaw)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()

            val endTimestamp = Date(endRaw)
            val endFormatted = timeFormat.format(endTimestamp)
            val endLocalDateTime: LocalDateTime = Instant.ofEpochMilli(endRaw)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()

            //Subject Name soll nur auf das Kürzel reduziert werden
            val titleParts = titleRaw.split("  ")
            var subjectName = titleParts[0]
            val subjectList = SubjectStorage.loadSubjects(requireContext())
            for (subject in subjectList)
            {
                if (subjectName.contains((subject.name)))
                {
                    subjectName = subject.name
                    break
                }
            }

            var roomRaw = titleParts.getOrNull(1) ?: ""
            var roomParts = roomRaw.split(" ")
            roomRaw = roomParts.getOrNull(0) ?: ""
            roomParts = roomRaw.split("_")
            val room = roomParts.getOrNull(1)?: roomParts.getOrNull(0)?: ""

            //Debugging:
            //val string = "Subject: " + subjectName + " room: " + room +" start: " + startFormatted.toString()  + " end: " + endFormatted.toString() + "\n"
            //Log.d("Event: ", string)

            val newEvent = CalenderEvent(subjectName, room, startFormatted, endFormatted, startLocalDateTime, endLocalDateTime, isExam)
            filteredEvents.add(newEvent)
        }

        //Toast.makeText(requireContext(), "432 erreicht", Toast.LENGTH_LONG).show()

        return filteredEvents
    }

    /*------------------------------------------------------------*/
    /*--          HILFSFUNKTIONEN FÜR EVENT-BEARBEITUNG         --*/
    /*------------------------------------------------------------*/
    private fun showEventDetailedView(event: CalenderEvent)
    {
        
    }


    /*-----------------------------------------*/
    /*--          GESTURE LISTENER           --*/
    /*-----------------------------------------*/

    //Die Folgenden Funktion sind Member Funktionen des OnGestureListeners. Ich muss sie alle implementieren um ihn verwenden zu können.
    //Alle die ich nicht brauche returne ich einfach false
    override fun onDown(e: MotionEvent): Boolean { //Muss implementiert sein für Gesture Listener
        // notwendig, damit weitere Gesten (z.B. onFling) erkannt werden
        return true
    }

    override fun onShowPress(e: MotionEvent) { //Muss implementiert sein für Gesture Listener
        //nicht benötigt
    }

    override fun onSingleTapUp(e: MotionEvent): Boolean { //Muss implementiert sein für Gesture Listener
        return false
    }

    override fun onScroll( //Muss implementiert sein für Gesture Listener
        e1: MotionEvent?,
        e2: MotionEvent,
        distanceX: Float,
        distanceY: Float
    ): Boolean {
        return false
    }

    override fun onLongPress(e: MotionEvent) { //Muss implementiert sein für Gesture Listener
        //nicht benötigt
    }

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float
    ): Boolean {

        if (e1 == null) return false

        val diffY = e2.y - e1.y
        val diffX = e2.x - e1.x

        if(kotlin.math.abs(diffY) > kotlin.math.abs(diffX)
            && kotlin.math.abs(diffY) > SWIPE_THRESHOLD
            && kotlin.math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD){

            if(diffY < 0) onSwipeUp() else onSwipeDown()
            return true
        }
        return false
    }

    /*-----------------------------------------*/
    /*--          SWIPE CALLBACKS            --*/
    /*-----------------------------------------*/

    private fun onSwipeUp()
    {
        val nextWeek = getDatesNextWeek()
        setDates(nextWeek)
        //Toast.makeText(requireContext(), "Nächste Woche geladen", Toast.LENGTH_SHORT).show()

        clearCalendar()
        loadCalendarEvents()
    }

    private fun onSwipeDown()
    {
        val lastWeek = getDatesLastWeek()
        setDates(lastWeek)
        //Toast.makeText(requireContext(), "Vorige Woche geladen", Toast.LENGTH_SHORT).show()

        clearCalendar()
        loadCalendarEvents()
    }

}
