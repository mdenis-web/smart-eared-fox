package com.smartearedfox.domain.model

/**
 * A copy of the notebook without the trash and unconfirmed drafts.
 *
 * @property title null if the user has not changed it.
 */
data class Backup(val title: String?, val pages: List<BackupPage>) {
    val noteCount get() = pages.sumOf { it.notes.size }
}

data class BackupPage(val page: Page, val notes: List<Note>)

/** How many notes a copy brings. */
data class RestoredCount(val added: Int, val updated: Int)
