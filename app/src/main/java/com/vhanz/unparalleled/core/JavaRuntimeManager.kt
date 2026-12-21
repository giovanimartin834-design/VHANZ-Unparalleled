package com.vhanz.unparalleled.core

import org.json.JSONObject
import java.io.File

class JavaRuntimeManager(private val gameDir: File) {

    data class RuntimeRequirement(
        val javaMajorVersion: Int,
        val runtimeDirectory: File,
        val javaExecutable: File,
        val isInstalled: Boolean
    )

    fun getRequirement(metadata: JSONObject): RuntimeRequirement {
        val javaMajor = metadata
            .optJSONObject("javaVersion")
            ?.optInt("majorVersion", 8)
            ?.takeIf { it > 0 } ?: 8

        val directory = getRuntimeDirectory(javaMajor)
        val executable = File(directory, "bin/java")

        return RuntimeRequirement(
            javaMajorVersion = javaMajor,
            runtimeDirectory = directory,
            javaExecutable = executable,
            isInstalled = isRuntimeInstalled(directory)
        )
    }

    fun getRuntimeDirectory(javaMajor: Int): File {
        require(javaMajor > 0) { "Invalid Java version" }
        return File(gameDir, "runtimes/java-$javaMajor")
    }

    fun isRuntimeInstalled(directory: File): Boolean {
        val executable = File(directory, "bin/java")
        return directory.isDirectory &&
            executable.isFile &&
            executable.canExecute()
    }
}
