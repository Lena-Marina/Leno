package com.lena.leno.data.dataClasses

import java.time.LocalDate

data class ToDo(
    var name: String,
    var subject: String,
    var dueDate: LocalDate,
    var done: Boolean
)
