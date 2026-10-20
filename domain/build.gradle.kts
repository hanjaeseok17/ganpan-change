import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module (rule H1): no Android, Compose, serialization or ML Kit here.
// Anything outside the app's own rules goes behind a port in com.ganpanchange.domain.port.
plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    api(libs.kotlinx.coroutines.core)   // StateFlow/Flow are part of the public API

    // Hand-written fakes shared by every test (rule D4)
    testFixturesImplementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
