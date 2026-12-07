import io.github.sidepelican.swiftandroid.CompileSwiftHost
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("io.github.sidepelican.swiftandroid")
}

android {
    namespace = "com.example.swiftjavasample"
    ndkVersion = "30.0.16248370"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.swiftjavasample"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        ndk {
            abiFilters += setOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

swiftAndroid {
    version = "6.4.3"
    product = "RockPaperScissors"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation("org.swift.swiftkit:swiftkit-core")
    testImplementation(libs.junit)
}

androidComponents.onVariants { variant ->
    val suffix = variant.name.replaceFirstChar { it.uppercaseChar() }
    val hostSwift = tasks.named<CompileSwiftHost>("compile${suffix}HostSwift")
    val swiftBuild = layout.dir(hostSwift.map { it.swiftBuildDirectory })
    val prepareSwiftJava = tasks.register<PrepareSwiftJava>("prepare${suffix}SwiftJava") {
        dependsOn(hostSwift)
        bindingsDirectory.set(swiftBuild.map {
            it.dir("plugins/outputs/swift/RockPaperScissors/destination/JExtractSwiftPlugin/src/generated/java")
        })
    }
    variant.sources.java?.addGeneratedSourceDirectory(prepareSwiftJava, PrepareSwiftJava::generatedJavaDirectory)
}

@DisableCachingByDefault(because = "Copies locally generated sources")
abstract class PrepareSwiftJava @Inject constructor(
    private val fileSystemOperations: FileSystemOperations,
) : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val bindingsDirectory: DirectoryProperty
    @get:OutputDirectory
    abstract val generatedJavaDirectory: DirectoryProperty

    @TaskAction
    fun copyBindings() {
        val javaSources = bindingsDirectory.get().asFile
        val sourceList = javaSources.resolve("jextract-generated-sources.txt")
        if (!sourceList.isFile) throw GradleException("JExtractSwiftPlugin did not write $sourceList.")
        val generatedFiles = sourceList.readLines().filter { it.isNotBlank() }
            .map { File(it).relativeTo(javaSources).invariantSeparatorsPath }
        fileSystemOperations.sync {
            from(javaSources) { include(generatedFiles) }
            into(generatedJavaDirectory)
        }
    }
}
