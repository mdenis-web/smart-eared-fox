package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.MarkdownFile

interface PickedFileRepository {
    /** [address] comes from the file picker of the system. */
    suspend fun read(address: String): PickedFile
}

sealed interface PickedFile {
    data class Text(val file: MarkdownFile) : PickedFile

    data object TooLarge : PickedFile

    data object NotText : PickedFile

    data object Unreadable : PickedFile
}
