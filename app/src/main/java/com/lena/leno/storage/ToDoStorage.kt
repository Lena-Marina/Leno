package com.lena.leno.storage

import com.lena.leno.ui.Adapter.LocalDateAdapter
import android.content.Context
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.lena.leno.data.dataClasses.ToDo
import java.time.LocalDate

object ToDoStorage {
    private const val FILE_NAME = "todos.json"

    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .create()

    fun saveToDos(context: Context, todos: List<ToDo>) {
        val json = gson.toJson(todos)
        context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use {
            it.write(json.toByteArray())
        }
    }

    fun loadToDos(context: Context): ArrayList<ToDo> {
        return try {
            val json = context.openFileInput(FILE_NAME).bufferedReader().use { it.readText() }
            val listType = object : TypeToken<ArrayList<ToDo>>() {}.type
            val todos: ArrayList<ToDo> = gson.fromJson(json, listType)
            ArrayList(todos.sortedBy { it.dueDate }) //
        } catch (e: Exception) {
            arrayListOf()
        }
    }
}