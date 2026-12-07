package io.github.sidepelican.swiftandroid

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.process.ExecOperations
import java.io.IOException
import java.net.URI
import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import javax.inject.Inject

abstract class SwiftAndroidSdkSetup @Inject constructor(
    private val execOperations: ExecOperations,
) : ValueSource<String, SwiftAndroidSdkSetup.Parameters> {
    interface Parameters : ValueSourceParameters {
        val version: Property<String>
    }

    override fun obtain(): String {
        val version = parameters.version.get()
        val sdk = SwiftAndroidSdk(version)
        val swiftly = Swiftly(execOperations)
        withSwiftInstallationLock(swiftly.homeDirectory) {
            ensureSdkInstalled(swiftly, swiftly.swift(version), sdk)
            val sdkBundle = sdk.bundle
            if (!Files.isDirectory(sdkBundle)) {
                throw GradleException("Swift SDK bundle ${sdk.id} was not found at $sdkBundle.")
            }
        }
        return sdk.id
    }

    private fun ensureSdkInstalled(swiftly: Swiftly, swift: Swiftly.Swift, sdk: SwiftAndroidSdk) {
        val version = swift.version
        val toolchainInstalled = swiftly.hasToolchain(version)
        if (toolchainInstalled && sdkIsInstalled(swift, sdk.id)) return

        val checksum = androidSdkChecksum(version)
        if (!toolchainInstalled) {
            LOGGER.lifecycle("Installing Swift $version with swiftly")
            swiftly.installToolchain(version)
            if (sdkIsInstalled(swift, sdk.id)) return
        }

        val url =
            "https://download.swift.org/swift-$version-release/android-sdk/swift-$version-RELEASE/${sdk.id}.artifactbundle.tar.gz"
        LOGGER.lifecycle("Installing Swift SDK for Android $version")
        swift.run("sdk", "install", url, "--checksum", checksum)
        if (!sdkIsInstalled(swift, sdk.id)) {
            throw GradleException("SwiftPM did not list ${sdk.id} after installation.")
        }
        LOGGER.lifecycle("Installed Swift SDK for Android $version")
    }

    private fun sdkIsInstalled(swift: Swiftly.Swift, sdkId: String): Boolean =
        swift.run("sdk", "list")
            .lineSequence().any { it.trim() == sdkId }

    private fun androidSdkChecksum(release: String): String {
        val connection = URI.create(RELEASES_URL).toURL().openConnection().apply {
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val releases = try {
            connection.getInputStream().bufferedReader(Charsets.UTF_8).use { JsonSlurper().parse(it) }
        } catch (exception: IOException) {
            throw GradleException("Could not fetch Swift releases from $RELEASES_URL.", exception)
        }

        val swiftRelease = (releases as? List<*>)?.filterIsInstance<Map<*, *>>()
            ?.find { it["tag"] == "swift-$release-RELEASE" }
        val platforms = swiftRelease?.get("platforms") as? List<*>
        val android = platforms?.filterIsInstance<Map<*, *>>()?.find { it["platform"] == "android-sdk" }
        return (android?.get("checksum") as? String)?.takeIf { SHA256.matches(it) }
            ?: throw GradleException("Swift.org does not list an Android SDK with a SHA-256 checksum for Swift $release.")
    }

    private companion object {
        val LOGGER = Logging.getLogger(SwiftAndroidSdkSetup::class.java)
        val SHA256 = Regex("[0-9a-fA-F]{64}")
        const val RELEASES_URL = "https://www.swift.org/api/v1/install/releases.json"
    }
}

internal class SwiftAndroidSdk(version: String) {
    val id = "swift-$version-RELEASE_android"
    val bundle: Path
        get() {
            val home = Path.of(System.getenv("HOME") ?: System.getProperty("user.home"))
            val swiftPmDirectory = if (System.getProperty("os.name") == "Mac OS X") {
                home.resolve("Library/org.swift.swiftpm")
            } else {
                System.getenv("XDG_CONFIG_HOME")?.let { Path.of(it).resolve("swiftpm") } ?: home.resolve(".swiftpm")
            }
            return swiftPmDirectory.resolve("swift-sdks/$id.artifactbundle")
        }
}

// Serialize SDK installation across Gradle projects.
private fun withSwiftInstallationLock(swiftlyHome: Path, action: () -> Unit) {
    Files.createDirectories(swiftlyHome)
    val lockFile = swiftlyHome.resolve("android-swift-gradle.lock")
    FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
        while (true) {
            val lock = try {
                channel.lock()
            } catch (_: OverlappingFileLockException) {
                // Another project in the same Gradle daemon holds the lock.
                Thread.sleep(100)
                continue
            }
            lock.use { action() }
            return
        }
    }
}
