package io.github.sidepelican.swiftandroid

import org.gradle.api.DefaultTask
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.LocalState
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.CommandLineArgumentProvider
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.File
import javax.inject.Inject

@DisableCachingByDefault(because = "Uses the local Swift toolchain and host system SDK")
abstract class CompileSwiftHost @Inject constructor(
    private val execOperations: ExecOperations,
    private val fileSystemOperations: FileSystemOperations,
) : DefaultTask() {
    init {
        // Let SwiftPM track changes in local dependencies outside the Gradle input tree.
        outputs.upToDateWhen { false }
    }

    @get:Nested
    abstract val swiftInputs: Property<SwiftBuildInputs>

    @get:Input
    abstract val environmentVariables: MapProperty<String, String>

    @get:LocalState
    val swiftBuildDirectory: File get() = temporaryDir.resolve("host")

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun compile() {
        val buildInputs = swiftInputs.get()
        val swift = Swiftly(execOperations).swift(buildInputs.swiftVersion.get())
        val swiftPackage = SwiftPackage(
            buildInputs.packageDirectory.get().asFile,
            buildInputs.productName.get(),
            swift,
            logger,
            environmentVariables.get(),
        )
        logger.info("Building Swift library for the host JVM")
        val library = swiftPackage.build(
            buildInputs.buildConfiguration.get(), swiftBuildDirectory, System.mapLibraryName(swiftPackage.productName),
        )
        fileSystemOperations.sync {
            from(library)
            into(outputDirectory)
        }
    }
}

internal class SwiftHostJvmArguments(
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val libraryDirectory: Provider<Directory>,
    @get:Input
    val existingPath: String,
    @get:Input
    val javaVersion: Provider<Int>,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> {
        val directory = libraryDirectory.get().asFile
        if (!directory.isDirectory) return emptyList()
        val libraryPath = listOf(directory.absolutePath, existingPath).filter { it.isNotEmpty() }
            .joinToString(File.pathSeparator)
        return buildList {
            add("-Djava.library.path=$libraryPath")
            if (javaVersion.get() >= 24) add("--enable-native-access=ALL-UNNAMED")
        }
    }
}
