package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.BackupPage
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.BackupFile
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** Raise it only if older versions of the app would read the new files wrongly. */
private const val FORMAT = 1
private const val NOTEBOOK = "notebook.json"
private const val MARKDOWN = ".md"
private val PRETTY = Json { prettyPrint = true }

/** A folder for every page with a file for every note. The list of pages comes last: without it a copy is cut off. */
fun Backup.toFiles(savedAt: Instant): List<MarkdownFile> {
    val folders = uniqueNames(pages.map { safeName(it.page.title) })
    val notes = pages.zip(folders).flatMap { (page, folder) ->
        val names = uniqueNames(page.notes.map { safeName(it.title.ifBlank { it.body.lineSequence().first() }) })
        page.notes.zip(names) { note, name -> MarkdownFile("$folder/$name$MARKDOWN", note.toBackupText()) }
    }
    return notes + MarkdownFile(NOTEBOOK, toJson(folders, savedAt))
}

/** Unlike a shared file, it has the transcript and keeps every character of the text. */
private fun Note.toBackupText() = listOfNotNull(
    "id" to id,
    "title" to title.quoted(),
    "created" to "$createdAt",
    "updated" to "$updatedAt",
    speechLang?.let { "lang" to it },
    transcript?.let { "transcript" to it.quoted() },
).toFrontMatter() + body + "\n"

private fun Backup.toJson(folders: List<String>, savedAt: Instant): String {
    val json = buildJsonObject {
        put("format", FORMAT)
        put("saved", "$savedAt")
        title?.let { put("title", it) }
        putJsonArray("pages") {
            pages.zip(folders).forEach { (content, folder) ->
                addJsonObject {
                    put("folder", folder)
                    put("id", content.page.id)
                    put("title", content.page.title)
                    put("color", content.page.color.name)
                    put("pinned", content.page.isPinned)
                    put("created", "${content.page.createdAt}")
                    put("updated", "${content.page.updatedAt}")
                }
            }
        }
    }
    return PRETTY.encodeToString(JsonObject.serializer(), json)
}

/** The other names get numbers. Windows does not tell capital letters from small ones. */
private fun uniqueNames(names: List<String>): List<String> {
    val used = mutableSetOf<String>()
    return names.map { name ->
        generateSequence(1) { it + 1 }
            .map { if (it == 1) name else "$name $it" }
            .first { used.add(it.lowercase()) }
    }
}

/** The files may come in any order. Files and folders added by hand are read as well. */
fun List<MarkdownFile>.toBackup(): BackupFile {
    val json = find { it.name == NOTEBOOK }?.content?.toJsonObject()
    val format = (json?.get("format") as? JsonPrimitive)?.intOrNull
    return when {
        isEmpty() -> BackupFile.NotBackup
        json == null || format == null -> BackupFile.Damaged(NOTEBOOK)
        format > FORMAT -> BackupFile.NewerVersion
        else -> BackupFile.Ready(BackupReader(json, this).read())
    }
}

private fun String.toJsonObject(): JsonObject? = try {
    Json.parseToJsonElement(this) as? JsonObject
} catch (_: IllegalArgumentException) {
    null
}

private class BackupReader(private val json: JsonObject, files: List<MarkdownFile>) {
    /** The same at every reading, so a file without a date does not look newer than the restored note. */
    private val savedAt = json.date("saved") ?: Instant.EPOCH
    private val usedIds = mutableSetOf<String>()
    private val notes = files
        .filter { file -> file.name.endsWith(MARKDOWN, ignoreCase = true) && !file.isHidden() }
        .groupBy { it.name.substringBeforeLast('/', "") }

    fun read(): Backup {
        val listed = (json["pages"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .associateBy { it.text("folder").orEmpty() }
        val folders = listed.keys + (notes.keys - listed.keys)
        val pages = folders.map { folder ->
            val page = page(folder, listed[folder] ?: JsonObject(emptyMap()))
            BackupPage(page, notes[folder].orEmpty().map { note(it, page) })
        }
        return Backup(json.text("title"), pages)
    }

    private fun page(folder: String, json: JsonObject): Page {
        val createdAt = json.date("created") ?: savedAt
        return Page(
            id = uniqueId(json.text("id"), "$folder/"),
            title = json.text("title") ?: folder.substringAfterLast('/').ifEmpty { NOTEBOOK.substringBefore('.') },
            color = PageColor.entries.find { it.name == json.text("color") } ?: PageColor.ORANGE,
            isPinned = (json["pinned"] as? JsonPrimitive)?.booleanOrNull ?: false,
            createdAt = createdAt,
            updatedAt = json.date("updated") ?: createdAt,
        )
    }

    private fun note(file: MarkdownFile, page: Page): Note {
        val parts = file.content.toMarkdownParts()
        val keys = parts.keys
        val createdAt = keys["created"]?.toInstant() ?: savedAt
        return Note(
            id = uniqueId(keys["id"], file.name),
            pageId = page.id,
            title = keys["title"].orEmpty().replace('\n', ' '),
            body = (if (keys.isEmpty()) parts.body else parts.body.removePrefix("\n")).removeSuffix("\n"),
            transcript = keys["transcript"],
            speechLang = keys["lang"]?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = keys["updated"]?.toInstant() ?: createdAt,
        )
    }

    /** A file without an id, or copied by hand, gets one from its [name]: the same at every restoring. */
    private fun uniqueId(id: String?, name: String): String =
        id?.takeIf { it.isNotBlank() && usedIds.add(it) } ?: "${UUID.nameUUIDFromBytes(name.toByteArray())}"

    private fun MarkdownFile.isHidden() = name.split('/').any { it.startsWith('.') || it == "__MACOSX" }
}

private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.date(key: String) = text(key)?.toInstant()
