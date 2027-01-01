package com.smartearedfox.domain.model

import java.time.Instant

/** Colors of page tabs. The names are saved, so do not rename them. */
enum class PageColor { AMBER, SAGE, ORANGE, LILAC, SAND }

data class Page(
    val id: String,
    val title: String,
    val color: PageColor,
    val isPinned: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** @property transcript what was recognized before cleaning, or null for a note written by hand. */
data class Note(
    val id: String,
    val pageId: String,
    val title: String,
    /** Markdown. */
    val body: String,
    val transcript: String?,
    val speechLang: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** Dictated text that is not confirmed yet. It stays until it is saved as a note or deleted by the user. */
data class VoiceDraft(
    val id: String,
    val pageId: String?,
    /** What was recognized, without cleaning. */
    val text: String,
    val speechLang: String,
    val startedAt: Instant,
    val title: String = "",
    /** The text of the future note as the user sees it, or null if nobody has seen it yet. */
    val body: String? = null,
)

/** Deleted pages come with all their notes. [notes] are those deleted one by one. */
data class Trash(val pages: List<Deleted<Page>>, val notes: List<Deleted<Note>>)

data class Deleted<T>(val item: T, val deletedAt: Instant)
