package io.github.sidepelican.swiftandroid

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.File
import javax.inject.Inject

@DisableCachingByDefault(because = "Uses the local Swift toolchain, Swift SDK, and Android NDK")
abstract class CompileSwiftAndroid @Inject constructor(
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
    abstract val androidApi: Property<Int>
    @get:Input
    abstract val abis: SetProperty<String>
    @get:Input
    abstract val environmentVariables: MapProperty<String, String>
    @get:Internal
    abstract val ndk: DirectoryProperty
    @get:Input
    val ndkLocation: String get() = ndk.get().asFile.absolutePath
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    val ndkRevision: File get() = ndk.file("source.properties").get().asFile
    @get:OutputDirectory
    abstract val jniLibsDirectory: DirectoryProperty

    @TaskAction
    fun compile() {
        val requestedAbis = abis.get().ifEmpty { ABI_TARGETS.keys }.sorted()
        val unsupported = requestedAbis - ABI_TARGETS.keys
        if (unsupported.isNotEmpty()) {
            throw GradleException(
                "Swift SDK for Android does not support ${unsupported.joinToString()}. " +
                        "Set ndk.abiFilters to ABIs from ${ABI_TARGETS.keys.joinToString()}."
            )
        }

        val ndkDirectory = ndk.get().asFile
        val buildInputs = swiftInputs.get()
        val toolchain = buildInputs.swiftVersion.get()
        val sdk = SwiftAndroidSdk(toolchain)
        val sdkBundle = sdk.bundle
        val swift = Swiftly(execOperations).swift(toolchain)
        val environment = environmentVariables.get() + mapOf(
            "ANDROID_NDK_HOME" to ndkDirectory.absolutePath,
            "ANDROID_NDK_ROOT" to ndkDirectory.absolutePath,
        )
        val nativeLibraries = AndroidNativeLibraries(execOperations, ndkDirectory)
        val swiftPackage = SwiftPackage(
            buildInputs.packageDirectory.get().asFile, buildInputs.productName.get(), swift, logger, environment,
        )
        val libraryFileName = "lib${swiftPackage.productName}.so"
        val libraries = requestedAbis.associateWith { abi ->
            val target = ABI_TARGETS.getValue(abi)
            val triple = "${target.swiftArch}-unknown-linux-android${androidApi.get()}"
            logger.lifecycle("Building Swift JNI library for $abi ($triple)")
            val product = swiftPackage.build(
                buildInputs.buildConfiguration.get(), temporaryDir.resolve(abi), libraryFileName,
                targetOptions = listOf("--swift-sdk", sdk.id, "--triple", triple),
            )
            val swiftRuntimeDirectory = sdkBundle
                .resolve("swift-android/swift-resources/usr/lib/swift-${target.swiftArch}/android").toFile()
            nativeLibraries.collect(product, swiftRuntimeDirectory, target.ndkTriple)
        }

        fileSystemOperations.sync {
            into(jniLibsDirectory)
            for ((abi, files) in libraries) {
                from(files) { into(abi) }
            }
        }
    }

    private data class AbiTarget(val swiftArch: String, val ndkTriple: String)

    private companion object {
        val ABI_TARGETS = mapOf(
            "arm64-v8a" to AbiTarget("aarch64", "aarch64-linux-android"),
            "armeabi-v7a" to AbiTarget("armv7", "arm-linux-androideabi"),
            "x86_64" to AbiTarget("x86_64", "x86_64-linux-android"),
        )
    }
}
