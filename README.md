# Swift Android Gradle Plugin

Build Swift packages as part of your Android Gradle build. The plugin installs the selected Swift toolchain and Swift SDK for Android during Gradle sync, then builds and packages the Swift library and its native dependencies when you build the app.

## Use in an Android project

On macOS or Linux, start by [installing and initializing swiftly](https://www.swift.org/install/). Choose a stable Swift release (6.4.0 or later) with an official SDK for Android.

1. Add this repository as a Git submodule at `<path>/swift-android-gradle-plugin` and include it in your project's `settings.gradle.kts`.

   ```kotlin
   pluginManagement {
       includeBuild("<path>/swift-android-gradle-plugin")
   }
   ```

2. Apply the plugin in your Android app or library module's `build.gradle.kts` and set the Swift version and product name.

   ```kotlin
   plugins {
       ...
       id("io.github.sidepelican.swiftandroid")
   }

   swiftAndroid {
       version = "6.4.3"
       product = "AndroidSwiftJNI"
   }
   ```

3. Put your Swift package in the Android module's `src/main/swift` directory. Set `product` to the name of a dynamic library product (`.library(type: .dynamic, …)`) declared in `Package.swift`. If you use JNI directly, pass the same name to `System.loadLibrary`.

4. Sync the project in Android Studio or run `./gradlew` without a task from your Android project's root to set up Swift. Then build your Android project as usual.

The plugin supports `arm64-v8a`, `armeabi-v7a`, and `x86_64`. Use `android.defaultConfig.ndk.abiFilters` to build for a subset of these ABIs.

## Samples

- Handwritten JNI in [`jni-sample`](Samples/jni-sample).
- Generated Java bindings with `swift-java` in [`swift-java-sample`](Samples/swift-java-sample).

From this repository's root, initialize the sample submodule and either open `Samples` in Android Studio or build both apps from the command line.

```sh
git submodule update --init
cd Samples
./gradlew :jni-sample:assembleDebug :swift-java-sample:assembleDebug
./gradlew :jni-sample:testDebugUnitTest :swift-java-sample:testDebugUnitTest
```
