package com.smartearedfox.presentation.about

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTest {
    private val folder = File("../docs/legal")

    @Test
    fun `the app shows the text without the title of the file`() {
        val text = File(folder, "terms-of-use.en.md").readText().toDocumentText()
        assertTrue(text, text.startsWith("- **Effective date:**"))
        assertTrue("[Privacy Policy](https://document/privacy-policy.en.md)" in text)
    }

    /** They always change together. */
    @Test
    fun `both languages have the same sections, date and address`() {
        listOf("terms-of-use", "privacy-policy").forEach { name ->
            val (russian, english) = listOf("ru", "en").map { File(folder, "$name.$it.md").readLines() }
            assertEquals(russian.map(::shape), english.map(::shape))
            val dates = listOf(russian, english).map { lines -> lines.first { it.startsWith("- **") } }
            assertEquals(1, dates.map { date -> date.filter(Char::isDigit).toList().sorted() }.toSet().size)
        }
    }

    @Test
    fun `no table gets into a document, because the app cannot show it`() =
        folder.listFiles().orEmpty().forEach { file -> assertFalse(file.readLines().any { it.startsWith("|") }) }

    /** A link is found by the title of the document, so the title must be there letter by letter. */
    @Test
    fun `texts with links have the titles of the documents`() = listOf("values", "values-ru").forEach { folder ->
        val strings = Regex("""<string name="(\w+)">(.*)</string>""")
            .findAll(File("src/main/res/$folder/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
        assertTrue(strings.getValue("terms_title") in strings.getValue("start_consent"))
        assertTrue(strings.getValue("privacy_title") in strings.getValue("start_consent"))
        assertTrue(strings.getValue("privacy_title") in strings.getValue("consent_text"))
        listOf("terms_file", "privacy_file").forEach { assertTrue(File(this.folder, strings.getValue(it)).exists()) }
    }

    /** What kind of line it is, with the number of its section. */
    private fun shape(line: String) = Regex("""^(## \d+|#+|- \*\*|-|)""").find(line)?.value to line.isBlank()
}
