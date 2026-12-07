package io.github.sidepelican.swiftandroid

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

internal class Swiftly(private val execOperations: ExecOperations) {
    val homeDirectory: Path
    private val executablePath: Path

    init {
        val home = Path.of(System.getProperty("user.home"))
        val defaultSwiftlyHome: Path
        val defaultSwiftlyBin: Path
        when (val os = System.getProperty("os.name")) {
            "Mac OS X" -> {
                defaultSwiftlyHome = home.resolve(".swiftly")
                defaultSwiftlyBin = defaultSwiftlyHome.resolve("bin")
            }

            "Linux" -> {
                val dataHome = environmentPath("XDG_DATA_HOME") ?: home.resolve(".local/share")
                defaultSwiftlyHome = dataHome.resolve("swiftly")
                defaultSwiftlyBin = home.resolve(".local/share/swiftly/bin")
            }

            else -> throw GradleException("Swift Android setup supports macOS and Linux. Found $os.")
        }

        homeDirectory = environmentPath("SWIFTLY_HOME_DIR") ?: defaultSwiftlyHome
        executablePath = findExecutable(defaultSwiftlyBin)
    }

    fun hasToolchain(version: String): Boolean {
        val toolchains = JsonSlurper().parseText(execute("list", version, "--format", "json"))
        val installed = (toolchains as? Map<*, *>)?.get("toolchains") as? List<*>
            ?: throw GradleException("Unexpected output from 'swiftly list --format json'.")
        return installed.isNotEmpty()
    }

    fun installToolchain(version: String) {
        execute("install", version, "--assume-yes")
    }

    fun swift(version: String): Swift = Swift(version)

    inner class Swift(val version: String) {
        fun run(
            vararg arguments: String,
            environmentVariables: Map<String, String> = emptyMap(),
        ): String = execute("run", "swift", *arguments, "+$version", environmentVariables = environmentVariables)
    }

    private fun findExecutable(defaultBin: Path): Path {
        val path = System.getenv("PATH").orEmpty().split(File.pathSeparatorChar)
            .filter { it.isNotBlank() }
            .map { Path.of(it) }
        val directories = listOfNotNull(environmentPath("SWIFTLY_BIN_DIR")) + path +
                listOf(homeDirectory.resolve("bin"), defaultBin)
        return directories.asSequence().filter { it.isAbsolute }.map { it.resolve("swiftly") }
            .firstOrNull { Files.isRegularFile(it) && Files.isExecutable(it) }
            ?: throw GradleException(
                "swiftly was not found. Install and initialize swiftly, then make it available to Gradle " +
                        "via PATH or SWIFTLY_BIN_DIR. See https://www.swift.org/install/.",
            )
    }

    private fun environmentPath(name: String): Path? = System.getenv(name)
        ?.takeIf { it.isNotBlank() }
        ?.let { Path.of(it) }

    private fun execute(vararg arguments: String, environmentVariables: Map<String, String> = emptyMap()): String {
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()
        val result = execOperations.exec {
            commandLine(listOf(executablePath.toString()) + arguments)
            environment(environmentVariables)
            standardOutput = stdout
            errorOutput = stderr
            isIgnoreExitValue = true
        }
        val output = stdout.toString(Charsets.UTF_8)
        if (result.exitValue != 0) {
            val diagnostics = (output + "\n" + stderr.toString(Charsets.UTF_8)).trim()
            throw GradleException("swiftly ${arguments.joinToString(" ")} failed (exit ${result.exitValue}).\n$diagnostics")
        }
        return output
    }
}
