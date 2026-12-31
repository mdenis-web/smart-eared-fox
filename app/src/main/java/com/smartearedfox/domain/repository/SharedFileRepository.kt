package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.MarkdownFile

interface SharedFileRepository {
    /** Returns the address for other apps, or null if the file could not be written. */
    suspend fun write(file: MarkdownFile): String?
}
