package com.smartearedfox.presentation.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.smartearedfox.domain.model.withCheckbox
import com.smartearedfox.presentation.markdown.MarkdownBlock.Checkbox
import com.smartearedfox.presentation.markdown.MarkdownBlock.Type
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownReaderTest {
    @Test
    fun `plain text stays as it is, with its line breaks`() {
        assertEquals(
            listOf("Купить лампу\nи провод", "Потом  \\ всё"),
            texts(lines("Купить лампу", "и провод", "", "Потом  \\ всё")),
        )
        assertEquals(listOf("5 * 3 = 15, a_b_c, 100%"), texts("5 * 3 = 15, a_b_c, 100%"))
        assertEquals(emptyList<String>(), texts(""))
    }

    @Test
    fun `headings have levels`() {
        val blocks = readMarkdown(lines("# Один", "## Два #", "#### Четыре", "текст", "#тег"))
        assertEquals(
            listOf(Type.HEADING_1, Type.HEADING_2, Type.HEADING_3, Type.TEXT),
            blocks.map(MarkdownBlock::type),
        )
        assertEquals(listOf("Один", "Два", "Четыре", "текст\n#тег"), blocks.map { it.text.text })
    }

    @Test
    fun `styles have no marks`() {
        val text = readMarkdown("**жирный** и *курсив*, ~~нет~~, `код`").single().text
        assertEquals("жирный и курсив, нет, код", text.text)
        assertEquals("жирный", text.styled { it.fontWeight == FontWeight.Bold })
        assertEquals("курсив", text.styled { it.fontStyle == FontStyle.Italic })
        assertEquals("нет", text.styled { it.textDecoration == TextDecoration.LineThrough })
        assertEquals("код", text.styled { it.fontFamily != null })
    }

    @Test
    fun `lists have markers and levels`() {
        val blocks = readMarkdown(lines("- a", "  - b", "", "3. c", "3. d", "", "   e"))
        assertEquals(listOf("•", "•", "3.", "4.", null), blocks.map(MarkdownBlock::marker))
        assertEquals(listOf(0, 1, 0, 0, 1), blocks.map(MarkdownBlock::indent))
        assertEquals(listOf("a", "b", "c", "d", "e"), blocks.map { it.text.text })
    }

    @Test
    fun `checkbox knows its place in the text`() {
        val source = lines("Дела:", "", "- [ ] молоко", "  - [x] хлеб", "1. [X] **чай**")
        val blocks = readMarkdown(source).filter { it.checkbox != null }
        assertEquals(listOf("молоко", "хлеб", "чай"), blocks.map { it.text.text })
        assertEquals(listOf(false, true, true), blocks.map { it.checkbox?.isChecked })
        blocks.mapNotNull(MarkdownBlock::checkbox).forEach { (offset, isChecked) ->
            val changed = checkNotNull(source.withCheckbox(offset, !isChecked))
            assertTrue(Checkbox(offset, !isChecked) in readMarkdown(changed).map(MarkdownBlock::checkbox))
        }
    }

    @Test
    fun `only safe links open`() {
        assertEquals(listOf("https://a.b/c?d=1"), links("[сайт](https://a.b/c?d=1)"))
        assertEquals(listOf("https://a.b", "https://www.c.d"), links("https://a.b и www.c.d"))
        assertEquals(listOf("mailto:a@b.c"), links("[почта](mailto:a@b.c)"))
        listOf("file:///data/a", "intent://a#Intent;end", "content://a", "javascript:a()", "a.md").forEach {
            assertEquals(emptyList<String>(), links("[a]($it)"))
            assertEquals(listOf("[a]($it)"), texts("[a]($it)"))
        }
    }

    @Test
    fun `quotes, code and lines`() {
        val blocks = readMarkdown(lines("> цитата", "> дальше", "", "```", "val a", "  b", "```", "", "---"))
        assertEquals(listOf(Type.QUOTE, Type.CODE, Type.LINE), blocks.map(MarkdownBlock::type))
        assertEquals(listOf("цитата\nдальше", "val a\n  b", ""), blocks.map { it.text.text })
    }

    @Test
    fun `what cannot be shown stays as text`() {
        val table = lines("| a | b |", "|---|---|", "| 1 | 2 |")
        assertEquals(table, texts(table).joinToString("\n"))
        assertEquals(listOf("<b>тег</b>", "![фото](a.png)"), texts("<b>тег</b>\n\n![фото](a.png)"))
        assertEquals(listOf("[метка] и [ ]"), texts("[метка] и [ ]"))
        assertEquals(listOf("[a]: https://a.b"), texts("[a]: https://a.b"))
    }

    @Test
    fun `escaped marks lose the backslash`() =
        assertEquals(listOf("*не курсив* R&D <3 &amp;"), texts("""\*не курсив\* R&D <3 &amp;"""))

    private fun lines(vararg lines: String) = lines.joinToString("\n")

    private fun texts(source: String) = readMarkdown(source).map { it.text.text }

    private fun links(source: String) = readMarkdown(source).flatMap { block ->
        block.text.getLinkAnnotations(0, block.text.length).map { (it.item as LinkAnnotation.Url).url }
    }

    private fun AnnotatedString.styled(matches: (SpanStyle) -> Boolean) =
        spanStyles.single { matches(it.item) }.let { text.substring(it.start, it.end) }
}
