package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.model.VoiceDraft
import java.time.Instant
import kotlinx.coroutines.flow.Flow

interface PageRepository {
    /** Pinned pages come first, then the order chosen by the user. */
    val pages: Flow<List<Page>>

    suspend fun add(title: String, color: PageColor): Page

    /** Does nothing if there is a page already, also a deleted one. */
    suspend fun addFirst(title: String, color: PageColor)
    suspend fun edit(id: String, title: String, color: PageColor)
    suspend fun setPinned(id: String, isPinned: Boolean)

    /** Pages that are not in [ids] keep their places after the listed ones. */
    suspend fun reorder(ids: List<String>)
}

interface NoteRepository {
    /** New notes come first. Notes of a deleted page are not shown. */
    fun notes(pageId: String): Flow<List<Note>>

    suspend fun find(id: String): Note?
    suspend fun add(pageId: String, title: String, body: String): Note

    /** Does not change the transcript. */
    suspend fun edit(id: String, title: String, body: String)

    /** Marks the checkbox at [offset] of the body. Does nothing if it is not there any more. */
    suspend fun check(id: String, offset: Int, isChecked: Boolean)
    suspend fun move(id: String, toPageId: String)
}

/** Deleting only moves pages and notes here; [erase] removes them for good. */
interface TrashRepository {
    val trash: Flow<Trash>

    /** The notes of the page go with it. */
    suspend fun deletePage(id: String)
    suspend fun restorePage(id: String)
    suspend fun deleteNote(id: String)

    /** The page of the note may be deleted too, so the caller chooses where the note returns. */
    suspend fun restoreNote(id: String, toPageId: String)

    /** Erases everything deleted before [before]. */
    suspend fun erase(before: Instant)
}

/** Dictated text that waits for confirmation. */
interface VoiceDraftRepository {
    /** The latest one comes first. */
    val drafts: Flow<List<VoiceDraft>>

    /** Adds the draft or replaces its text. */
    suspend fun save(draft: VoiceDraft)

    /** Creates a note from the draft and removes the draft: both or nothing. Returns null if there is no such draft. */
    suspend fun confirm(draftId: String, pageId: String, title: String, body: String): Note?

    /** Moves the draft to the transcript of a note, whose text already has these words: both or nothing. */
    suspend fun addToNote(draftId: String, noteId: String)
    suspend fun delete(draftId: String)
}
