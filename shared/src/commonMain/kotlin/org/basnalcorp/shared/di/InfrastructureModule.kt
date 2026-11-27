package org.basnalcorp.shared.di

import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.basnalcorp.shared.AppSecrets
import org.basnalcorp.shared.BackgroundScheduler
import org.basnalcorp.shared.PlatformLogger
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.createDirectory
import org.basnalcorp.shared.db.NotesDatabase
import org.basnalcorp.shared.deleteDirectory
import org.basnalcorp.shared.deleteFile
import org.basnalcorp.shared.listDirectory
import org.basnalcorp.shared.pathExists
import org.basnalcorp.shared.readTextFile
import org.basnalcorp.shared.renameDirectory
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCoreDb
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileEntry
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.impl.ChronicleCoreDbImpl
import org.basnalcorp.shared.systems.chroniclecore.impl.ChronicleFileSystemImpl
import org.basnalcorp.shared.systems.configurations.ConfigurationSystem
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.asConfigFileAccess
import org.basnalcorp.shared.recognition.DigitalInkRecognition
import org.basnalcorp.shared.recognition.createDigitalInkRecognition
import org.basnalcorp.shared.systems.markdownnote.MarkdownNoteSystem
import org.basnalcorp.shared.systems.cascade.DeleteCascadeCoordinator
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.cascade.NotebookDeleteSystem
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.ocr.OcrSystem
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceSystem
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.query.QuerySystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.relations.RelationDiscoverySystem
import org.basnalcorp.shared.systems.search.ISearchSystem
import org.basnalcorp.shared.systems.search.SearchSystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.basnalcorp.shared.systems.tfidf.TfIdfSystem
import org.basnalcorp.shared.writeTextFile
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Shared infrastructure bindings. Requires the host to provide [SqlDriver] before this module loads.
 */
fun infrastructureModule(): Module = module {
    single { NotesDatabase(get<SqlDriver>()) }
    single { PlatformLogger() }
    single { AppSecrets() }
    single { BackgroundScheduler() }

    single<ChronicleCoreDb> { ChronicleCoreDbImpl(get()) }
    single<ChronicleFileSystem> {
        ChronicleFileSystemImpl(
            readTextFile = { readTextFile(it) },
            writeTextFile = { path, content -> writeTextFile(path, content) },
            createDirectory = { createDirectory(it) },
            deleteFile = { deleteFile(it) },
            deleteDirectory = { deleteDirectory(it) },
            renameDirectoryFn = { a, b -> renameDirectory(a, b) },
            existsPath = { pathExists(it) },
            listDirectory = { path ->
                listDirectory(path).map { f ->
                    ChronicleFileEntry(path = f.path, name = f.name, isDirectory = f.isDirectory)
                }
            }
        )
    }
    single<ChronicleCore> {
        ChronicleCore(
            db = get(),
            fileSystem = get(),
            notesRoot = get<BootstrapConfig>().notesRoot,
            scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        )
    }
    single { MarkdownNoteSystem(get(), get()) }
    single<DigitalInkRecognition> { createDigitalInkRecognition() }
    single { OcrSystem(get(), get()) }.bind<IOcrSystem>()
    single { TfIdfSystem(get(), get(), get()) }.bind<ITfIdfSystem>()
    single { RelationDiscoverySystem(get(), get(), get(), get()) }.bind<IRelationDiscoverySystem>()
    single { QuerySystem(get(), get(), get()) }.bind<IQuerySystem>()
    single { SearchSystem(get(), get()) }.bind<ISearchSystem>()
    single {
        val bootstrap = get<BootstrapConfig>()
        NotebookDeleteSystem(
            chronicleCore = get(),
            fileSystem = get(),
            notesRoot = bootstrap.notesRoot,
            tfIdfSystem = get(),
            relationDiscoverySystem = get(),
            logger = get(),
        )
    }.bind<INotebookDeleteSystem>()
    single(createdAtStart = true) {
        val bootstrap = get<BootstrapConfig>()
        DeleteCascadeCoordinator(
            chronicleCore = get(),
            tfIdfSystem = get(),
            relationDiscoverySystem = get(),
            ocrSystem = get(),
            notesRoot = bootstrap.notesRoot,
            logger = get(),
            scope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
        )
    }
    single<IConfigurationSystem> {
        val bootstrap = get<BootstrapConfig>()
        ConfigurationSystem(
            fileAccess = get<ChronicleFileSystem>().asConfigFileAccess(),
            configRoot = "${bootstrap.storageRoot}/config",
            platform = bootstrap.platform,
        )
    }
    single {
        val bootstrap = get<BootstrapConfig>()
        PageSurfaceSystem(
            configuration = get(),
            fileSystem = get(),
            notesRoot = bootstrap.notesRoot,
            storageRoot = bootstrap.storageRoot,
        )
    }.bind<IPageSurfaceSystem>()
}
