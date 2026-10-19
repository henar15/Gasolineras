package com.example.gasolineras

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Reads the imports of the production sources so the layer rules of AGENTS.md cannot erode unnoticed.
 *
 * Layout: `core/<module>` (shared code) and `features/<feature>/{data,domain,ui}` (vertical slices).
 * Known violations live in [KNOWN_VIOLATIONS] and the lists must match exactly: a new violation fails, and so does a
 * fixed one that is still listed, so the allowlist can only shrink.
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
    fun `given the domain layer when its imports are read then it stays pure Kotlin`() {
        val violations = sources.filter { it.layer == Layer.DOMAIN }.violations("domain") { import ->
            DOMAIN_FORBIDDEN.any(import::startsWith) || import.isFeatureLayer("ui") || import.isFeatureLayer("data")
        }

        assertKnown("domain", violations)
    }

    @Test
    fun `given the data layer when its imports are read then it reaches no ui code`() {
        val violations = sources.filter { it.layer == Layer.DATA }.violations("data") { import ->
            DATA_FORBIDDEN.any(import::startsWith) || import.isFeatureLayer("ui")
        }

        assertKnown("data", violations)
    }

    @Test
    fun `given the ui layer when its imports are read then it reaches no storage or network library`() {
        val violations = sources.filter { it.layer == Layer.UI }.violations("ui") { import ->
            UI_FORBIDDEN.any(import::startsWith)
        }

        assertKnown("ui", violations)
    }

    @Test
    fun `given a feature when its imports are read then it does not depend on another feature`() {
        val violations = sources.filter { it.feature != null }.violations("feature") { import ->
            val other = import.featureOf()
            other != null && other != feature
        }

        assertKnown("feature", violations)
    }

    @Test
    fun `given core when its imports are read then it does not depend on any feature`() {
        // core/di is the composition root: it is the one place allowed to know every feature.
        val violations = sources.filter { it.isCore && !it.path.startsWith("core/di/") }
            .violations("core") { import -> import.featureOf() != null }

        assertKnown("core", violations)
    }

    @Test
    fun `given production code when it is read then it never uses the stdlib runCatching around suspend code`() {
        val violations = sources.flatMap { file ->
            file.codeLines.filter { RUN_CATCHING.containsMatchIn(it) }.map { "catch:${file.path}: runCatching" }
        }

        assertKnown("catch", violations)
    }

    @Test
    fun `given production code when it is read then a broad catch rethrows the cancellation first`() {
        val violations = sources.flatMap { file ->
            val lines = file.codeLines
            lines.indices.filter { BROAD_CATCH.containsMatchIn(lines[it]) }
                .filterNot { i -> lines.drop(i + 1).take(3).any { "rethrowIfCurrentCoroutineCancelled" in it } }
                .map { "cancel:${file.path}: ${lines[it].trim()}" }
        }

        assertKnown("cancel", violations)
    }

    @Test
    fun `given commonMain when its imports are read then it reaches no Android or Apple platform API`() {
        val violations = sources.filter { it.sourceSet == "commonMain" }.violations("common") { import ->
            COMMON_FORBIDDEN.any(import::startsWith)
        }

        assertEquals(emptyList(), violations)
    }

    private fun assertKnown(rule: String, violations: List<String>) {
        assertEquals(KNOWN_VIOLATIONS.filter { it.startsWith("$rule:") }.sorted(), violations.sorted())
    }

    private fun List<SourceFile>.violations(rule: String, isForbidden: SourceFile.(String) -> Boolean): List<String> =
        flatMap { file -> file.imports.filter { file.isForbidden(it) }.map { "$rule:${file.path}: $it" } }

    private fun String.featureOf(): String? =
        takeIf { startsWith("$APP.features.") }?.removePrefix("$APP.features.")?.substringBefore('.')

    private fun String.isFeatureLayer(layer: String): Boolean =
        featureOf() != null && removePrefix("$APP.features.").split('.').getOrNull(1) == layer

    private enum class Layer { DOMAIN, DATA, UI, OTHER }

    private class SourceFile(val sourceSet: String, file: File) {
        private val lines = file.readLines()
        val path: String = file.invariantSeparatorsPath.substringAfter("$sourceSet/kotlin/")
            .removePrefix(APP.replace('.', '/') + "/")
        private val packageName: String = lines.firstOrNull { it.startsWith("package ") }
            ?.removePrefix("package ")?.trim().orEmpty()
        /** Lines without full-line comments. */
        val codeLines: List<String> = lines.filterNot { line -> listOf("//", "/*", "*").any { line.trimStart().startsWith(it) } }
        val imports: List<String> = lines.filter { it.startsWith("import ") }
            .map { it.removePrefix("import ").substringBefore(" as ").trim() }

        private val segments = packageName.removePrefix(APP).removePrefix(".").split('.').filter { it.isNotEmpty() }
        val isCore: Boolean = segments.firstOrNull() == "core"
        val feature: String? = segments.takeIf { it.firstOrNull() == "features" }?.getOrNull(1)

        val layer: Layer = when {
            feature != null -> when (segments.getOrNull(2)) {
                "domain" -> Layer.DOMAIN
                "data" -> Layer.DATA
                "ui" -> Layer.UI
                else -> Layer.OTHER
            }
            isCore -> when (segments.getOrNull(1)) {
                "domain" -> Layer.DOMAIN
                "data", "network", "settings" -> Layer.DATA
                "ui", "theme" -> Layer.UI
                else -> Layer.OTHER
            }
            else -> Layer.OTHER
        }
    }

    private companion object {
        const val APP = "com.example.gasolineras"

        val RUN_CATCHING = Regex("""(?<![\w.])runCatching\b""")
        val BROAD_CATCH = Regex("""catch \((\w+|_): (Throwable|Exception)\)""")

        val DOMAIN_FORBIDDEN = listOf(
            "$APP.core.ui.", "$APP.core.theme.", "$APP.core.data.", "$APP.core.network.", "$APP.core.settings.",
            "$APP.core.platform.", "androidx.compose.", "io.ktor.", "androidx.room", "androidx.datastore", "org.koin."
        )
        val DATA_FORBIDDEN = listOf(
            "$APP.core.ui.", "$APP.core.theme.", "$APP.core.platform.", "androidx.compose."
        )
        val UI_FORBIDDEN = listOf("io.ktor.", "androidx.room", "androidx.datastore", "kotlinx.io.")
        val COMMON_FORBIDDEN = listOf(
            "android.", "androidx.activity.", "androidx.work.", "androidx.glance.",
            "com.google.android.", "org.osmdroid.", "platform."
        )

        // Exact list of today's violations (Phase 5 baseline). The `catch` ones are non-suspend file reads that disappear
        // with DataStore and Room. Fix them in Phases 6-9 and delete the lines.
        val KNOWN_VIOLATIONS = listOf(
            "catch:core/data/PersistentList.kt: runCatching",
            "catch:core/data/PersistentList.kt: runCatching",
            "catch:core/data/StationCache.kt: runCatching",
            "catch:core/settings/SettingsRepository.kt: runCatching",
            "catch:core/settings/SettingsRepository.kt: runCatching",
            "catch:features/garage/data/ProfilesRepositoryImpl.kt: runCatching",
            "catch:features/garage/data/ProfilesRepositoryImpl.kt: runCatching",
            "catch:features/garage/data/ProfilesRepositoryImpl.kt: runCatching",
            "catch:features/garage/data/ProfilesRepositoryImpl.kt: runCatching",
            "core:core/network/RoutesApi.kt: $APP.features.route.domain.decodePolyline",
            "core:core/platform/Alerts.android.kt: $APP.features.favorites.domain.FavoritesRepository",
            "core:core/platform/Alerts.android.kt: $APP.features.favorites.domain.Favorite",
            "data:features/garage/data/ProfilesRepositoryImpl.kt: $APP.core.platform.moveReplacing",
            "feature:features/explore/ui/ExploreScreen.kt: $APP.features.favorites.domain.FavoritesRepository",
            "feature:features/explore/ui/ExploreScreen.kt: $APP.features.settings.ui.SettingsSheet",
            "feature:features/explore/ui/ExploreScreen.kt: $APP.features.stationdetail.domain.HistoryRepository",
            "feature:features/explore/ui/ExploreScreen.kt: $APP.features.stationdetail.ui.StationDetailContent",
            "feature:features/garage/ui/ProfileEditorScreen.kt: $APP.features.explore.ui.FuelRow",
            "feature:features/garage/ui/ProfileEditorScreen.kt: $APP.features.explore.ui.RADII_KM",
            "feature:features/garage/ui/ProfileEditorScreen.kt: $APP.features.settings.ui.SwitchRow",
            "feature:features/lpg/ui/LpgScreen.kt: $APP.features.explore.ui.LocationState",
            "feature:features/route/ui/RouteScreen.kt: $APP.features.explore.ui.FuelRow",
            "feature:features/route/ui/RouteScreen.kt: $APP.features.explore.ui.LocationState",
            "feature:features/stationdetail/ui/DetailScreen.kt: $APP.features.explore.ui.ExploreViewModel",
            "feature:features/stationdetail/ui/DetailScreen.kt: $APP.features.explore.ui.LocationState",
            "feature:features/stationdetail/ui/DetailScreen.kt: $APP.features.favorites.domain.FavoritesRepository",
            "feature:features/stationdetail/ui/StationDetailContent.kt: $APP.features.explore.ui.ExploreUiState",
            "feature:features/stationdetail/ui/StationDetailContent.kt: $APP.features.explore.ui.LocationState",
            "feature:features/stationdetail/ui/StationDetailContent.kt: $APP.features.explore.ui.ProvincialAverage",
            "feature:features/stationdetail/ui/StationDetailContent.kt: $APP.features.explore.ui.StationItem",
            "feature:features/stationdetail/ui/StationDetailContent.kt: $APP.features.favorites.domain.FavoritesRepository"
        )
    }
}
