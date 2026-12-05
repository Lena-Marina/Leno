package com.lena.leno

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import androidx.work.WorkManager
import com.lena.leno.storage.DeleteDoneToDosWorker
import com.lena.leno.storage.ToDoStorage
import com.lena.leno.ui.Adapter.ToDoAdapter
import com.lena.leno.data.dataClasses.ToDo
import com.lena.leno.storage.SubjectStorage
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit



class TodoFragment : Fragment() {


    private lateinit var lvToDoList : ListView
    private lateinit var btnAddToDo : FloatingActionButton
    private lateinit var arrToDos : ArrayList<ToDo>
    private lateinit var itemAdapter: ToDoAdapter


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        return inflater.inflate(R.layout.fragment_todo, container, false) //adds the ADD-Button?
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        lvToDoList = view.findViewById(R.id.lv_toDoList)
        arrToDos = ToDoStorage.loadToDos(requireContext()) //holt to do liste aus JSON

        //arrToDos.add(ToDo("Moodle Test","Sinf",  LocalDate.of(2025, 8, 10), true ))



        //Konstruktor des ToDoAdapters wird aufgerufen (und die einzelnen To-Do-Views werden erstellt)
        itemAdapter = ToDoAdapter(requireContext(), arrToDos,
            onCheckChanged = { updatedToDo ->
                ToDoStorage.saveToDos(requireContext(), arrToDos)
            },
            onLongClick = { toDo ->
                showToDoOptionsDialog(toDo)
            }
        )

        //die List view erhält die erstellten To-Do-Views
        lvToDoList.adapter = itemAdapter


        btnAddToDo = view.findViewById(R.id.btn_AddToDo)
        btnAddToDo.setOnClickListener {
            val builder = AlertDialog.Builder(requireContext())
            builder.setTitle("Neues To-Do hinzufügen")

            // Container für alle Eingaben
            val layout = LinearLayout(requireContext())
            layout.orientation = LinearLayout.VERTICAL
            layout.setPadding(50, 40, 50, 10)

            // Eingabefeld: Fach
            val subjects = SubjectStorage.loadSubjects(requireContext()).map { it.name }

            val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, subjects)

            val spinnerSubject = AutoCompleteTextView(requireContext()).apply {
                setAdapter(adapter)
                hint = "Fach wählen"
                threshold = 0 // Normal werden erst Vorschläge gezeigt, wenn threshold viele Zeichen angezeigt werden
                isFocusable = true
                isFocusableInTouchMode = false

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 16
                }

                setOnClickListener { showDropDown() } //Beim anklicken wird sofort das Dropdown menü geöffnet
            }

