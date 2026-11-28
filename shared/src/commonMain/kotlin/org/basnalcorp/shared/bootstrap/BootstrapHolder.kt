package org.basnalcorp.shared.bootstrap

/**
 * Process-wide holder set exactly once by [InkWiseBootstrap.start].
 * Platform actuals read from here so hosts do not call per-platform setXxx() functions.
 */
internal object BootstrapHolder {
    private var config: BootstrapConfig? = null

    fun install(config: BootstrapConfig) {
        this.config = config
    }

    fun requireConfig(): BootstrapConfig =
        config ?: error("InkWiseBootstrap.start() must be called before using shared platform APIs.")
}
