package com.example.gasolineras

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.w3c.dom.Element

/**
 * Keeps every translation of `composeResources` in step with the Spanish base (`values/strings.xml`): the same keys,
 * the same placeholders in each text and no empty text. A key added to the base without its translation fails here
 * instead of showing up in Spanish inside the English app.
 */
class StringResourcesTest {

    private val resources = File("src/commonMain/composeResources")

    private fun parse(dir: String): Map<String, List<String>> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(resources, "$dir/strings.xml")).documentElement
        val found = mutableMapOf<String, List<String>>()
        for (i in 0 until root.childNodes.length) {
            val node = root.childNodes.item(i) as? Element ?: continue
            val name = "${node.tagName}:${node.getAttribute("name")}"
            check(name !in found) { "$dir: $name is defined twice" }
            found[name] = when (node.tagName) {
                "string" -> listOf(node.textContent)
                "string-array" -> (0 until node.getElementsByTagName("item").length)
                    .map { node.getElementsByTagName("item").item(it).textContent }
                else -> error("$dir: unsupported resource ${node.tagName}")
            }
        }
        return found
    }

    private fun placeholders(text: String) = PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

    @Test
    fun `given the supported languages when the resources are listed then each has its strings file`() {
        // GIVEN / WHEN / THEN
        SUPPORTED_LANGUAGES.forEach { language ->
            assertTrue(File(resources, "values-$language/strings.xml").exists(), "values-$language/strings.xml")
        }
    }

    @Test
    fun `given a translation when it is compared with the base then it has the same keys`() {
        // GIVEN
        val base = parse("values")

        // WHEN / THEN
        SUPPORTED_LANGUAGES.forEach { language ->
            val translated = parse("values-$language")
            assertEquals(emptyList(), (base.keys - translated.keys).sorted(), "missing in $language")
            assertEquals(emptyList(), (translated.keys - base.keys).sorted(), "not in the base ($language)")
        }
    }

    @Test
    fun `given a translation when it is compared with the base then each text keeps its placeholders`() {
        // GIVEN
        val base = parse("values")

        // WHEN / THEN
        SUPPORTED_LANGUAGES.forEach { language ->
            val translated = parse("values-$language")
            val broken = base.flatMap { (key, texts) ->
                val other = translated[key] ?: return@flatMap emptyList()
                texts.indices.filter { placeholders(texts[it]) != placeholders(other.getOrElse(it) { "" }) }
                    .map { "$language $key[$it]" }
            }
            assertEquals(emptyList(), broken)
        }
    }

    @Test
    fun `given a translation when its texts are read then none is empty and arrays have the base length`() {
        // GIVEN
        val base = parse("values")

        // WHEN / THEN
        SUPPORTED_LANGUAGES.forEach { language ->
            val translated = parse("values-$language")
            val empty = translated.filter { (_, texts) -> texts.any { it.isBlank() } }.keys.sorted()
            val wrongSize = translated.filter { (key, texts) -> base[key]?.size?.let { it != texts.size } ?: false }.keys
            assertEquals(emptyList(), empty, "empty in $language")
            assertEquals(emptySet(), wrongSize, "array length in $language")
        }
    }

    private companion object {
        /** The languages besides the Spanish base: each one needs its `values-<code>/strings.xml`. */
        val SUPPORTED_LANGUAGES = listOf("en")

        /** `%1$s`, `%2$d`, `%s`: what the text promises to fill in. */
        val PLACEHOLDER = Regex("""%(\d+\$)?[sdf]""")
    }
}
