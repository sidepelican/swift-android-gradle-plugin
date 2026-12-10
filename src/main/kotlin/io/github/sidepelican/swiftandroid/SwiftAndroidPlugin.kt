package io.github.sidepelican.swiftandroid

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.HasHostTests
import com.android.build.api.variant.HostTestBuilder
import com.android.build.api.variant.Variant
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider

abstract class SwiftAndroidExtension {
    abstract val version: Property<String>
    abstract val product: Property<String>
}

class SwiftAndroidPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val swiftAndroid = project.extensions.create("swiftAndroid", SwiftAndroidExtension::class.java)
        val swiftPackageDirectory = project.layout.projectDirectory.dir("src/main/swift")
        val swiftPackageFiles =
            project.fileTree(swiftPackageDirectory.asFile) { exclude(".build/**") }

        for (androidPlugin in listOf("com.android.application", "com.android.library")) {
            project.pluginManager.withPlugin(androidPlugin) {
                val android = project.extensions.getByType(CommonExtension::class.java)
                val androidComponents =
                    project.extensions.getByType(AndroidComponentsExtension::class.java)
                androidComponents.onVariants { variant ->
                    val taskSuffix = variant.name.replaceFirstChar { it.uppercaseChar() }
                    val buildInputs = project.objects.newInstance(SwiftBuildInputs::class.java).apply {
                        packageFiles.from(swiftPackageFiles)
                        packageDirectory.set(swiftPackageDirectory)
                        swiftVersion.set(swiftAndroid.version)
                        productName.set(swiftAndroid.product)
                        buildConfiguration.set(if (variant.buildType == "debug") "debug" else "release")
                    }
                    val compileSwift =
                        project.tasks.register("compile${taskSuffix}Swift", CompileSwiftAndroid::class.java) {
                            group = "build"
                            description =
                                "Builds the ${variant.name} Swift JNI library for Android."
                            swiftInputs.set(buildInputs)
                            ndk.set(androidComponents.sdkComponents.ndkDirectory)
                            androidApi.set(variant.minSdk.apiLevel)
                            abis.set(abiFilters(android, variant))
                        }
                    variant.sources.jniLibs?.addGeneratedSourceDirectory(
                        compileSwift,
                        CompileSwiftAndroid::jniLibsDirectory
                    )

                    // AGP's incremental JNI merger can retain entries for regenerated libraries.
                    // Track Swift's output as a non-incremental input so changes rebuild its index.
                    project.tasks.named { it == "merge${taskSuffix}JniLibFolders" }.configureEach {
                        inputs.files(compileSwift.flatMap(CompileSwiftAndroid::jniLibsDirectory))
                            .withPropertyName("swiftJniLibraries")
                            .withPathSensitivity(PathSensitivity.RELATIVE)
                    }

                    val compileHostSwift =
                        project.tasks.register("compile${taskSuffix}HostSwift", CompileSwiftHost::class.java) {
                            group = "build"
                            description = "Builds the ${variant.name} Swift library for the host JVM."
                            swiftInputs.set(buildInputs)
                            outputDirectory.set(
                                project.layout.buildDirectory.dir("intermediates/swift/${variant.name}/hostLibs")
                            )
                        }
                    val unitTest = (variant as? HasHostTests)?.hostTests?.get(HostTestBuilder.UNIT_TEST_TYPE)
                    unitTest?.sources?.jniLibs?.addGeneratedSourceDirectory(
                        compileHostSwift,
                        CompileSwiftHost::outputDirectory,
                    )
                    unitTest?.configureTestTask { test ->
                        test.jvmArgumentProviders.add(
                            NativeAccessJvmArguments(test.javaLauncher.map { it.metadata.languageVersion.asInt() })
                        )
                    }
                }
            }
        }

        project.afterEvaluate {
            val version = swiftAndroid.version.orNull
                ?: throw GradleException("Set swiftAndroid.version to a Swift release, for example \"6.4.3\".")
            val components = STABLE_VERSION.matchEntire(version)?.groupValues
            val major = components?.get(1)?.toIntOrNull()
            val minor = components?.get(2)?.toIntOrNull()
            if (major == null || minor == null) {
                throw GradleException("Invalid swiftAndroid.version '$version'. Use an exact stable release such as 6.4.3.")
            }
            if (major < 6 || (major == 6 && minor < 4)) {
                throw GradleException("Unsupported swiftAndroid.version '$version'. Swift 6.4.0 or later is required.")
            }
            if (project.extensions.findByName("androidComponents") !is AndroidComponentsExtension<*, *, *>) {
                throw GradleException("Apply the Swift Android plugin to an Android module.")
            }
            if (swiftAndroid.product.orNull.isNullOrBlank()) {
                throw GradleException("Set swiftAndroid.product to the name of a dynamic library product in Package.swift.")
            }

            // Studio sync and taskless CLI invocations provision the SDK before compiling.
            if (project.gradle.startParameter.taskNames.isEmpty() ||
                project.providers.gradleProperty("android.injected.build.model.only.v2").orNull.toBoolean()
            ) {
                project.providers.of(SwiftAndroidSdkSetup::class.java) {
                    parameters.version.set(version)
                }.get()
            }
        }
    }

    private fun abiFilters(android: CommonExtension, variant: Variant): Set<String> = buildSet {
        addAll(android.defaultConfig.ndk.abiFilters)
        for ((_, flavor) in variant.productFlavors) {
            addAll(android.productFlavors.getByName(flavor).ndk.abiFilters)
        }
        variant.buildType?.let { addAll(android.buildTypes.getByName(it).ndk.abiFilters) }
    }

    private companion object {
        val STABLE_VERSION = Regex("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)")
    }
}

private class NativeAccessJvmArguments(
    @get:Input
    val javaVersion: Provider<Int>,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> =
        if (javaVersion.get() >= 24) listOf("--enable-native-access=ALL-UNNAMED") else emptyList()
}
