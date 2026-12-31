package com.smartearedfox.domain.repository

import kotlinx.coroutines.flow.StateFlow

interface NotebookTitleRepository {
    /** Null until the user changes it: the default title follows the language of the app. */
    val title: StateFlow<String?>

    fun setTitle(title: String?)
}
