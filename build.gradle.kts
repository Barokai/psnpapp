import com.diffplug.spotless.LineEnding

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.kotlin.multiplatform).apply(false)
    alias(libs.plugins.android.application).apply(false)
    alias(libs.plugins.android.kmp.library).apply(false)
    alias(libs.plugins.compose.multiplatform).apply(false)
    alias(libs.plugins.compose.compiler).apply(false)
    alias(libs.plugins.spotless)
}

repositories {
    mavenCentral() // ktlint
}

// The rules are in .editorconfig. "./gradlew spotlessApply" formats, "spotlessCheck" only checks.
spotless {
    lineEndings = LineEnding.PRESERVE
    val ktlint = libs.versions.ktlint.get()
    kotlin {
        target("androidApp/src/**/*.kt", "shared/src/**/*.kt")
        ktlint(ktlint)
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts")
        ktlint(ktlint)
    }
}

apply(from = "gradle/quality.gradle.kts")
