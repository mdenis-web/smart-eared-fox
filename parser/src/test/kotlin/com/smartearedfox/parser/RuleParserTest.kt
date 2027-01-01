package com.smartearedfox.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The phrases are in `resources`, one file for each language. Add there every phrase that was parsed wrongly. */
class RuleParserTest {
    @Test
    fun `phrases of all languages`() {
        val errors = Languages.all.flatMap { language -> errors(language) }
        assertTrue(errors.joinToString("\n", "\n"), errors.isEmpty())
    }

    private fun errors(language: LanguagePack): List<String> {
        val lines = checkNotNull(javaClass.getResource("/${language.code}.txt")).readText().lines()
        val pages = lines.first().substringAfter(':').split(',').map(String::trim)
        val parser = RuleParser(language)
        return lines.filter { it.isNotBlank() && !it.startsWith('#') }.mapNotNull { line ->
            val (spoken, page, text) = line.split('|').map(String::trim)
            val note = parser.parse(spoken, pages)
            val actual = "${note.page?.let(pages::get) ?: "-"} | ${note.text}"
            if (actual == "$page | $text") null else "$spoken\n  expected $page | $text\n  was      $actual"
        }
    }

    @Test
    fun `says what was removed`() {
        val note = parser.parse("Э-э, добавь в идеи, ммм, надо надо подумать.", listOf("Дом", "Идеи"))
        assertEquals(
            ParsedNote("Надо подумать.", 1, Removed(listOf("э-э", "ммм"), 1, "добавь в идеи")),
            note.lowerCommand(),
        )
        assertTrue(parser.parse("Купить молоко.", listOf("Дом")).removed.isEmpty)
    }

    @Test
    fun `cleaning can be off`() {
        val note = parser.parse("Запиши в дом э-э надо надо подумать.", listOf("Дом"), isCleaning = false)
        assertEquals(ParsedNote("Э-э надо надо подумать.", 0, Removed(command = "Запиши в дом")), note)
    }

    @Test
    fun `strange names of pages are no problem`() {
        val pages = listOf("", "🦊", "C++ / Kotlin", "Дом")
        assertEquals(2, parser.parse("Запиши в C Kotlin почитать про корутины.", pages).page)
        assertEquals(3, parser.parse("Запиши в дом.", pages).page)
        assertEquals(ParsedNote("", null, Removed()), parser.parse("  ", pages))
    }

    private fun ParsedNote.lowerCommand() = copy(removed = removed.copy(command = removed.command?.lowercase()))

    private companion object {
        val parser = RuleParser(Languages.all.first { it.code == "ru" })
    }
}
