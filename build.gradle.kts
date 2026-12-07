plugins {
    `kotlin-dsl`
    `java-gradle-plugin`
}

repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    compileOnly("com.android.tools.build:gradle-api:9.5.3")
}

gradlePlugin {
    plugins {
        create("swiftAndroid") {
            id = "io.github.sidepelican.swiftandroid"
            implementationClass = "io.github.sidepelican.swiftandroid.SwiftAndroidPlugin"
        }
    }
}
