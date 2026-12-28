import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Kotlin support is built into the Android Gradle Plugin (9.0+).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kover)
}

val appVersionName = (findProperty("app.versionName") as? String) ?: "1.0.0"

// 1.2.3 becomes 10203, so that every release is newer than the one before.
val appVersionCode = appVersionName.split(".").map { it.toInt() }.let { (major, minor, patch) ->
    major * 10_000 + minor * 100 + patch
}

base {
    // Results in PSNPapp-v<version>-debug.apk
    archivesName.set("PSNPapp-v$appVersionName")
}

android {
    compileSdk = (findProperty("android.compileSdk") as String).toInt()
    namespace = "com.psnp.app"

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].kotlin.directories.add("src/androidMain/kotlin")
    sourceSets["main"].res.directories.add("src/androidMain/res")

    defaultConfig {
        applicationId = "com.psnp.app"
        minSdk = (findProperty("android.minSdk") as String).toInt()
        targetSdk = (findProperty("android.targetSdk") as String).toInt()
        versionCode = appVersionCode
        versionName = appVersionName
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file(project.findProperty("signing.storeFile") ?: "debug.keystore")
            storePassword = project.findProperty("signing.storePassword") as? String ?: "android"
            keyAlias = project.findProperty("signing.keyAlias") as? String ?: "androiddebugkey"
            keyPassword = project.findProperty("signing.keyPassword") as? String ?: "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        checkDependencies = true // also checks the shared module
        warningsAsErrors = true
        // Renovate takes care of updates; a new release must not break the build of an unrelated change.
        disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    testOptions.unitTests.isIncludeAndroidResources = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.coroutines.core)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.ktor.client.mock)
}
