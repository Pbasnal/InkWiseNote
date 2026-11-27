package org.basnalcorp.shared.domain

data class NoteRelation(
    val noteId: Long,
    val relatedNoteId: Long,
    val score: Double,
)
