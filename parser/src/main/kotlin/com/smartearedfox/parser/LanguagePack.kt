package com.smartearedfox.parser

import com.smartearedfox.parser.languages.English
import com.smartearedfox.parser.languages.Russian

/** Everything that depends on a speech language. To add a language, write one more pack and list it in [Languages]. */
class LanguagePack(
    /** ISO 639-1, as the speech engine expects it. */
    val code: String,
    /** Sounds that are not words. Gets a word in lower case. */
    internal val filler: Regex,
    /** Units that look like a filler. They stay after a number. */
    internal val units: Set<String>,
    /** Words that people repeat on purpose. Words with digits are never counted as repeated. */
    internal val repeatable: Set<String>,
    /** Words before the note that only say that it is one. */
    internal val openers: List<List<String>>,
    /** A command is a verb, a preposition and the name of a page, with [links] allowed between them. */
    internal val verbs: Set<String>,
    internal val prepositions: Set<String>,
    internal val links: Set<String>,
    /** What a page is called. */
    internal val pageWords: Set<String>,
    /** Forms of a word differ only in these endings. An empty one is for the word without an ending. */
    internal val endings: Set<String>,
)

object Languages {
    val all: List<LanguagePack> = listOf(Russian, English)

    /** The code of the language, or of English if there is no such one. */
    fun supported(code: String): String = pack(code).code

    fun parser(code: String): NoteParser = RuleParser(pack(code))

    private fun pack(code: String) = all.find { it.code == code } ?: English
}

/** Splits the words of a pack, so that it stays readable. */
internal fun words(text: String): Set<String> = text.trim().split(Regex("""\s+""")).toSet()
