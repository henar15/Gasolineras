package com.example.gasolineras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Reads the imports of the production sources so the layer rules of AGENTS.md cannot erode unnoticed.
 *
 * It encodes the CURRENT layout (domain / data / ui / platform packages); Phase 5 rewrites it for core/ and
 * features/. Known violations live in [KNOWN_VIOLATIONS] and the lists must match exactly: a new violation fails,
 * and so does a fixed one that is still listed, so the allowlist can only shrink.
 */
class ArchitectureTest {

    private val sources: List<SourceFile> = listOf("commonMain", "androidMain", "iosMain")
        .map { it to File("src/$it/kotlin") }
        .filter { (_, dir) -> dir.isDirectory }
        .flatMap { (sourceSet, dir) ->
            dir.walkTopDown().filter { it.extension == "kt" }.map { SourceFile(sourceSet, it) }.toList()
        }

    @Test
    fun `given the source sets when they are read then the production files are found`() {
        assertTrue(sources.size > 80, "only ${sources.size} source files found")
    }

    @Test
    fun `given the domain layer when its imports are read then it reaches no ui, data or platform code`() {
        val violations = sources.filter { it.layer == "domain" }.violations { import ->
            import.startsWith("$APP.ui.") || import.startsWith("$APP.data.") || import.startsWith("$APP.platform.")
        }

        assertEquals(KNOWN_VIOLATIONS.filter { it.startsWith("domain:") }.sorted(), violations.sorted())
    }

    @Test
    fun `given the data layer when its imports are read then it reaches no ui or platform code`() {
        val violations = sources.filter { it.layer == "data" }.violations { import ->
            import.startsWith("$APP.ui.") || import.startsWith("$APP.platform.")
        }

        assertEquals(KNOWN_VIOLATIONS.filter { it.startsWith("data:") }.sorted(), violations.sorted())
    }

    @Test
    fun `given commonMain when its imports are read then it reaches no Android or Apple platform API`() {
        val violations = sources.filter { it.sourceSet == "commonMain" }.violations { import ->
            COMMON_FORBIDDEN.any(import::startsWith)
        }

        assertEquals(emptyList(), violations)
    }

    private fun List<SourceFile>.violations(isForbidden: (String) -> Boolean): List<String> =
        flatMap { file -> file.imports.filter(isForbidden).map { "${file.layer}:${file.path}: $it" } }

    private class SourceFile(val sourceSet: String, file: File) {
        private val lines = file.readLines()
        val path: String = file.invariantSeparatorsPath.substringAfter("src/")
        val packageName: String = lines.firstOrNull { it.startsWith("package ") }
            ?.removePrefix("package ")?.trim().orEmpty()
        val imports: List<String> = lines.filter { it.startsWith("import ") }
            .map { it.removePrefix("import ").substringBefore(" as ").trim() }

        /** First package segment under the app package: domain, data, ui or platform. */
        val layer: String? = packageName.takeIf { it.startsWith("$APP.") }
            ?.removePrefix("$APP.")?.substringBefore('.')
    }

    private companion object {
        const val APP = "com.example.gasolineras"

        val COMMON_FORBIDDEN = listOf(
            "android.", "androidx.activity.", "androidx.work.", "androidx.glance.",
            "com.google.android.", "org.osmdroid.", "platform."
        )

        // Exact list of today's violations (Phase 4 baseline). Fix them in Phases 5-6 and delete the lines.
        val KNOWN_VIOLATIONS = listOf(
            "domain:commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt: $APP.ui.list.Filters",
            "domain:commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt: $APP.ui.list.SortOrder",
            "domain:commonMain/kotlin/com/example/gasolineras/domain/model/Perfil.kt: $APP.ui.list.DEFAULT_RADIUS_KM",
            "data:commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt: $APP.ui.list.SortOrder",
            "data:commonMain/kotlin/com/example/gasolineras/data/local/PerfilesRepositorio.kt: $APP.platform.moveReplacing"
        )
    }
}
