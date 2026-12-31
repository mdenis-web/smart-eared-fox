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
        drafts.map { VoiceDraft(it.id, it.pageId, it.text, it.speechLang, Instant.ofEpochMilli(it.startedAtMs)) }
    }

    override suspend fun save(draft: VoiceDraft) = dao.save(
        VoiceDraftEntity(draft.id, draft.pageId, draft.text, draft.speechLang, draft.startedAt.toEpochMilli()),
    )

    override suspend fun confirm(draftId: String, pageId: String, title: String, body: String): Note? {
        val now = clock.millis()
        val note = dao.confirm(draftId) { draft ->
            NoteEntity(newId(), pageId, title, body, draft.text, draft.speechLang, now, now, null)
        }
        return note?.toNote()
    }

    override suspend fun delete(draftId: String) = dao.delete(draftId)
}
