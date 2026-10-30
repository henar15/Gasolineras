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

    /** The Android app (outside `shared`): path relative to its package folder and its code lines. */
    private val androidAppSources: List<Pair<String, List<String>>> =
        File("../androidApp/src/main/kotlin").walkTopDown().filter { it.extension == "kt" }
            .map { file -> "androidApp/" + file.invariantSeparatorsPath.substringAfter("/kotlin/") to file.readLines() }
            .map { (path, lines) ->
                path to lines.filterNot { line -> listOf("//", "/*", "*").any { line.trimStart().startsWith(it) } }
            }
            .toList()

    private val sources: List<SourceFile> = listOf("commonMain", "androidMain", "iosMain", "wasmJsMain")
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
        // core/di, core/navigation and core/database are the composition roots: the only places allowed to know every feature.
        val roots = listOf("core/di/", "core/navigation/", "core/database/")
        val violations = sources.filter { src -> src.isCore && roots.none { src.path.startsWith(it) } }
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
    fun `given commonMain when its imports are read then it reaches no Android, Apple or browser API`() {
        val violations = sources.filter { it.sourceSet == "commonMain" }.violations("common") { import ->
            COMMON_FORBIDDEN.any(import::startsWith)
        }

        assertEquals(emptyList(), violations)
    }

    @Test
    fun `given the ui code when it is read then it has no hardcoded user text`() {
        // The words of the app are in the resources: the screens, the formatting helpers, the domain and the Android app.
        val found = (sources.filter { it.isUserFacing }.map { it.path to it.codeLines } +
            androidAppSources.map { it.first to it.second }).flatMap { (path, codeLines) ->
            codeLines
                .filterNot { line -> TEXT_EXEMPT_LINES.any(line::contains) }
                .flatMap { line -> STRING_LITERAL.findAll(line).map { it.groupValues[1] }.toList() }
                .map { literal -> TEMPLATE.replace(literal, "") }
                .filter { text -> LETTERS.containsMatchIn(text) && (' ' in text.trim() || text.trim().first().isUpperCase()) }
                .map { text -> "$path: $text" }
        }

        assertEquals(KNOWN_LITERALS.sorted(), found.sorted())
    }

    @Test
    fun `given the production code when it is read then the price unit comes only from the fuel type`() {
        // GIVEN the unit symbol is written once, in Formats.kt, and the texts take it as a parameter
        val inCode = sources.filter { it.path != PRICE_UNIT_SYMBOL_FILE }.flatMap { file ->
            file.codeLines
                .filter { line ->
                    STRING_LITERAL.findAll(line).any { literal -> PRICE_UNIT_LITERALS.any { it in literal.value } }
                }
                .map { "${file.path}: ${it.trim()}" }
        }
        val inTexts = File("src/commonMain/composeResources").listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("values") }.sortedBy { it.name }
            .flatMap { dir ->
                File(dir, "strings.xml").takeIf { it.exists() }?.readLines().orEmpty().map { dir.name to it }
            }
            .mapNotNull { (dir, line) ->
                STRING_RESOURCE.find(line)?.destructured?.let { (name, text) -> Triple(dir, name, text) }
            }
            .filter { (_, name, text) -> name !in LITER_ONLY_TEXTS && PRICE_UNIT_LITERALS.any { it in text } }
            .map { (dir, name, _) -> "$dir/strings.xml: $name" }

        // THEN no code or text hard-wires "€/L" or "€/kg" except the refuel texts, which are always in liters
        assertEquals(emptyList(), inCode + inTexts)
    }

    @Test
    fun `given the ui code when it is read then font weights and sp sizes stay in the theme`() {
        // GIVEN type decisions live in core/theme (PriceTypography and the Material typography)
        val found = sources.filter { !it.path.startsWith("core/theme/") }.flatMap { file ->
            file.codeLines.flatMap { line -> TYPE_OVERRIDE.findAll(line).map { file.path }.toList() }
        }

        // THEN only the known leftovers remain; each branch empties its files from KNOWN_TYPE_OVERRIDES
        assertEquals(KNOWN_TYPE_OVERRIDES.sorted(), found.sorted())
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

        /** Where the user's text is shown: it comes from `composeResources`, never from the code. */
        val isUserFacing: Boolean = path.substringAfterLast('/') !in NOT_TEXT_FILES &&
            ("/ui/" in "/$path" || path.startsWith("core/theme/") || path.startsWith("core/platform/") ||
                path.startsWith("core/navigation/") || path.startsWith("core/utils/") || "/domain/" in "/$path")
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
            "com.google.android.", "org.osmdroid.", "platform.",
            // Web (wasmJs): the browser DOM, WebGL types and their interop.
            "kotlinx.browser.", "org.w3c.", "org.khronos."
        )

        val STRING_LITERAL = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")
        val TEMPLATE = Regex("\\$\\{[^}]*}|\\$\\w+")
        val LETTERS = Regex("[A-Za-z\u00c0-\u00ff]{3,}")

        /**
         * Lines whose strings are not user text: logs, preconditions, constants, resource lookups and inline JavaScript
         * (`js("...")` on web).
         */
        val TEXT_EXEMPT_LINES = listOf(
            "import ", "const val", "Logger", "log.", "@Suppress", "Res.string", "Res.array", "error(", "require(", "check(",
            "js("
        )

        /** The only file that writes the price unit symbol (`PriceUnit.symbol`). */
        const val PRICE_UNIT_SYMBOL_FILE = "core/utils/Formats.kt"
        val PRICE_UNIT_LITERALS = listOf("€/L", "€/kg")
        val STRING_RESOURCE = Regex("""<string name="(\w+)">(.*)</string>""")

        /** Texts about refuels, which are always entered and shown in liters. */
        val LITER_ONLY_TEXTS = setOf("refuels_row_price", "refuels_price_field")

        /** Files made of identifiers and of the Ministry's own data (icon, brand and province names), not of text. */
        val NOT_TEXT_FILES = setOf("AppIcons.kt", "BrandLogos.kt", "Brands.kt", "Provinces.kt")

        /**
         * Literals that look like text but are not translatable: the name of a map tile source. New user text goes in
         * `composeResources/values/strings.xml`.
         */
        val KNOWN_LITERALS = listOf(
            "core/platform/Map.android.kt: IGNBase"
        )

        /** A hand-set font weight or an `.sp` size: type belongs to the theme's typography tokens (A-19). */
        val TYPE_OVERRIDE = Regex("""fontWeight\s*=|[\w)]\.sp\b""")

        /**
         * One entry per occurrence outside `core/theme`, no line numbers so moving code does not break it. The list only
         * shrinks: a branch that touches a file moves its text to a typography token and deletes its entries.
         */
        val KNOWN_TYPE_OVERRIDES = listOf(
            "core/ui/components/BrandLogo.kt",
            "features/explore/ui/FiltersSheet.kt",
            "features/explore/ui/FiltersSheet.kt",
            "features/explore/ui/components/ExploreMessages.kt",
            "features/explore/ui/components/SuggestionsPanel.kt",
            "features/stationdetail/ui/AllPrices.kt",
            "features/stationdetail/ui/AllPrices.kt",
            "features/stationdetail/ui/AllPrices.kt",
            "features/stationdetail/ui/AllPrices.kt",
            "features/stationdetail/ui/BestDay.kt",
            "features/stationdetail/ui/PriceChart.kt"
        )

        // Exact list of today's violations (Phase 5 baseline). The `catch` ones are non-suspend file reads that disappear
        // with DataStore and Room. Fix them in Phases 6-9 and delete the lines.
        val KNOWN_VIOLATIONS = emptyList<String>()
    }
}
