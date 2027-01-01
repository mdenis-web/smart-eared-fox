package com.smartearedfox.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** Raise it when the terms or the privacy policy change significantly: the app then asks to accept them again. */
const val TERMS_VERSION = 1

interface TermsRepository {
    /** True if the user has accepted the current documents. */
    val isAccepted: StateFlow<Boolean>

    fun accept()
}
