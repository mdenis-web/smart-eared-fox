package com.smartearedfox.data.local

import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.VoiceDraftRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomVoiceDraftRepository @Inject constructor(private val dao: VoiceDraftDao, private val clock: Clock) :
    VoiceDraftRepository {
    override val drafts: Flow<List<VoiceDraft>> = dao.observe().map { drafts ->
        drafts.map {
            val startedAt = Instant.ofEpochMilli(it.startedAtMs)
            VoiceDraft(it.id, it.pageId, it.text, it.speechLang, startedAt, it.title, it.body)
        }
    }

    override suspend fun save(draft: VoiceDraft) = dao.save(
        VoiceDraftEntity(
            id = draft.id,
            pageId = draft.pageId,
            text = draft.text,
            speechLang = draft.speechLang,
            startedAtMs = draft.startedAt.toEpochMilli(),
            title = draft.title,
            body = draft.body,
        ),
    )

    override suspend fun confirm(draftId: String, pageId: String, title: String, body: String): Note? {
        val now = clock.millis()
        val note = dao.confirm(draftId) { draft ->
            NoteEntity(newId(), pageId, title, body, draft.text, draft.speechLang, now, now, null)
        }
        return note?.toNote()
    }

    override suspend fun addToNote(draftId: String, noteId: String) = dao.addToNote(draftId, noteId)

    override suspend fun delete(draftId: String) = dao.delete(draftId)
}
