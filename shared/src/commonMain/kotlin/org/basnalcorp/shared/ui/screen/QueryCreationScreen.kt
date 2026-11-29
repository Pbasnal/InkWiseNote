package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.query.QuerySaveResult
import org.basnalcorp.shared.systems.query.StandingQuery
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.component.DesignTextField
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.InkWiseGlyphs
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.component.PrimaryButton
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.DesignSpacing

@Composable
fun QueryCreationScreen(
    context: LayoutContext,
    querySystem: IQuerySystem?,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
    onShowToast: ((String) -> Unit)? = null,
) {
    QueryCreationLayout(
        querySystem = querySystem,
        onNavigate = onNavigate,
        onBack = onBack,
        onShowToast = onShowToast,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueryCreationLayout(
    querySystem: IQuerySystem?,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
    onShowToast: ((String) -> Unit)?,
) {
    var name by remember { mutableStateOf("") }
    val wordsToFind = remember { mutableStateListOf<String>() }
    val wordsToIgnore = remember { mutableStateListOf<String>() }
    var findDraft by remember { mutableStateOf("") }
    var ignoreDraft by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun addTerm(raw: String, target: MutableList<String>) {
        val term = raw.trim().lowercase()
        if (term.isEmpty() || term in target) return
        target.add(term)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = "New query",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text(InkWiseGlyphs.Back, style = MaterialTheme.typography.bodyLarge)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(DesignSpacing.layoutPaddingMobile),
            verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
        ) {
            Text("Name", style = MaterialTheme.typography.titleMedium)
            DesignTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "e.g. Meeting notes",
            )

            Text("Words to find", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesignTextField(
                    value = findDraft,
                    onValueChange = { findDraft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "keyword",
                )
                GhostButton(
                    text = "Add",
                    onClick = {
                        addTerm(findDraft, wordsToFind)
                        findDraft = ""
                    },
                )
            }
            if (wordsToFind.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    wordsToFind.forEach { word ->
                        SuggestionChip(
                            onClick = { wordsToFind.remove(word) },
                            label = { Text("$word ×") },
                        )
                    }
                }
            }

            Text("Words to ignore", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesignTextField(
                    value = ignoreDraft,
                    onValueChange = { ignoreDraft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = "keyword",
                )
                GhostButton(
                    text = "Add",
                    onClick = {
                        addTerm(ignoreDraft, wordsToIgnore)
                        ignoreDraft = ""
                    },
                )
            }
            if (wordsToIgnore.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    wordsToIgnore.forEach { word ->
                        SuggestionChip(
                            onClick = { wordsToIgnore.remove(word) },
                            label = { Text("$word ×") },
                        )
                    }
                }
            }

            PrimaryButton(
                text = if (saving) "Saving…" else "Save query",
                enabled = !saving && querySystem != null,
                onClick = {
                    val system = querySystem ?: return@PrimaryButton
                    if (name.isBlank()) {
                        onShowToast?.invoke("Name required")
                        return@PrimaryButton
                    }
                    if (wordsToFind.isEmpty()) {
                        onShowToast?.invoke("Add at least one word to find")
                        return@PrimaryButton
                    }
                    // Flush pending drafts before save
                    addTerm(findDraft, wordsToFind)
                    addTerm(ignoreDraft, wordsToIgnore)
                    findDraft = ""
                    ignoreDraft = ""
                    scope.launch {
                        saving = true
                        try {
                            when (
                                val result = system.save(
                                    StandingQuery(
                                        name = name.trim(),
                                        wordsToFind = wordsToFind.joinToString(","),
                                        wordsToIgnore = wordsToIgnore.joinToString(","),
                                    )
                                )
                            ) {
                                is QuerySaveResult.Saved -> {
                                    onShowToast?.invoke("Query saved")
                                    onNavigate(Route.QueryResults(name.trim()))
                                }
                                is QuerySaveResult.Failed ->
                                    onShowToast?.invoke(result.message)
                            }
                        } finally {
                            saving = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
