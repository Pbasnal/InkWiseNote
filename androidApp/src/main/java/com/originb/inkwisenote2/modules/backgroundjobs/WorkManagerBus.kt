package com.originb.inkwisenote2.modules.backgroundjobs

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.originb.inkwisenote2.modules.ocr.worker.ChronicleHandwrittenOcrWorker

object WorkManagerBus {
    @JvmStatic
    fun scheduleChronicleHandwrittenOcr(
        context: Context,
        notebookId: String,
        noteId: Long,
        notesRoot: String,
        strokesHash: String?,
    ) {
        val inputData = Data.Builder()
            .putString(ChronicleHandwrittenOcrWorker.KEY_NOTEBOOK_ID, notebookId)
            .putLong(ChronicleHandwrittenOcrWorker.KEY_NOTE_ID, noteId)
            .putString(ChronicleHandwrittenOcrWorker.KEY_NOTES_ROOT, notesRoot)
            .apply { strokesHash?.let { putString("strokes_hash", it) } }
            .build()

        val work = OneTimeWorkRequest.Builder(ChronicleHandwrittenOcrWorker::class.java)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueue(work)
    }
}
