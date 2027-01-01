package com.smartearedfox.data

import com.smartearedfox.domain.model.MarkdownFile
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A small ZIP can unpack into gigabytes. The text of a whole life takes less than this. */
private const val MAX_TOTAL_BYTES = 64_000_000
private val TEXTS = listOf(".md", ".json")

internal sealed interface ZipContent {
    data class Files(val files: List<MarkdownFile>) : ZipContent

    data class Damaged(val name: String) : ZipContent

    data object NotZip : ZipContent
}

internal fun List<MarkdownFile>.writeZip(output: OutputStream) = ZipOutputStream(output.buffered()).use { zip ->
    forEach { file ->
        zip.putNextEntry(ZipEntry(file.name))
        zip.write(file.content.toByteArray())
        zip.closeEntry()
    }
}

/** Reads everything before anything is changed. Other files, such as pictures, are left out. */
internal fun InputStream.readZip(): ZipContent {
    var name = ""
    return try {
        val files = zipTexts(onFile = { name = it }).toList()
        if (name.isEmpty()) ZipContent.NotZip else ZipContent.Files(files)
    } catch (_: IOException) {
        if (name.isEmpty()) ZipContent.NotZip else ZipContent.Damaged(name)
    } catch (_: IllegalArgumentException) {
        // The name of the next file is not in UTF-8.
        ZipContent.Damaged(name)
    }
}

/** [onFile] gets the name of every file before it is read. */
private fun InputStream.zipTexts(onFile: (String) -> Unit): Sequence<MarkdownFile> = sequence {
    val zip = ZipInputStream(buffered())
    var left = MAX_TOTAL_BYTES
    while (true) {
        val name = zip.nextEntry?.name ?: break
        onFile(name)
        val bytes = zip.readAtMost(left + 1)
        left -= bytes.size
        if (left < 0) throw ZipException("Too large")
        // Pictures are not texts, and this is not an error.
        val isText = TEXTS.any { name.endsWith(it, ignoreCase = true) }
        if (isText) yield(MarkdownFile(name, bytes.toText() ?: throw ZipException("Not a text")))
    }
}
