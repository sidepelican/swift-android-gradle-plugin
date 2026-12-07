package io.github.sidepelican.swiftandroid

import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty

abstract class SwiftBuildInputs {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    @get:IgnoreEmptyDirectories
    @get:SkipWhenEmpty
    abstract val packageFiles: ConfigurableFileCollection
    @get:Internal
    abstract val packageDirectory: DirectoryProperty
    @get:Input
    abstract val swiftVersion: Property<String>
    @get:Input
    abstract val productName: Property<String>
    @get:Input
    abstract val buildConfiguration: Property<String>
}
