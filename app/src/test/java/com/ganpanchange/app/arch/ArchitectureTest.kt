package com.ganpanchange.app.arch

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Design rules from docs/IMPLEMENTATION_DESIGN.md §1, checked on the source files (TC-ARCH-01..08).
 * Unit tests run with the module directory (app/) as the working directory.
 */
class ArchitectureTest {

    private val appMain = File("src/main/java/com/ganpanchange/app")
    private val domainMain = File("../domain/src/main/kotlin/com/ganpanchange/domain")

    private fun kotlinFiles(dir: File): List<File> =
        dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun File.imports(): List<String> =
        readLines().map { it.trim() }.filter { it.startsWith("import ") }

    /** Code lines without line comments, so "!!" or "Color(0x" inside comments does not count. */
    private fun File.codeLines(): List<String> =
        readLines().map { it.substringBefore("//") }.filterNot { it.trim().startsWith("*") || it.trim().startsWith("/*") }

    private fun assertNoViolations(rule: String, violations: List<String>) =
        assertTrue(violations.isEmpty(), "$rule\n" + violations.joinToString("\n"))

    @Test fun `소스 폴더가 있다`() {
        assertTrue(appMain.isDirectory, "missing ${appMain.absolutePath}")
        assertTrue(domainMain.isDirectory, "missing ${domainMain.absolutePath}")
    }

    @Test fun `ARCH-01 도메인은 안드로이드·Compose·직렬화·ML Kit를 모른다`() {
        val forbidden = listOf("android.", "androidx.", "kotlinx.serialization", "com.google.", "coil")
        val violations = kotlinFiles(domainMain).flatMap { f ->
            f.imports().filter { imp -> forbidden.any { imp.removePrefix("import ").startsWith(it) } }.map { "${f.name}: $it" }
        }
        assertNoViolations("H1: :domain must stay pure Kotlin", violations)

        val build = File("../domain/build.gradle.kts").codeLines().joinToString("\n")
        listOf("com.android", "androidx", "serialization", "compose").forEach {
            assertTrue(it !in build, "H1: domain/build.gradle.kts must not depend on $it")
        }
    }

    @Test fun `ARCH-02 화면 코드는 어댑터를 직접 import하지 않는다`() {
        val violations = kotlinFiles(File(appMain, "ui")).flatMap { f ->
            f.imports().filter { "com.ganpanchange.app.adapter" in it }.map { "${f.name}: $it" }
        }
        assertNoViolations("H5: ui must not import adapters", violations)
    }

    @Test fun `ARCH-03 어댑터는 화면 코드를 import하지 않는다`() {
        val violations = kotlinFiles(File(appMain, "adapter")).flatMap { f ->
            f.imports().filter { "com.ganpanchange.app.ui" in it }.map { "${f.name}: $it" }
        }
        assertNoViolations("H2: adapters must not import ui", violations)
    }

    @Test fun `ARCH-04 ViewModel은 Context를 갖지 않는다`() {
        val violations = kotlinFiles(appMain).filter { it.name.endsWith("ViewModel.kt") }.flatMap { f ->
            f.imports().filter { it.contains("android.content.Context") || it.contains("android.app.Application") }
                .map { "${f.name}: $it" }
        }
        assertNoViolations("D1: ViewModels get services, not Context", violations)
    }

    @Test fun `ARCH-05 main 코드에 !! 가 없다`() {
        val violations = (kotlinFiles(appMain) + kotlinFiles(domainMain)).flatMap { f ->
            f.codeLines().withIndex().filter { "!!" in it.value }.map { "${f.name}:${it.index + 1}" }
        }
        assertNoViolations("C5: no !! in main code", violations)
    }

    @Test fun `ARCH-06 화면 코드는 색 코드를 직접 쓰지 않는다`() {
        val dirs = listOf(File(appMain, "ui/screen"), File(appMain, "ui/component"))
        val violations = dirs.flatMap { kotlinFiles(it) }.flatMap { f ->
            f.codeLines().withIndex().filter { "Color(0x" in it.value }.map { "${f.name}:${it.index + 1}" }
        }
        assertNoViolations("C6: colors come from ui/theme tokens only", violations)
    }

    @Test fun `ARCH-07 AppContainer는 조립 장소에서만 쓴다`() {
        val allowed = { f: File ->
            f.path.replace('\\', '/').contains("/di/") || f.name == "GanpanApplication.kt" ||
                f.name == "MainActivity.kt" || f.name.endsWith("Route.kt")
        }
        val violations = kotlinFiles(appMain).filterNot(allowed).filter { f ->
            f.codeLines().any { "AppContainer" in it }
        }.map { it.name }
        assertNoViolations("D2: only di/, GanpanApplication, MainActivity and *Route files may use AppContainer", violations)
    }

    @Test fun `ARCH-08 main 코드에 lateinit이 없다`() {
        val violations = (kotlinFiles(appMain) + kotlinFiles(domainMain)).flatMap { f ->
            f.codeLines().withIndex().filter { Regex("""\blateinit\b""").containsMatchIn(it.value) }.map { "${f.name}:${it.index + 1}" }
        }
        assertNoViolations("C5: no lateinit in main code", violations)
    }
}
