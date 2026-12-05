package com.lena.leno.storage

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class DeleteDoneToDosWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val todos = ToDoStorage.loadToDos(applicationContext)
        val filtered = todos.filterNot { it.done } // nur nicht-erledigte behalten
        ToDoStorage.saveToDos(applicationContext, ArrayList(filtered))

        return Result.success()
    }
}