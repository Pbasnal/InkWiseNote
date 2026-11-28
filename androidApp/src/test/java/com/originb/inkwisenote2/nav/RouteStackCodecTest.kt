package com.originb.inkwisenote2.nav

import org.basnalcorp.shared.ui.nav.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RouteStackCodecTest {

    @Test
    fun chronicleNotebookRoundTrip() {
        val route = Route.ChronicleNotebook(notebookId = "Research Notes", selectedNoteId = 42L)
        val encoded = RouteStackCodec.encode(route)
        val decoded = RouteStackCodec.decode(encoded)
        assertEquals(route, decoded)
    }

    @Test
    fun escapesPipesInNotebookId() {
        val route = Route.ChronicleNotebook(notebookId = "a|b=c", selectedNoteId = null)
        val decoded = RouteStackCodec.decode(RouteStackCodec.encode(route))
        assertNotNull(decoded)
        assertEquals(route, decoded)
    }

    @Test
    fun homeRoundTrip() {
        assertEquals(Route.Home, RouteStackCodec.decode(RouteStackCodec.encode(Route.Home)))
    }
}