// Füge es in deinen Dialog-Container ein
            layout.addView(spinnerSubject)

            // Eingabefeld: Aufgabe
            val etName = EditText(requireContext())
            etName.hint = "To-Do"
            layout.addView(etName)

            // Eingabefeld: Abgabefrist
            val etDueDate = EditText(requireContext())
            etDueDate.hint = "Abgabefrist"
            etDueDate.isFocusable = false  // verhindern, dass Tastatur aufgeht
            layout.addView(etDueDate)

            // 📅 Datum auswählen per DatePickerDialog
            etDueDate.setOnClickListener {
                val calendar = Calendar.getInstance()
                val year = calendar.get(Calendar.YEAR)
                val month = calendar.get(Calendar.MONTH)
                val day = calendar.get(Calendar.DAY_OF_MONTH)

                DatePickerDialog(requireContext(), { _, y, m, d ->
                    val selectedDate = String.format("%02d.%02d.%04d", d, m + 1, y)
                    etDueDate.setText(selectedDate)
                }, year, month, day).show()
            }

            builder.setView(layout)

            // 🟩 "Hinzufügen"-Button
            builder.setPositiveButton("Hinzufügen") { _, _ ->
                val name = etName.text.toString().trim()
                val subject = spinnerSubject.text.toString().trim()/*etSubject.text.toString().trim()*/
                val dateStr = etDueDate.text.toString().trim()

                when {
                    name.isEmpty() -> Toast.makeText(requireContext(), "To-Do darf nicht leer sein", Toast.LENGTH_SHORT).show()
                    subject.isEmpty() -> Toast.makeText(requireContext(), "Bitte wähle ein Fach", Toast.LENGTH_SHORT).show()
                    else -> {
                        try {
                            val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
                            val dueDate = LocalDate.parse(dateStr, formatter)

                            val newToDo = ToDo(name, subject, dueDate, false)
                            arrToDos.add(newToDo)
                            arrToDos.sortBy { it.dueDate }
                            itemAdapter.notifyDataSetChanged() //erstellt einen view aus dem neuen To-Do
                            lvToDoList.smoothScrollToPosition(arrToDos.size - 1) //scrolled zum neuen To-Do
                            ToDoStorage.saveToDos(requireContext(), arrToDos)
                        } catch (e: Exception) {
                            Toast.makeText(requireContext(), "Ungültiges Datum", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            builder.setNegativeButton("Abbrechen", null)
            builder.show()
        }

        val dailyRequest = PeriodicWorkRequestBuilder<DeleteDoneToDosWorker>(
            1, TimeUnit.DAYS
        ).setInitialDelay(calculateInitialDelay(3), TimeUnit.MINUTES) // 3 = Uhrzeit 3:00 Uhr
            .build()

        WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
            "delete_done_todos",
            ExistingPeriodicWorkPolicy.REPLACE, //optionen: REPLACE and KEEP siehe: https://stackoverflow.com/questions/51627960/android-work-manager-difference-between-existingperiodicworkpolicy-keep-and-r
            dailyRequest
        )


    }

    private fun calculateInitialDelay(hour: Int): Long {
        val now = LocalDateTime.now()
        var runTime = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
        if (now >= runTime) {
            runTime = runTime.plusDays(1)
        }
        return Duration.between(now, runTime).toMinutes()
    }


    private fun showToDoOptionsDialog(toDo: ToDo) {
        val options = arrayOf("Anpassen", "Löschen", "Abbrechen")
        AlertDialog.Builder(requireContext())
            .setTitle("To-Do Optionen")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> showEditDialog(toDo)    // Anpassen
                    1 -> deleteToDo(toDo)        // Löschen
                    2 -> dialog.dismiss()        // Abbrechen
                }
            }
            .show()
    }

    private fun deleteToDo(toDo: ToDo) {
        arrToDos.remove(toDo)
        itemAdapter.notifyDataSetChanged()
        ToDoStorage.saveToDos(requireContext(), arrToDos)
        Toast.makeText(requireContext(), "To-Do gelöscht", Toast.LENGTH_SHORT).show()
    }

    private fun showEditDialog(toDo: ToDo) {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("To-Do anpassen")

        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
        }

        // Eingabefeld: Fach
        val subjects = SubjectStorage.loadSubjects(requireContext()).map { it.name }

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, subjects)

        val spinnerSubject = AutoCompleteTextView(requireContext()).apply {
            setAdapter(adapter)
            hint = "Fach wählen"
            threshold = 0 // Normal werden erst Vorschläge gezeigt, wenn threshold viele Zeichen angezeigt werden
            isFocusable = true
            isFocusableInTouchMode = false

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }

            setOnClickListener { showDropDown() } //Beim anklicken wird sofort das Dropdown menü geöffnet
        }
        val etName = EditText(requireContext()).apply {
            hint = "To-Do"
            setText(toDo.name)
        }
        val etDueDate = EditText(requireContext()).apply {
            hint = "Abgabefrist"
            setText(toDo.dueDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
            isFocusable = false
            setOnClickListener {
                val calendar = Calendar.getInstance()
                DatePickerDialog(requireContext(),
                    { _, y, m, d ->
                        setText(String.format("%02d.%02d.%04d", d, m + 1, y))
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)).show()
            }
        }

        layout.addView(spinnerSubject)
        layout.addView(etName)
        layout.addView(etDueDate)
        builder.setView(layout)

        builder.setPositiveButton("Speichern") { _, _ ->
            val name = etName.text.toString().trim()
            val subject = spinnerSubject.text.toString().trim()
            val dateStr = etDueDate.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "To-Do darf nicht leer sein", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }
            if (subject.isEmpty()) {
                Toast.makeText(requireContext(), "Bitte wähle ein Fach", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            try {
                val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
                val dueDate = LocalDate.parse(dateStr, formatter)

                // To-Do anpassen
                toDo.name = name
                toDo.subject = subject
                toDo.dueDate = dueDate

                arrToDos.sortBy { it.dueDate }
                itemAdapter.notifyDataSetChanged()
                ToDoStorage.saveToDos(requireContext(), arrToDos)

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Ungültiges Datum", Toast.LENGTH_SHORT).show()
            }
        }

        builder.setNegativeButton("Abbrechen", null)
        builder.show()
    }
}