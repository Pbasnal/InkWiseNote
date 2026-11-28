package org.basnalcorp.shared.systems.configurations

import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem

interface ConfigFileAccess {
    fun readTextFile(path: String): String
    fun writeTextFile(path: String, content: String)
    fun exists(path: String): Boolean
    fun createDirectory(path: String): Boolean
}

fun ChronicleFileSystem.asConfigFileAccess(): ConfigFileAccess {
    val fs = this
    return object : ConfigFileAccess {
        override fun readTextFile(path: String): String = fs.readTextFile(path)
        override fun writeTextFile(path: String, content: String) = fs.writeTextFile(path, content)
        override fun exists(path: String): Boolean = fs.exists(path)
        override fun createDirectory(path: String): Boolean = fs.createDirectory(path)
    }
}