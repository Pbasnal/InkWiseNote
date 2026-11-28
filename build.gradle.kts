// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "8.12.3" apply false
    id("com.android.test") version "8.12.3" apply false
    id("org.jetbrains.kotlin.android") version "2.3.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.3.10" apply false
    id("com.android.kotlin.multiplatform.library") version "8.12.3" apply false
    id("com.android.lint") version "8.12.3" apply false
    id("org.jetbrains.compose") version "1.10.1" apply false
    id("app.cash.sqldelight") version "2.0.2" apply false
    id("androidx.baselineprofile") version "1.4.1" apply false
}