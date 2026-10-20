// Top-level build file. Module settings live in domain/ and app/.

// Build output goes outside the project folder (PRD §8.4):
//  - the project path has Korean characters (바탕화면\간판), and Gradle's test workers on Windows
//    cannot load test classes from such a path (ClassNotFoundException);
//  - the project folder is synced by OneDrive, which should not sync build output.
// Each checkout gets its own folder (name + path hash), so clones and git worktrees do not overwrite each other.
// Override the parent folder with -Pganpan.buildRoot=... or in ~/.gradle/gradle.properties.
val buildRoot: String = providers.gradleProperty("ganpan.buildRoot")
    .getOrElse(System.getProperty("user.home") + "/.ganpan-build")
val checkoutId = "${rootProject.name}-" + Integer.toHexString(rootDir.canonicalPath.hashCode())
allprojects {
    layout.buildDirectory.set(file("$buildRoot/$checkoutId/${project.name}"))
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
