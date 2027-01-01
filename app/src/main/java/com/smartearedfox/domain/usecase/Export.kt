package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page

private const val MAX_NAME_LENGTH = 60

/** Between the notes in a file of a page. */
internal val NOTE_DIVIDER = listOf("", "", "---", "", "").joinToString("\n")

/** The key with the number of notes. Only files of pages have it. */
internal const val PAGE_NOTES = "notes"
private const val DEFAULT_NAME = "note"
private val NOT_FOR_NAMES = Regex("""[\\/:*?"<>|\p{Cntrl}]+""")

/** For messages and the clipboard: the title and the Markdown as it is written. */
fun Note.toPlainText(): String = listOf(title, body.trim()).filter(String::isNotBlank).joinToString("\n\n")

/** The notes are in the same order as on the page. */
fun Page.toPlainText(notes: List<Note>): String = (listOf(title) + notes.map(Note::toPlainText)).joinToString("\n\n")

/**
 * The transcript is left out: it has the words that the user has removed, and this file is for other people.
 * [words] name the file if the note has no title.
 */
fun Note.toFile(words: String): MarkdownFile {
    val header = listOfNotNull(
        "id" to id,
        "title" to title.quoted(),
        "created" to "$createdAt",
        "updated" to "$updatedAt",
        speechLang?.let { "lang" to it },
    )
    return MarkdownFile(fileName(title.ifBlank { words }), header.toFrontMatter() + body.trimEnd() + "\n")
}

/** All notes in one file. */
fun Page.toFile(notes: List<Note>): MarkdownFile {
    val header = listOf(
        "title" to title.quoted(),
        "created" to "$createdAt",
        "updated" to "$updatedAt",
        PAGE_NOTES to "${notes.size}",
    )
    val content = notes.joinToString(NOTE_DIVIDER) { note ->
        val heading = note.title.takeIf(String::isNotBlank)?.let { "## $it" }
        listOfNotNull(heading, note.body.trim()).filter(String::isNotBlank).joinToString("\n\n")
    }
    return MarkdownFile(fileName(title), header.toFrontMatter() + content + "\n")
}

private fun List<Pair<String, String>>.toFrontMatter() =
    (listOf("---") + map { (key, value) -> "$key: $value" } + listOf("---", "", "")).joinToString("\n")

private fun String.quoted() = buildString {
    append('"')
    this@quoted.forEach { char ->
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char == '\n' -> append("\\n")
            char.isISOControl() -> append(' ')
            else -> append(char)
        }
    }
    append('"')
}

/** Works on every system. A leading dot would hide the file. */
private fun fileName(title: String): String {
    val name = title.replace(NOT_FOR_NAMES, " ").replace(Regex("""\s+"""), " ").trim(' ', '.')
    val short = name.take(MAX_NAME_LENGTH).dropLastWhile { it.isHighSurrogate() || it == ' ' || it == '.' }
    return short.ifEmpty { DEFAULT_NAME } + ".md"
}
