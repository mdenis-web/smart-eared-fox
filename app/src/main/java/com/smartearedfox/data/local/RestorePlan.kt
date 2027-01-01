package com.smartearedfox.data.local

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.BackupPage
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.RestoredCount

/** What a copy changes in the database. Notes of the phone that are not in the copy stay as they are. */
class RestorePlan(
    val pages: List<PageEntity>,
    val notes: List<NoteEntity>,
    val count: RestoredCount,
    /** The empty page of a new notebook: the copy brings its own pages. */
    val extraPageId: String?,
)

internal fun Backup.toPlan(oldPages: List<PageEntity>, oldNotes: List<NoteEntity>): RestorePlan {
    val pagesById = oldPages.associateBy(PageEntity::id)
    val notesById = oldNotes.associateBy(NoteEntity::id)
    val firstPosition = (oldPages.maxOfOrNull(PageEntity::position) ?: -1) + 1
    var added = 0
    val notes = pages.flatMap(BackupPage::notes).mapNotNull { note ->
        val old = notesById[note.id]
        val isVisible = old != null && old.deletedAtMs == null && pagesById[old.pageId]?.deletedAtMs == null
        if (!isVisible) added++
        note.merged(old, isVisible)
    }
    val first = oldPages.singleOrNull()
    val isNew = first != null && oldNotes.isEmpty() && first.createdAtMs == first.updatedAtMs
    return RestorePlan(
        pages = pages.mapIndexed { index, (page) -> page.merged(pagesById[page.id], firstPosition + index) },
        // Of two notes with the same time the one that was saved later is shown first.
        notes = notes.asReversed(),
        count = RestoredCount(added, updated = notes.size - added),
        extraPageId = first?.id?.takeIf { id -> isNew && pages.isNotEmpty() && pages.none { it.page.id == id } },
    )
}

private fun Page.merged(old: PageEntity?, position: Int): PageEntity {
    val page = toEntity(position)
    return when {
        old == null -> page
        page.updatedAtMs > old.updatedAtMs -> page.copy(position = old.position)
        else -> old.copy(deletedAtMs = null)
    }
}

/** Null if the note of the phone stays as it is. */
private fun Note.merged(old: NoteEntity?, isVisible: Boolean): NoteEntity? {
    val note = toEntity()
    return when {
        old == null || note.updatedAtMs > old.updatedAtMs -> note
        isVisible -> null
        else -> old.copy(pageId = pageId, deletedAtMs = null)
    }
}

private fun Page.toEntity(position: Int) =
    PageEntity(id, title, color.name, position, isPinned, createdAt.toEpochMilli(), updatedAt.toEpochMilli(), null)

private fun Note.toEntity() = NoteEntity(
    id = id,
    pageId = pageId,
    title = title,
    body = body,
    transcript = transcript,
    speechLang = speechLang,
    createdAtMs = createdAt.toEpochMilli(),
    updatedAtMs = updatedAt.toEpochMilli(),
    deletedAtMs = null,
)
