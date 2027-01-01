package com.smartearedfox.parser

/** Turns recognized speech into a note. */
interface NoteParser {
    /** [pages] are the names of the pages. Without [isCleaning] only the command is taken out. */
    fun parse(text: String, pages: List<String>, isCleaning: Boolean = true): ParsedNote
}

data class ParsedNote(
    val text: String,
    /** The index of the page that the user has named, or null. */
    val page: Int?,
    val removed: Removed,
)

/** What is missing in the text, to show it and to offer the original back. */
data class Removed(val fillers: List<String> = emptyList(), val repeats: Int = 0, val command: String? = null) {
    val isEmpty: Boolean get() = this == Removed()
}

class RuleParser(private val language: LanguagePack) : NoteParser {
    override fun parse(text: String, pages: List<String>, isCleaning: Boolean): ParsedNote {
        val spoken = text.split(Regex("""\s+""")).filter(String::isNotEmpty)
        val cleaned = if (isCleaning) Cleaning(language).clean(spoken) else Cleaned(spoken, emptyList(), 0)
        val command = PageCommand(language, pages).find(cleaned.words)
        val words = cleaned.words.drop(command.length).dropWhile { it.bare().isEmpty() }
        val result = words.joinToString(" ")
        val taken = cleaned.words.take(command.length).joinToString(" ").trimEnd { !it.isLetterOrDigit() }
        return ParsedNote(
            text = if (command.length > 0) result.capitalized() else result,
            page = command.page,
            removed = Removed(cleaned.fillers, cleaned.repeats, taken.ifEmpty { null }),
        )
    }
}

/** The word without punctuation around it, ready to be compared. */
internal fun String.bare(): String = trim { !it.isLetterOrDigit() }.lowercase().replace('ё', 'е')

internal fun String.capitalized(): String = replaceFirstChar(Char::uppercaseChar)
