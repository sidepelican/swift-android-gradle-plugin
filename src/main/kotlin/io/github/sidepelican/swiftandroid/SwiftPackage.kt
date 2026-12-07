package io.github.sidepelican.swiftandroid

import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import java.io.File

internal class SwiftPackage(
    private val directory: File,
    val productName: String,
    private val swift: Swiftly.Swift,
    private val logger: Logger,
    private val environment: Map<String, String>,
) {
    init {
        val manifest = directory.resolve("Package.swift")
        if (!manifest.isFile) throw GradleException("Create a Swift package manifest at $manifest.")
    }

    fun build(
        configuration: String,
        buildDirectory: File,
        libraryFileName: String,
        targetOptions: List<String> = emptyList(),
    ): File {
        val arguments = listOf(
            "build", "--package-path", directory.absolutePath,
            "--scratch-path", buildDirectory.absolutePath,
            "--configuration", configuration, "--product", productName,
        ) + targetOptions
        val buildArguments = arguments.toTypedArray()
        logger.info(swift.run(*buildArguments, environmentVariables = environment))
        val outputPath = swift.run(*buildArguments, "--show-bin-path", environmentVariables = environment)
        val library = File(outputPath.trim(), libraryFileName)
        if (!library.isFile) {
            throw GradleException("SwiftPM did not produce $library. Use a dynamic library for swiftAndroid.product.")
        }
        return library
    }
}
