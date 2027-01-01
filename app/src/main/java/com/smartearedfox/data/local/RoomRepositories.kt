package com.smartearedfox.data.local

import com.smartearedfox.domain.model.Deleted
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.model.withCheckbox
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomPageRepository @Inject constructor(private val dao: PageDao, private val clock: Clock) : PageRepository {
    override val pages: Flow<List<Page>> = dao.observe().map { pages -> pages.map(PageEntity::toPage) }

    override suspend fun add(title: String, color: PageColor): Page = newPage(title, color).also {
        dao.insertLast(it)
    }.toPage()

    override suspend fun addFirst(title: String, color: PageColor) = dao.insertFirst(newPage(title, color))

    private fun newPage(title: String, color: PageColor): PageEntity {
        val now = clock.millis()
        return PageEntity(newId(), title, color.name, 0, false, now, now, null)
    }

    override suspend fun edit(id: String, title: String, color: PageColor) =
        dao.edit(id, title, color.name, clock.millis())

    override suspend fun setPinned(id: String, isPinned: Boolean) = dao.setPinned(id, isPinned, clock.millis())

    override suspend fun reorder(ids: List<String>) = dao.reorder(ids)
}

class RoomNoteRepository @Inject constructor(private val dao: NoteDao, private val clock: Clock) : NoteRepository {
    override fun notes(pageId: String): Flow<List<Note>> =
        dao.observe(pageId).map { notes -> notes.map(NoteEntity::toNote) }

    override suspend fun find(id: String): Note? = dao.find(id)?.toNote()

    override suspend fun add(pageId: String, title: String, body: String): Note {
        val now = clock.millis()
        val note = NoteEntity(newId(), pageId, title, body, null, null, now, now, null)
        dao.insert(note)
        return note.toNote()
    }

    override suspend fun edit(id: String, title: String, body: String) = dao.edit(id, title, body, clock.millis())

    override suspend fun check(id: String, offset: Int, isChecked: Boolean) =
        dao.changeBody(id, clock.millis()) { it.withCheckbox(offset, isChecked) }

    override suspend fun move(id: String, toPageId: String) = dao.move(id, toPageId, clock.millis())
}

class RoomTrashRepository @Inject constructor(private val dao: TrashDao, private val clock: Clock) : TrashRepository {
    override val trash: Flow<Trash> = combine(dao.observePages(), dao.observeNotes()) { pages, notes ->
        Trash(
            pages = pages.map { Deleted(it.toPage(), Instant.ofEpochMilli(it.deletedAtMs ?: 0)) },
            notes = notes.map { Deleted(it.toNote(), Instant.ofEpochMilli(it.deletedAtMs ?: 0)) },
        )
    }

    override suspend fun deletePage(id: String) = dao.deletePage(id, clock.millis())

    override suspend fun restorePage(id: String) = dao.restorePage(id)

    override suspend fun deleteNote(id: String) = dao.deleteNote(id, clock.millis())

    override suspend fun restoreNote(id: String, toPageId: String) = dao.restoreNote(id, toPageId)

    override suspend fun erase(before: Instant) {
        dao.eraseNotes(before.toEpochMilli())
        dao.erasePages(before.toEpochMilli())
    }
}

internal fun newId() = UUID.randomUUID().toString()

internal fun PageEntity.toPage() = Page(
    id = id,
    title = title,
    // The name may come from a newer version of the app.
    color = PageColor.entries.find { it.name == color } ?: PageColor.ORANGE,
    isPinned = isPinned,
    createdAt = Instant.ofEpochMilli(createdAtMs),
    updatedAt = Instant.ofEpochMilli(updatedAtMs),
)

internal fun NoteEntity.toNote() = Note(
    id = id,
    pageId = pageId,
    title = title,
    body = body,
    transcript = transcript,
    speechLang = speechLang,
    createdAt = Instant.ofEpochMilli(createdAtMs),
    updatedAt = Instant.ofEpochMilli(updatedAtMs),
)
