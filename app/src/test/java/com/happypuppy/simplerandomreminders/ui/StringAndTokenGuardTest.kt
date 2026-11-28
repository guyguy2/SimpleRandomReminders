package com.happypuppy.simplerandomreminders.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class StringAndTokenGuardTest {

    private fun productionUiFiles(): List<File> =
        File("src/main/java/com/happypuppy/simplerandomreminders/ui")
            .walkTopDown()
            .filter { file ->
                file.isFile &&
                    file.extension == "kt" &&
                    "/ui/theme/" !in file.path.replace('\\', '/')
            }
            .toList()

    /** Strips everything from the first `@Preview` annotation onward so preview sample data is ignored. */
    private fun withoutPreviews(source: String): String {
        val previewIndex = source.indexOf("@Preview")
        return if (previewIndex >= 0) source.substring(0, previewIndex) else source
    }

    @Test
    fun noHardcodedHexColorsOrRawSpOutsideTheme() {
        val forbidden = listOf(
            Regex("""\bColor\(0x[0-9A-Fa-f]{6,8}\)"""),
            Regex("""\bColor\.(White|Black|Red|Gray|LightGray|DarkGray)\b"""),
            Regex("""\bfontSize\s*=\s*\d+(?:\.\d+)?\.sp\b"""),
        )
        val hits = productionUiFiles().flatMap { file ->
            val text = withoutPreviews(file.readText())
            forbidden.flatMap { rx ->
                rx.findAll(text).map { "${file.name}: ${it.value}" }
            }
        }
        assertEquals(
            "Use MaterialTheme tokens instead of raw colors/sp:\n${hits.joinToString("\n")}",
            emptyList<String>(),
            hits,
        )
    }

    @Test
    fun noHardcodedUiStringsInProductionComposables() {
        val forbidden = listOf(
            Regex("""\bText\(\s*"[^"]*[A-Za-z][^"]*"\s*\)"""),
            Regex("""\bcontentDescription\s*=\s*"[^"]*[A-Za-z][^"]*""""),
        )
        val hits = productionUiFiles().flatMap { file ->
            val text = withoutPreviews(file.readText())
            forbidden.flatMap { rx ->
                rx.findAll(text).map { "${file.name}: ${it.value}" }
            }
        }
        assertEquals(
            "Externalize user-facing strings to res/values/strings.xml:\n${hits.joinToString("\n")}",
            emptyList<String>(),
            hits,
        )
    }
}
