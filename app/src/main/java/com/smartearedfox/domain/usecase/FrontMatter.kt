package com.smartearedfox.domain.usecase

import java.time.DateTimeException
import java.time.Instant

private val FRONT_MATTER = Regex("""\A---[ \t]*\n(.*?\n)?---[ \t]*(\n|\z)""", RegexOption.DOT_MATCHES_ALL)
private val KEY_AND_VALUE = Regex("""^([A-Za-z][\w-]*):(?:[ \t]+(.*))?$""", RegexOption.DOT_MATCHES_ALL)
private val ESCAPED = Regex("""\\(.)""", RegexOption.DOT_MATCHES_ALL)

/** A Markdown file: the values of its front matter and the text after it. */
internal class MarkdownParts(val keys: Map<String, String>, val body: String)

internal fun String.toMarkdownParts(): MarkdownParts {
    val text = removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
    val header = FRONT_MATTER.find(text)
    val keys = header?.groupValues?.get(1).orEmpty().toKeys()
    // Lines between two dividers are not always front matter.
    val body = if (header == null || keys.isEmpty()) text else text.substring(header.range.last + 1)
    return MarkdownParts(keys, body)
}

internal fun List<Pair<String, String>>.toFrontMatter() =
    (listOf("---") + map { (key, value) -> "$key: $value" } + listOf("---", "", "")).joinToString("\n")

/** One line for any text. */
internal fun String.quoted() = buildString {
    append('"')
    this@quoted.forEach { char ->
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char == '\n' -> append("\\n")
            char == '\t' -> append("\\t")
            char.isISOControl() -> append(' ')
            else -> append(char)
        }
    }
    append('"')
}

internal fun String.toInstant(): Instant? = try {
    Instant.parse(this)
} catch (_: DateTimeException) {
    null
}

private fun String.toKeys(): Map<String, String> = lines().mapNotNull { line ->
    KEY_AND_VALUE.matchEntire(line.trimEnd())?.let { it.groupValues[1] to it.groupValues[2].trim().unquoted() }
}.toMap()

private fun String.unquoted(): String {
    val quote = firstOrNull().takeIf { length > 1 && it == last() }
    return when (quote) {
        '"' -> substring(1, lastIndex).replace(ESCAPED) { escaped ->
            when (val char = escaped.groupValues[1]) {
                "n" -> "\n"
                "t" -> "\t"
                else -> char
            }
        }

        '\'' -> substring(1, lastIndex).replace("''", "'")

        else -> this
    }
}
