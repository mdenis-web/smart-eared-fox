package com.smartearedfox.domain.model

import java.time.Instant

/** What was found in a Markdown file. Nothing is saved yet. */
data class ImportedFile(val title: String, val notes: List<ImportedNote>)

/** The dates are null if the file does not tell them. */
data class ImportedNote(
    val title: String,
    val body: String,
    val speechLang: String? = null,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
)
