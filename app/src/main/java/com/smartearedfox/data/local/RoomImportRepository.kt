package com.smartearedfox.data.local

import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.ImportRepository
import java.time.Clock
import javax.inject.Inject

class RoomImportRepository @Inject constructor(private val dao: ImportDao, private val clock: Clock) :
    ImportRepository {
    override suspend fun add(pageId: String, notes: List<ImportedNote>): List<String> {
        val entities = notes.toEntities(pageId)
        dao.insertNotes(entities.asReversed())
        return entities.map(NoteEntity::id)
    }

    override suspend fun addPage(title: String, color: PageColor, notes: List<ImportedNote>): String {
        val now = clock.millis()
        val page = PageEntity(newId(), title, color.name, 0, false, now, now, null)
        dao.insertWithPage(page, notes.toEntities(page.id).asReversed())
        return page.id
    }

    /** A file is always a copy, so its notes get new ids and never replace others. */
    private fun List<ImportedNote>.toEntities(pageId: String): List<NoteEntity> {
        val now = clock.millis()
        return map { note ->
            val created = note.createdAt?.toEpochMilli() ?: now
            val updated = note.updatedAt?.toEpochMilli() ?: created
            NoteEntity(newId(), pageId, note.title, note.body, null, note.speechLang, created, updated, null)
        }
    }
}
