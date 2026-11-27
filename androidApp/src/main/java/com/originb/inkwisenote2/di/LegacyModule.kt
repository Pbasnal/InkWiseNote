package com.originb.inkwisenote2.di

import androidx.room.Room
import com.originb.inkwisenote2.common.NotesDatabase
import com.originb.inkwisenote2.modules.admin.AdminViewModel
import com.originb.inkwisenote2.modules.handwrittennotes.HandwrittenNoteEventListener
import com.originb.inkwisenote2.modules.handwrittennotes.data.HandwrittenNoteRepository
import com.originb.inkwisenote2.modules.noterelation.NoteRelationEventListener
import com.originb.inkwisenote2.modules.noterelation.service.NoteTfIdfLogic
import com.originb.inkwisenote2.modules.noterelation.worker.NoteRelationWorker
import com.originb.inkwisenote2.modules.noterelation.worker.TextProcessingWorker
import com.originb.inkwisenote2.modules.notesearch.NoteSearchViewModel
import com.originb.inkwisenote2.config.AppState
import com.originb.inkwisenote2.modules.ocr.worker.ChronicleHandwrittenOcrWorker
import com.originb.inkwisenote2.modules.ocr.worker.NoteOcrEventListener
import com.originb.inkwisenote2.modules.queries.data.QueryRepository
import com.originb.inkwisenote2.modules.queries.ui.QueryResultsViewModel
import com.originb.inkwisenote2.modules.queries.ui.QueryViewModel
import com.originb.inkwisenote2.modules.repositories.AtomicNotesDomain
import com.originb.inkwisenote2.modules.repositories.NoteRelationRepository
import com.originb.inkwisenote2.modules.repositories.SmartNotebookRepository
import com.originb.inkwisenote2.modules.smarthome.SmartHomePageViewModel
import com.originb.inkwisenote2.modules.smartnotes.SmartNotebookEventListener
import com.originb.inkwisenote2.modules.textnote.TextNoteListener
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.androidx.workmanager.dsl.worker
import org.koin.dsl.module

/**
 * Legacy Room + EventBus + WorkManager stack. Kept isolated from the Chronicle/Compose pipeline
 * until HandwrittenNoteContentAndroid and legacy activities are migrated off Room.
 */
val legacyModule = module {
    single(createdAtStart = true) {
        AppState.updateState()
    }

    single {
        Room.databaseBuilder(get(), NotesDatabase::class.java, "NoteText.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    single { get<NotesDatabase>().atomicNoteEntitiesDao() }
    single { get<NotesDatabase>().noteTermFrequencyDao() }
    single { get<NotesDatabase>().noteOcrTextDao() }
    single { get<NotesDatabase>().smartBooksDao() }
    single { get<NotesDatabase>().smartBookPagesDao() }
    single { get<NotesDatabase>().handwrittenNotesDao() }
    single { get<NotesDatabase>().noteRelationDao() }
    single { get<NotesDatabase>().textNotesDao() }
    single { get<NotesDatabase>().queryDao() }

    single { HandwrittenNoteRepository(get(), get()) }
    single { NoteRelationRepository(get(), get(), get()) }
    single { AtomicNotesDomain(get()) }
    single { QueryRepository(get()) }
    single { SmartNotebookRepository(get(), get(), get(), get()) }
    single { NoteTfIdfLogic(get()) }

    single(createdAtStart = true) { HandwrittenNoteEventListener(get()) }
    single(createdAtStart = true) { SmartNotebookEventListener(get()) }
    single(createdAtStart = true) { NoteRelationEventListener(get()) }
    single(createdAtStart = true) { NoteOcrEventListener(get()) }
    single(createdAtStart = true) { TextNoteListener(get()) }

    viewModel { NoteSearchViewModel(get(), get()) }
    viewModel { AdminViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { QueryViewModel(get(), get()) }
    viewModel { SmartHomePageViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { QueryResultsViewModel(get(), get()) }

    worker {
        NoteRelationWorker(
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
            get()
        )
    }
    worker {
        TextProcessingWorker(
            get(),
            get(),
            get(),
            get(),
            get(),
            get(),
        )
    }
    worker {
        ChronicleHandwrittenOcrWorker(
            get(),
            get(),
            get(),
            get(),
            get(),
        )
    }
}
