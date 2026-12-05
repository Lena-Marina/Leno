package com.lena.leno.ui.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.lena.leno.R
import com.lena.leno.data.dataClasses.Subject
import com.lena.leno.data.dataClasses.ToDo
import com.lena.leno.storage.SubjectStorage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class ToDoAdapter(
    context: android.content.Context,
    private val items: List<ToDo>,
    private val onCheckChanged: (ToDo) -> Unit, //Funktion wenn checkbox verändert wird
    private val onLongClick: (ToDo) -> Unit // Funktion wenn To-Do lange geklickt wird
) : ArrayAdapter<ToDo>(context, 0, items) {

    private val defaultColor = ContextCompat.getColor(context, android.R.color.primary_text_light)

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_todo, parent, false)
        var currentItem = items[position]

        //Done
        val checkBox = view.findViewById<CheckBox>(R.id.checkBoxToDo)
        checkBox.isChecked = currentItem.done

        checkBox.setOnCheckedChangeListener { _, isChecked ->
            currentItem.done = isChecked
            onCheckChanged(currentItem)
        }

        //Subject
        view.findViewById<TextView>(R.id.tvSubject).text = currentItem.subject
            //Subject-Farbe
        val subjectColor = SubjectStorage.getSubjectColor(context, currentItem.subject)
        view.findViewById<TextView>(R.id.tvSubject).setTextColor(subjectColor)

        //To-Do-Text
        view.findViewById<TextView>(R.id.tvName).text = currentItem.name

        //DueDate
        // Wenn das Datum heute oder innerhalb der nächsten 3 Tage liegt wird das Datum markiert
        val dueDateTextView = view.findViewById<TextView>(R.id.tvDueDate)
        val formattedDate = currentItem.dueDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        dueDateTextView.text = formattedDate

        val daysUntilDue = ChronoUnit.DAYS.between(LocalDate.now(), currentItem.dueDate)
        if (daysUntilDue in 0..3) {
            val importantColor = ContextCompat.getColor(context, R.color.important)
            dueDateTextView.setTextColor(importantColor)
        }
        else {
            dueDateTextView.setTextColor(defaultColor)
        }

        // Callback mit dem gedrückten To-Do
        view.setOnLongClickListener {
            onLongClick(currentItem)
            true
        }

        return view
    }
}

