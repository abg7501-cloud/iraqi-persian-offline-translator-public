plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val pinnedNdkVersion = "27.2.12479018"
val generatedNdkJniLibs = layout.buildDirectory.dir("generated/ndk-runtime/jniLibs")

android {
    namespace = "com.iraqipersian.translator"
    compileSdk = 35
    ndkVersion = pinnedNdkVersion
    defaultConfig {
        applicationId = "com.iraqipersian.translator.standalone"
        minSdk = 24
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 3
        versionName = "0.3.0"
        // Debug keeps x86_64 for CI emulators; the distributed Release is ARM64 only.
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    signingConfigs {
        if (!releaseKeystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            // Ship only the native ABI used by modern Android phones.
            // This excludes unused x86 and 32-bit ARM libraries from the signed APK.
            ndk { abiFilters.clear(); abiFilters += "arm64-v8a" }
            if (!releaseKeystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }

    // Package the matching NDK C++ runtime alongside DJL's JNI tokenizer.
    // The tokenizer AAR contains libdjl_tokenizer.so but intentionally does
    // not bundle libc++_shared.so, which that library requires at load time.
    sourceSets.getByName("main").jniLibs.srcDir(generatedNdkJniLibs)
    packaging {
        jniLibs {
            pickFirsts += "**/libc++_shared.so"
            // Release signing is enabled only in the trusted release job.
            // Exclude emulator-only x86_64 AAR libraries from that APK too;
            // debug builds retain them for x86_64 Android instrumentation.
            if (!releaseKeystorePath.isNullOrBlank()) {
                excludes += setOf(
                    "**/x86_64/**",
                    "lib/x86_64/**",
                    "**/lib/x86_64/**",
                    "**/x86_64/*.so"
                )
            }
        }
        resources {
            excludes += setOf(
                "/native/lib/osx-aarch64/**",
                "/native/lib/win-x86_64/**"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

val copyNdkSharedRuntime by tasks.registering {
    val outputDirectory = generatedNdkJniLibs
    outputs.dir(outputDirectory)
    doLast {
        val sdkDirectory = sequenceOf("ANDROID_HOME", "ANDROID_SDK_ROOT")
            .mapNotNull { System.getenv(it) }
            .map(::file)
            .firstOrNull { it.isDirectory }
            ?: error("Android SDK path is missing; set ANDROID_HOME or ANDROID_SDK_ROOT")
        val ndkDirectory = sdkDirectory.resolve("ndk/$pinnedNdkVersion")
        check(ndkDirectory.isDirectory) {
            "Pinned Android NDK $pinnedNdkVersion is missing at $ndkDirectory"
        }
        val prebuiltRoot = ndkDirectory.resolve("toolchains/llvm/prebuilt")
        val hostToolchain = prebuiltRoot.listFiles()
            ?.firstOrNull { it.isDirectory && it.resolve("sysroot/usr/lib").isDirectory }
            ?: error("Could not locate NDK host toolchain under $prebuiltRoot")
        val sysrootLibraries = hostToolchain.resolve("sysroot/usr/lib")
        // These are the only ABIs built: ARM64 for release phones and
        // x86_64 for debug instrumentation on the Android Emulator.
        val abiDirectories = mapOf(
            "arm64-v8a" to "aarch64-linux-android",
            "x86_64" to "x86_64-linux-android"
        )
        abiDirectories
            .filterKeys { abi -> releaseKeystorePath.isNullOrBlank() || abi == "arm64-v8a" }
            .forEach { (abi, triple) ->
            val source = sysrootLibraries.resolve("$triple/libc++_shared.so")
            check(source.isFile) { "Missing NDK C++ runtime for $abi: $source" }
            val destination = outputDirectory.get().asFile.resolve("$abi/libc++_shared.so")
            destination.parentFile.mkdirs()
            source.copyTo(destination, overwrite = true)
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(copyNdkSharedRuntime)
}

dependencies {
    // Offline neural inference is wired to the pinned NLLB mobile candidate.
    // Runtime activation still requires package verification and device memory checks.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    // Keep the Java wrapper and Android JNI binaries on the same DJL release.
    implementation("ai.djl.huggingface:tokenizers:0.33.0")
    // The Java wrapper calls System.loadLibrary("djl_tokenizer") on Android;
    // this AAR supplies libdjl_tokenizer.so for Android ABIs (including x86_64 emulator).
    implementation("ai.djl.android:tokenizer-native:0.33.0")
    // Pure-JVM JSON parsing for structural package preflight and the fallback tokenizer tests.
    implementation("com.google.code.gson:gson:2.11.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
