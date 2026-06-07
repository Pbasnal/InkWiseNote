package com.originb.inkwisenote2.bridge

import android.content.Context
import com.originb.inkwisenote2.modules.backgroundjobs.WorkManagerBus
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.config.PlatformWorkScheduler
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved

/**
 * Bridges shared [HandwrittenNoteSaved] events to Chronicle-aware WorkManager jobs.
 */
class AndroidPlatformWorkScheduler(
    private val context: Context,
    private val bootstrapConfig: BootstrapConfig,
) : PlatformWorkScheduler {
    override fun scheduleHandwrittenOcr(event: HandwrittenNoteSaved) {
        WorkManagerBus.scheduleChronicleHandwrittenOcr(
            context = context,
            notebookId = event.notebookId,
            noteId = event.noteId,
            notesRoot = bootstrapConfig.notesRoot,
            strokesHash = null,
        )
    }
}
