package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.MarkdownFile
import java.time.DateTimeException
import java.time.Instant

private val EXTENSION = Regex("""\.(md|markdown|txt)$""", RegexOption.IGNORE_CASE)
private val FRONT_MATTER = Regex("""\A---[ \t]*\n(.*?\n)?---[ \t]*(\n|\z)""", RegexOption.DOT_MATCHES_ALL)
private val KEY_AND_VALUE = Regex("""^([A-Za-z][\w-]*):(?:[ \t]+(.*))?$""")
private val ESCAPED = Regex("""\\(.)""")
private val EMPTY_LINES = Regex("""\A([ \t]*\n)+""")
private val LANGUAGE = Regex("[a-z]{2,3}")

/**
 * A file of a page gives its notes back. Any other file is one note: its lines and headings may mean anything.
 * Unknown keys are ignored, and a missing value gets its default.
 */
fun MarkdownFile.toImport(): ImportedFile {
    val text = content.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
    val header = FRONT_MATTER.find(text)
    val keys = header?.groupValues?.get(1).orEmpty().toKeys()
    // Lines between two dividers are not always front matter.
    val body = if (header == null || keys.isEmpty()) text else text.substring(header.range.last + 1)
    val fileName = name.replace(EXTENSION, "").ifBlank { name }
    if (PAGE_NOTES in keys) {
        val notes = body.split(NOTE_DIVIDER).filter(String::isNotBlank).map { it.toNote("## ", otherTitle = "") }
        return ImportedFile(keys["title"].orEmpty().ifBlank { fileName }, notes)
    }
    val title = keys["title"]
    val note = if (title == null) body.toNote("# ", fileName) else ImportedNote(title, body.trimLines())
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

private fun String.toKeys(): Map<String, String> = lines().mapNotNull { line ->
    KEY_AND_VALUE.matchEntire(line.trimEnd())?.let { it.groupValues[1] to it.groupValues[2].trim().unquoted() }
}.toMap()

private fun String.unquoted(): String {
    val quote = firstOrNull().takeIf { length > 1 && it == last() }
    return when (quote) {
        // A title is always one line.
        '"' -> substring(1, lastIndex).replace(ESCAPED) { if (it.value == "\\n") " " else it.groupValues[1] }

        '\'' -> substring(1, lastIndex).replace("''", "'")

        else -> this
    }
}

private fun String.toInstant(): Instant? = try {
    Instant.parse(this)
} catch (_: DateTimeException) {
    null
}
