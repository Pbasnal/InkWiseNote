import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Provider

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
    id("com.android.kotlin.multiplatform.library")
    id("com.android.lint")
    id("app.cash.sqldelight")
}

kotlin {

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    androidLibrary {
        namespace = "org.basnalcorp.shared"
        compileSdk = 36
        minSdk = 24
        // Required for Compose Multiplatform resources on androidLibrary (AGP 8.8+).
        androidResources {
            enable = true
        }

        withHostTestBuilder {
        }

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    // For iOS targets, this is also where you should
    // configure native binary output. For more information, see:
    // https://kotlinlang.org/docs/multiplatform-build-native-binaries.html#build-xcframeworks

    // A step-by-step guide on how to include this library in an XCode
    // project can be found here:
    // https://developer.android.com/kotlin/multiplatform/migrate
    val xcfName = "sharedKit"

    iosX64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    iosArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    // JVM desktop (Windows, Linux, macOS)
    jvm()

    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        commonMain {
            dependencies {
                implementation("org.jetbrains.kotlin:kotlin-stdlib:2.3.10")
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
                implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.1")
                implementation("io.insert-koin:koin-core:3.5.6")
                implementation("app.cash.sqldelight:runtime:2.0.2")
                implementation("com.mikepenz:multiplatform-markdown-renderer:0.38.0")
                implementation("com.mikepenz:multiplatform-markdown-renderer-m3:0.38.0")
                implementation(compose.components.resources)
//                implementation("org.jetbrains.compose.ui:ui-tooling-preview")
            }
        }

        commonTest {
            dependencies {
                implementation("org.jetbrains.kotlin:kotlin-test:2.3.10")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
            }
        }

        androidMain {
            dependencies {
                implementation("app.cash.sqldelight:android-driver:2.0.2")
                // Dispatchers.Main for HandwrittenNoteController.toast() and UI callbacks from background work
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
                // Pin Compose runtime so compiler-generated APIs (shouldExecute, getCurrentCompositeKeyHashCode) exist
                implementation("androidx.compose.runtime:runtime:1.10.2")
                implementation("androidx.compose.runtime:runtime-saveable:1.10.2")
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation("androidx.test:runner:1.7.0")
                implementation("androidx.test:core:1.7.0")
                implementation("androidx.test.ext:junit:1.3.0")
            }
        }

        iosMain {
            dependencies {
                implementation("app.cash.sqldelight:native-driver:2.0.2")
                // Add iOS-specific dependencies here. This a source set created by Kotlin Gradle
                // Plugin (KGP) that each specific iOS target (e.g., iosX64) depends on as
                // part of KMP’s default source set hierarchy. Note that this source set depends
                // on common by default and will correctly pull the iOS artifacts of any
                // KMP dependencies declared in commonMain.
            }
        }

        jvmMain {
            dependencies {
                implementation("app.cash.sqldelight:sqlite-driver:2.0.2")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
                implementation("org.jetbrains.compose.ui:ui-tooling:1.10.1")
            }
        }
    }

}

// Force one Compose runtime so compiler-generated APIs (shouldExecute, getCurrentCompositeKeyHashCode) exist
configurations.all {
    resolutionStrategy {
        force("androidx.compose.runtime:runtime:1.10.2")
        force("androidx.compose.runtime:runtime-saveable:1.10.2")
    }
}

sqldelight {
    databases {
        create("NotesDatabase") {
            packageName.set("org.basnalcorp.shared.db")
        }
    }
}

/**
 * Workaround: AGP's `com.android.kotlin.multiplatform.library` does not expose
 * `variant.sources.assets`, so CMP leaves `copyAndroidMainComposeResourcesToAndroidAssets`
 * with an unset `outputDirectory` and resources never reach the APK.
 * Set the output dir explicitly and publish it for `:androidApp` to merge as assets.
 */
private val composeAndroidAssetsTaskName = "copyAndroidMainComposeResourcesToAndroidAssets"
private val composeAndroidAssetsDirName = "generated/compose/composeResourcesForAndroidAssets"

tasks.configureEach {
    if (name == composeAndroidAssetsTaskName) {
        @Suppress("UNCHECKED_CAST")
        val outputDirectory =
            javaClass.getMethod("getOutputDirectory").invoke(this) as DirectoryProperty
        outputDirectory.set(layout.buildDirectory.dir(composeAndroidAssetsDirName))
    }
}

configurations.create("composeAndroidAssetsElements") {
    isCanBeConsumed = true
    isCanBeResolved = false
    val outputDirectory: Provider<Directory> =
        provider {
            @Suppress("UNCHECKED_CAST")
            tasks.getByName(composeAndroidAssetsTaskName)
                .javaClass
                .getMethod("getOutputDirectory")
                .invoke(tasks.getByName(composeAndroidAssetsTaskName)) as DirectoryProperty
        }.flatMap { it }
    outgoing.artifact(outputDirectory) {
        builtBy(composeAndroidAssetsTaskName)
    }
}