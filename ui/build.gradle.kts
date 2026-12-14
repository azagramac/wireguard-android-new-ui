@file:Suppress("UnstableApiUsage")

import java.io.File
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.legacy.kapt)
    alias(libs.plugins.kotlin.compose)
}

val pkg: String = providers.gradleProperty("wireguardPackageName").get()

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}

fun resolveKeystoreFile(rawPath: String?): File? = rawPath?.takeIf { it.isNotBlank() }?.let { path ->
    File(path).takeIf { it.isAbsolute && it.exists() && it.length() > 0 }
        ?: rootProject.file(path).takeIf { it.exists() && it.length() > 0 }
        ?: file(path).takeIf { it.exists() && it.length() > 0 }
}

val releaseStorePath = keystoreProperties.getProperty("storeFile")
val releaseStorePassword = keystoreProperties.getProperty("storePassword")
val releaseKeyAlias = keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword = keystoreProperties.getProperty("keyPassword")
val releaseKeystoreFile = resolveKeystoreFile(releaseStorePath)

val isSigningConfigured = releaseKeystoreFile != null &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

val debugStorePath = keystoreProperties.getProperty("debugStoreFile")
val debugStorePassword = keystoreProperties.getProperty("debugStorePassword")
val debugKeyAlias = keystoreProperties.getProperty("debugKeyAlias")
val debugKeyPassword = keystoreProperties.getProperty("debugKeyPassword")
val debugKeystoreFile = resolveKeystoreFile(debugStorePath)

val isDebugSigningConfigured = debugKeystoreFile != null &&
    !debugStorePassword.isNullOrBlank() &&
    !debugKeyAlias.isNullOrBlank() &&
    !debugKeyPassword.isNullOrBlank()

android {
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    buildFeatures {
        buildConfig = true
        compose = true
        dataBinding = true
        viewBinding = true
    }
    namespace = pkg
    defaultConfig {
        applicationId = pkg
        minSdk = 24
        versionCode = providers.gradleProperty("wireguardVersionCode").get().toInt()
        versionName = (findProperty("appVersionName") as String?)?.takeIf { it.isNotBlank() }
            ?: providers.gradleProperty("wireguardVersionName").get()
        buildConfigField("int", "MIN_SDK_VERSION", minSdk.toString())
        buildConfigField("boolean", "SELF_UPDATER", providers.gradleProperty("wireguardSelfUpdater").orElse("false").get())
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    signingConfigs {
        if (isDebugSigningConfigured) {
            getByName("debug") {
                storeFile = debugKeystoreFile
                storePassword = debugStorePassword
                keyAlias = debugKeyAlias
                keyPassword = debugKeyPassword
            }
        }
        create("release") {
            if (isSigningConfigured) {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles("proguard-android-optimize.txt")
            if (isSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
            packaging {
                resources {
                    excludes += "DebugProbesKt.bin"
                    excludes += "kotlin-tooling-metadata.json"
                    excludes += "META-INF/*.version"
                }
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        create("googleplay") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
        }
    }
    androidResources {
        generateLocaleConfig = true
    }
    lint {
        disable += "LongLogTag"
        warning += "MissingTranslation"
        warning += "ImpliedQuantity"
        abortOnError = false
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

base {
    archivesName = "WireGuard"
}

dependencies {
    implementation(project(":tunnel"))
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.google.material)
    implementation(libs.zxing.android.embedded)
    implementation(libs.kotlinx.coroutines.android)
    // Nueva capa de UI (Compose + Material 3 Expressive)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    coreLibraryDesugaring(libs.desugarJdkLibs)
}

val requireReleaseSigning = (findProperty("requireReleaseSigning") as String?)
    ?.equals("true", ignoreCase = true) == true

gradle.taskGraph.whenReady {
    val wantsReleaseBuild = allTasks.any { task ->
        task.project == project &&
            task.name.endsWith("Release", ignoreCase = true) &&
            (task.name.startsWith("assemble") ||
                task.name.startsWith("bundle") ||
                task.name.startsWith("package"))
    }
    if (requireReleaseSigning && wantsReleaseBuild && !isSigningConfigured) {
        throw GradleException(
            "Release signing is required (-PrequireReleaseSigning=true) but not configured. Provide keystore.properties with valid storeFile, storePassword, keyAlias, and keyPassword."
        )
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xlint:unchecked")
    options.isDeprecation = true
}
