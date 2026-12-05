package com.lena.leno.storage

import com.lena.leno.ui.Adapter.LocalDateAdapter
import android.content.Context
import androidx.core.content.ContextCompat
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import com.lena.leno.R
import com.lena.leno.data.dataClasses.Subject
import java.time.LocalDate



object SubjectStorage {
    private const val FILE_NAME = "subjects.json"

    private val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
        .create()

    fun saveSubjects(context: Context, subjects: List<Subject>) {
        val json = gson.toJson(subjects)
        context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use {
            it.write(json.toByteArray())
        }
    }

    fun loadSubjects(context: Context): ArrayList<Subject> {
        return try {
            val json = context.openFileInput(FILE_NAME).bufferedReader().use { it.readText() }
            val listType = object : TypeToken<ArrayList<Subject>>() {}.type
            val subjects: ArrayList<Subject> = gson.fromJson(json, listType)
            ArrayList(subjects)
        } catch (e: Exception) {
            arrayListOf()
        }
    }

    fun getSubjectColor(context: Context, subjectName: String, defaultColorRes: Int = R.color.soft_blue): Int {
        val subjects = loadSubjects(context)
        val colorResId = subjects.firstOrNull { it.name == subjectName }?.color?.let {
            context.resources.getIdentifier(it, "color", context.packageName)
        } ?: defaultColorRes
        return ContextCompat.getColor(context, colorResId)
    }

    //ToDo addSubject()

    //ToDo deleteSubject()
}