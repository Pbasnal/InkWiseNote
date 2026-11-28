package com.originb.inkwisenote2.nav

import android.os.Bundle
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.ThemeId

/**
 * Hand-written Bundle codec for Compose nav stack (no kotlinx.serialization).
 * Each route is one string: TYPE or TYPE|k=v|k=v
 */
object RouteStackCodec {
    private const val KEY_STACK = "compose_route_stack"
    private const val KEY_THEME = "compose_theme_id"

    fun save(outState: Bundle, stack: List<Route>, themeId: ThemeId) {
        outState.putStringArrayList(KEY_STACK, ArrayList(stack.map { encode(it) }))
        outState.putString(KEY_THEME, themeId.name)
    }

    fun restoreStack(savedInstanceState: Bundle?): List<Route>? {
        val encoded = savedInstanceState?.getStringArrayList(KEY_STACK) ?: return null
        if (encoded.isEmpty()) return null
        val decoded = encoded.mapNotNull { decode(it) }
        return decoded.takeIf { it.isNotEmpty() && it.size == encoded.size }
    }

    fun restoreTheme(savedInstanceState: Bundle?): ThemeId? {
        val name = savedInstanceState?.getString(KEY_THEME) ?: return null
        return runCatching { ThemeId.valueOf(name) }.getOrNull()
    }

    internal fun encode(route: Route): String = when (route) {
        Route.Home -> "Home"
        Route.Search -> "Search"
        Route.QueryList -> "QueryList"
        Route.QueryCreation -> "QueryCreation"
        Route.NotebookLibraryAppearance -> "NotebookLibraryAppearance"
        Route.NotebookLibraryPageSurface -> "NotebookLibraryPageSurface"
        Route.Admin -> "Admin"
        Route.ChronicleTest -> "ChronicleTest"
        is Route.QueryResults -> "QueryResults|queryName=${esc(route.queryName)}"
        is Route.InitNote -> buildString {
            append("InitNote|workingPath=${esc(route.workingPath)}")
            route.chronicleNotebookId?.let { append("|chronicleNotebookId=${esc(it)}") }
        }
        is Route.SmartNotebook -> buildString {
            append("SmartNotebook")
            route.bookId?.let { append("|bookId=$it") }
            route.workingPath?.let { append("|workingPath=${esc(it)}") }
            route.bookTitle?.let { append("|bookTitle=${esc(it)}") }
            route.noteIds?.let { append("|noteIds=${esc(it)}") }
            route.selectedNoteId?.let { append("|selectedNoteId=$it") }
        }
        is Route.NoteDetail ->
            "NoteDetail|bookId=${route.bookId}|noteId=${route.noteId}|isHandwritten=${route.isHandwritten}"
        is Route.ChronicleNotebookAppearance ->
            "ChronicleNotebookAppearance|notebookId=${esc(route.notebookId)}"
        is Route.ChronicleNotebookPageSurface ->
            "ChronicleNotebookPageSurface|notebookId=${esc(route.notebookId)}"
        is Route.FileExplorer -> buildString {
            append("FileExplorer")
            route.initialPath?.let { append("|initialPath=${esc(it)}") }
        }
        is Route.RelatedNotes -> "RelatedNotes|notebookId=${esc(route.notebookId)}"
        is Route.ChronicleNotebook -> buildString {
            append("ChronicleNotebook|notebookId=${esc(route.notebookId)}")
            route.selectedNoteId?.let { append("|selectedNoteId=$it") }
        }
        is Route.ChronicleNoteDetail ->
            "ChronicleNoteDetail|notebookId=${esc(route.notebookId)}|noteId=${route.noteId}"
        is Route.ChronicleHandwrittenNoteDetail ->
            "ChronicleHandwrittenNoteDetail|notebookId=${esc(route.notebookId)}|noteId=${route.noteId}"
    }

    internal fun decode(encoded: String): Route? {
        val parts = encoded.split('|')
        if (parts.isEmpty()) return null
        val type = parts[0]
        val fields = parts.drop(1).associate { part ->
            val eq = part.indexOf('=')
            if (eq < 0) part to ""
            else part.substring(0, eq) to unesc(part.substring(eq + 1))
        }
        return when (type) {
            "Home" -> Route.Home
            "Search" -> Route.Search
            "QueryList" -> Route.QueryList
            "QueryCreation" -> Route.QueryCreation
            "NotebookLibraryAppearance" -> Route.NotebookLibraryAppearance
            "NotebookLibraryPageSurface" -> Route.NotebookLibraryPageSurface
            "Admin" -> Route.Admin
            "ChronicleTest" -> Route.ChronicleTest
            "QueryResults" -> Route.QueryResults(queryName = fields["queryName"] ?: return null)
            "InitNote" -> Route.InitNote(
                workingPath = fields["workingPath"] ?: return null,
                chronicleNotebookId = fields["chronicleNotebookId"],
            )
            "SmartNotebook" -> Route.SmartNotebook(
                bookId = fields["bookId"]?.toLongOrNull(),
                workingPath = fields["workingPath"],
                bookTitle = fields["bookTitle"],
                noteIds = fields["noteIds"],
                selectedNoteId = fields["selectedNoteId"]?.toLongOrNull(),
            )
            "NoteDetail" -> Route.NoteDetail(
                bookId = fields["bookId"]?.toLongOrNull() ?: return null,
                noteId = fields["noteId"]?.toLongOrNull() ?: return null,
                isHandwritten = fields["isHandwritten"]?.toBooleanStrictOrNull() ?: return null,
            )
            "ChronicleNotebookAppearance" ->
                Route.ChronicleNotebookAppearance(notebookId = fields["notebookId"] ?: return null)
            "ChronicleNotebookPageSurface" ->
                Route.ChronicleNotebookPageSurface(notebookId = fields["notebookId"] ?: return null)
            "FileExplorer" -> Route.FileExplorer(initialPath = fields["initialPath"])
            "RelatedNotes" -> Route.RelatedNotes(notebookId = fields["notebookId"] ?: return null)
            "ChronicleNotebook" -> Route.ChronicleNotebook(
                notebookId = fields["notebookId"] ?: return null,
                selectedNoteId = fields["selectedNoteId"]?.toLongOrNull(),
            )
            "ChronicleNoteDetail" -> Route.ChronicleNoteDetail(
                notebookId = fields["notebookId"] ?: return null,
                noteId = fields["noteId"]?.toLongOrNull() ?: return null,
            )
            "ChronicleHandwrittenNoteDetail" -> Route.ChronicleHandwrittenNoteDetail(
                notebookId = fields["notebookId"] ?: return null,
                noteId = fields["noteId"]?.toLongOrNull() ?: return null,
            )
            else -> null
        }
    }

    private fun esc(value: String): String =
        value.replace("%", "%25").replace("|", "%7C").replace("=", "%3D")

    private fun unesc(value: String): String =
        value.replace("%3D", "=").replace("%7C", "|").replace("%25", "%")
}
