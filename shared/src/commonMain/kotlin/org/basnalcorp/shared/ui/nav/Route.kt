package org.basnalcorp.shared.ui.nav

/**
 * Root navigation routes (Phase 7.2).
 * Host maintains back stack; shared UI receives current route and onNavigate/onBack.
 */
sealed class Route {
    /** Notebook list (home). */
    data object Home : Route()

    /** Search / all notebooks. */
    data object Search : Route()

    /** Saved queries list. */
    data object QueryList : Route()

    /** Query results for a saved query. */
    data class QueryResults(val queryName: String) : Route()

    /** Create/edit query. */
    data object QueryCreation : Route()

    /** Init new note: notebook name + note type (text/handwritten) before creating.
     * When [chronicleNotebookId] is set, screen is backed by ChronicleCore (pill = notebook id, rename on commit).
     * When null, legacy SmartNotebook flow can be used. */
    data class InitNote(
        val workingPath: String,
        val chronicleNotebookId: String? = null
    ) : Route()

    /** Smart notebook detail (book with pages). */
    data class SmartNotebook(
        val bookId: Long? = null,
        val workingPath: String? = null,
        val bookTitle: String? = null,
        val noteIds: String? = null,
        val selectedNoteId: Long? = null
    ) : Route()

    /** Note detail (text or handwritten). */
    data class NoteDetail(
        val bookId: Long,
        val noteId: Long,
        val isHandwritten: Boolean
    ) : Route()

    /** Default cover appearance for newly created notebooks (library-wide). */
    data object NotebookLibraryAppearance : Route()

    /** Per-notebook cover appearance. */
    data class ChronicleNotebookAppearance(
        val notebookId: String,
    ) : Route()

    /** Default page surface (pattern + texture) for the library. */
    data object NotebookLibraryPageSurface : Route()

    /** Per-notebook page surface default. */
    data class ChronicleNotebookPageSurface(
        val notebookId: String,
    ) : Route()

    /** Admin / debug. */
    data object Admin : Route()

    /** File explorer. */
    data class FileExplorer(val initialPath: String? = null) : Route()

    /** Related notebooks for a Chronicle notebook. */
    data class RelatedNotes(val notebookId: String) : Route()

    /** Chronicle test: add notebook / add note (for FS verification). */
    data object ChronicleTest : Route()

    /** Chronicle notebook: view all existing handwritten pages + add new page option. */
    data class ChronicleNotebook(
        val notebookId: String,
        val selectedNoteId: Long? = null
    ) : Route()

    /** Chronicle markdown note editor: load/save via MarkdownNoteSystem. */
    data class ChronicleNoteDetail(
        val notebookId: String,
        val noteId: Long
    ) : Route()

    /** Chronicle handwritten note: toolbar + DrawingSurface, load/save strokes file + body. */
    data class ChronicleHandwrittenNoteDetail(
        val notebookId: String,
        val noteId: Long
    ) : Route()
}
