package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.PageColor

interface ImportRepository {
    /** Adds all notes or nothing, the first one on top. Returns their ids. */
    suspend fun add(pageId: String, notes: List<ImportedNote>): List<String>

    /** Adds a page with the notes, or nothing. Returns the id of the page. */
    suspend fun addPage(title: String, color: PageColor, notes: List<ImportedNote>): String
}
