package org.basnalcorp.shared.config

interface FeatureFlags {
    fun isEnabled(feature: AppFeature): Boolean
}
