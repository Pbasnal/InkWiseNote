package org.basnalcorp.shared.ui.nav

/**
 * Rewrites [notebookId] on any route that references a Chronicle notebook.
 * Used after [org.basnalcorp.shared.systems.chroniclecore.ChronicleCore.renameNotebook].
 */
fun List<Route>.rewriteNotebookId(
    oldNotebookId: String,
    newNotebookId: String,
    selectedNoteId: Long? = null,
): List<Route> =
    map { route ->
        when (route) {
            is Route.ChronicleNotebook ->
                if (route.notebookId == oldNotebookId) {
                    route.copy(
                        notebookId = newNotebookId,
                        selectedNoteId = selectedNoteId ?: route.selectedNoteId,
                    )
                } else {
                    route
                }
            is Route.ChronicleNotebookAppearance ->
                if (route.notebookId == oldNotebookId) route.copy(notebookId = newNotebookId) else route
            is Route.ChronicleNotebookPageSurface ->
                if (route.notebookId == oldNotebookId) route.copy(notebookId = newNotebookId) else route
            is Route.ChronicleNoteDetail ->
                if (route.notebookId == oldNotebookId) route.copy(notebookId = newNotebookId) else route
            is Route.ChronicleHandwrittenNoteDetail ->
                if (route.notebookId == oldNotebookId) route.copy(notebookId = newNotebookId) else route
            is Route.RelatedNotes ->
                if (route.notebookId == oldNotebookId) route.copy(notebookId = newNotebookId) else route
            else -> route
        }
    }

/** Returns null if [raw] is not a valid notebook directory name. */
fun sanitizeNotebookName(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    if (trimmed == "." || trimmed == "..") return null
    if (trimmed.any { it == '/' || it == '\\' || it == '\u0000' }) return null
    return trimmed
}
