package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.MarkdownFile

private val EXTENSION = Regex("""\.(md|markdown|txt)$""", RegexOption.IGNORE_CASE)
private val EMPTY_LINES = Regex("""\A([ \t]*\n)+""")
private val LANGUAGE = Regex("[a-z]{2,3}")

/**
 * A file of a page gives its notes back. Any other file is one note: its lines and headings may mean anything.
 * Unknown keys are ignored, and a missing value gets its default.
 */
fun MarkdownFile.toImport(): ImportedFile {
    val parts = content.toMarkdownParts()
    val keys = parts.keys
    val fileName = name.replace(EXTENSION, "").ifBlank { name }
    if (PAGE_NOTES in keys) {
        val notes = parts.body.split(NOTE_DIVIDER).filter(String::isNotBlank).map { it.toNote("## ", otherTitle = "") }
        return ImportedFile(keys["title"].orEmpty().ifBlank { fileName }, notes)
    }
    val title = keys["title"]?.replace('\n', ' ')
    val note = if (title == null) parts.body.toNote("# ", fileName) else ImportedNote(title, parts.body.trimLines())
    val dated = note.copy(
        speechLang = keys["lang"]?.takeIf(LANGUAGE::matches),
        createdAt = keys["created"]?.toInstant(),
        updatedAt = keys["updated"]?.toInstant(),
    )
    return ImportedFile(note.title.ifBlank { fileName }, listOf(dated))
}

/** The heading in the first line becomes the title. */
private fun String.toNote(heading: String, otherTitle: String): ImportedNote {
    val text = trimLines()
    val line = text.substringBefore('\n')
    val title = line.removePrefix(heading).trim()
    if (!line.startsWith(heading) || title.isEmpty()) return ImportedNote(otherTitle, text)
    return ImportedNote(title, text.substringAfter('\n', "").trimLines())
}

/** Spaces at the start of the first line stay: they have a meaning in Markdown. */
private fun String.trimLines() = trimEnd().replace(EMPTY_LINES, "")
