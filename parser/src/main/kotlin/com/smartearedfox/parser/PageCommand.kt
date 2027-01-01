package com.smartearedfox.parser

private const val MIN_STEM = 2
private const val MIN_WORD = 3
private val WORD = Regex("""[\p{L}\p{N}]+""")

/** [length] is how many words the command takes at the beginning of the text. */
internal class FoundCommand(val length: Int, val page: Int?)

/**
 * Finds "add to Ideas" at the beginning of the text. Without a page of that name it is not a command:
 * "add to the soup some salt" is a note.
 */
internal class PageCommand(private val language: LanguagePack, pages: List<String>) {
    private class Title(val page: Int, val words: List<String>)

    private class Match(val end: Int, val title: Title, val sameLetters: Int)

    private val titles = pages.mapIndexed { page, title -> Title(page, title.split()) }.filter { it.words.isNotEmpty() }

    fun find(words: List<String>): FoundCommand {
        val start = openerLength(words)
        val match = findPage(words, start)
        return when {
            match != null -> FoundCommand(match.end + pageWordLength(words, match.end), match.title.page)

            // The words alone are the whole note.
            words.drop(start).all { it.bare().isEmpty() } -> FoundCommand(0, null)

            else -> FoundCommand(start, null)
        }
    }

    /** "Page" in "add to my travel page, book a hotel". Without the comma it may belong to the note. */
    private fun pageWordLength(words: List<String>, at: Int): Int {
        val word = words.getOrNull(at) ?: return 0
        return if (word.bare() in language.pageWords && !word.last().isLetterOrDigit()) 1 else 0
    }

    private fun openerLength(words: List<String>): Int = language.openers
        .firstOrNull { opener -> words.take(opener.size).map(String::bare) == opener }?.size ?: 0

    private fun findPage(words: List<String>, start: Int): Match? {
        val verb = skip(words, start) { it.isEmpty() }
        val preposition = skip(words, verb + 1) { it.isEmpty() || it in language.links }
        val isCommand = words.getOrNull(verb)?.bare() in language.verbs &&
            words.getOrNull(preposition)?.bare() in language.prepositions
        if (!isCommand) return null
        // The name may begin with a word that is skipped otherwise, as in "My page".
        val last = skip(words, preposition + 1) { it.isEmpty() || it in language.links }
        return (preposition + 1..last).firstNotNullOfOrNull { bestTitle(words, it) }
    }

    private inline fun skip(words: List<String>, from: Int, isSkipped: (String) -> Boolean): Int {
        var at = from
        while (at < words.size && isSkipped(words[at].bare())) at++
        return at
    }

    /** The longest name wins, then the one with the closest form. */
    private fun bestTitle(words: List<String>, start: Int): Match? = titles.mapNotNull {
        match(words, start, it)
    }.maxWithOrNull(compareBy({ it.title.words.size }, Match::sameLetters))

    private fun match(words: List<String>, start: Int, title: Title): Match? {
        val spoken = mutableListOf<String>()
        var end = start
        while (spoken.size < title.words.size && end < words.size) spoken += words[end++].split()
        if (spoken.size != title.words.size) return null
        val same = spoken.zip(title.words).map { (a, b) -> sameLetters(a, b) }
        return if (0 in same) null else Match(end, title, same.sum())
    }

    /** How many letters two forms of one word share, or 0 for different words. */
    private fun sameLetters(a: String, b: String): Int {
        val stem = a.commonPrefixWith(b).length
        val areForms = stem >= MIN_STEM &&
            minOf(a.length, b.length) >= MIN_WORD &&
            a.drop(stem) in language.endings &&
            b.drop(stem) in language.endings
        return if (a == b || areForms) stem else 0
    }

    private fun String.split(): List<String> = WORD.findAll(bare()).map { it.value }.toList()
}
