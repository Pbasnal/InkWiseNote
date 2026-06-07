package org.basnalcorp.shared.config

import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved

/**
 * Platform hook for durable background work triggered by shared domain events.
 */
interface PlatformWorkScheduler {
    fun scheduleHandwrittenOcr(event: HandwrittenNoteSaved)
}

object NoOpPlatformWorkScheduler : PlatformWorkScheduler {
    override fun scheduleHandwrittenOcr(event: HandwrittenNoteSaved) = Unit
}
