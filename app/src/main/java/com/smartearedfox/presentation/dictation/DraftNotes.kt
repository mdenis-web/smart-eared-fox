package com.smartearedfox.presentation.dictation

import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import com.smartearedfox.domain.repository.VoiceSettingsRepository
import com.smartearedfox.parser.Languages
import com.smartearedfox.parser.ParsedNote
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** The way of a draft: to the check, and then to a note or to the trash. */
class DraftNotes @Inject constructor(
    private val drafts: VoiceDraftRepository,
    private val pageRepository: PageRepository,
    private val trash: TrashRepository,
    private val settings: VoiceSettingsRepository,
) {
    /** The text is cleaned only once: later it is what the user has made of it. */
    suspend fun open(draft: VoiceDraft): OpenedDraft {
        val pages = pageRepository.pages.first()
        val page = draft.pageId?.takeIf { id -> pages.any { it.id == id } } ?: pages.firstOrNull()?.id
        if (draft.body != null) return OpenedDraft(draft, page, draft.body)
        val note = parse(draft.text, draft.speechLang, pages)
        return OpenedDraft(draft, note.page?.let { pages[it].id } ?: page, note.text, note.removed)
    }

    fun parse(text: String, language: String, pages: List<Page> = emptyList()): ParsedNote =
        Languages.parser(language).parse(text, pages.map(Page::title), settings.settings.value.isCleaning)

    /** [firstPageTitle] is for a notebook without pages. */
    suspend fun confirm(draft: VoiceDraft, firstPageTitle: String): Note? {
        drafts.save(draft)
        val pages = pageRepository.pages.first()
        val page = pages.find { it.id == draft.pageId }
            ?: pages.firstOrNull()
            ?: pageRepository.add(firstPageTitle, PageColor.ORANGE)
        return drafts.confirm(draft.id, page.id, draft.title, (draft.body ?: draft.text).trim())
    }

    /** Through the trash, so that the words can be returned after a restart too. */
    suspend fun delete(draft: VoiceDraft, firstPageTitle: String) {
        confirm(draft, firstPageTitle)?.let { trash.deleteNote(it.id) }
    }
}
