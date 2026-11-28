package org.basnalcorp.shared.ui.screen

import kotlin.test.Test
import kotlin.test.assertEquals

class ChronicleNotebookPageDeleteTest {

    @Test
    fun deletingMiddleSelectsPrevious() {
        assertEquals(1, ChronicleNotebookController.nextPageIndexAfterDelete(deletedIndex = 2, newSize = 3))
    }

    @Test
    fun deletingFirstWithOthersSelectsZero() {
        assertEquals(0, ChronicleNotebookController.nextPageIndexAfterDelete(deletedIndex = 0, newSize = 2))
    }

    @Test
    fun deletingLastSelectsPrevious() {
        assertEquals(1, ChronicleNotebookController.nextPageIndexAfterDelete(deletedIndex = 2, newSize = 2))
    }

    @Test
    fun deletingOnlyPageReturnsNegativeForAddPath() {
        assertEquals(-1, ChronicleNotebookController.nextPageIndexAfterDelete(deletedIndex = 0, newSize = 0))
    }

    @Test
    fun deletingWhenOnlyOneRemainsAfterSelectsZero() {
        // Was index 1 of 2; after delete one remains at index 0
        assertEquals(0, ChronicleNotebookController.nextPageIndexAfterDelete(deletedIndex = 1, newSize = 1))
    }
}
