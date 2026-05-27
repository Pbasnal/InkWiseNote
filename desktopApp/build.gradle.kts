plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

group = "com.originb.inkwisenote2"
version = "1.0.0"

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material3)
    implementation(compose.ui)
    implementation("io.insert-koin:koin-core:3.5.6")
    testImplementation("org.jetbrains.kotlin:kotlin-test:2.3.10")
}

// Ensure desktop uses the same Compose runtime versions as the rest of the project.
// Without this, classloading can fail with LinkageError / NoSuchMethodError.
configurations.all {
    resolutionStrategy {
        force("androidx.compose.runtime:runtime:1.10.2")
        force("androidx.compose.runtime:runtime-saveable:1.10.2")
    }
}

// Phase 8.2: Packaging – run :desktopApp:run to run; :desktopApp:packageDistribution or createDistributable for installers
compose.desktop {
    application {
        mainClass = "com.originb.inkwisenote2.desktop.MainKt"
        nativeDistributions {
            packageName = "InkWiseNote"
            packageVersion = version.toString()
            description = "InkWiseNote desktop application"
            vendor = "Origin B"
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Rpm
            )
            windows {
                menuGroup = "InkWiseNote"
                shortcut = true
            }
            linux {
                shortcut = true
            }
        }
    }
}
