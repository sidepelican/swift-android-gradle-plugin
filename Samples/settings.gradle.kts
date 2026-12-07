pluginManagement {
    includeBuild("..")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Samples"
include(":jni-sample", ":swift-java-sample")

includeBuild("swift-java-sample/swift-java") {
    dependencySubstitution {
        substitute(module("org.swift.swiftkit:swiftkit-core")).using(project(":SwiftKitCore"))
    }
}
