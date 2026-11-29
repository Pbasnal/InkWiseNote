package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.EmptyStateView
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens

// --- QueryCreationScreen ---

@Composable
fun QueryCreationScreen(
    context: LayoutContext,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit
) {
    when (context.windowSizeClass) {
        WindowSizeClass.Compact -> StubLayout("New query", "TBD", onBack)
        WindowSizeClass.Medium, WindowSizeClass.Expanded -> StubLayout("New query", "TBD", onBack)
    }
}

// --- AdminScreen ---

@Composable
fun AdminScreen(
    context: LayoutContext,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit
) {
    when (context.windowSizeClass) {
        WindowSizeClass.Compact -> StubLayout("Admin", "TBD", onBack)
        WindowSizeClass.Medium, WindowSizeClass.Expanded -> StubLayout("Admin", "TBD", onBack)
    }
}

@Composable
private fun StubLayout(title: String, subtitle: String, onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = title,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", style = MaterialTheme.typography.bodyLarge)
                    }
                },
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            EmptyStateView(
                title = title,
                message = subtitle,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
