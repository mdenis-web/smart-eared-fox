package com.smartearedfox.presentation.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.repository.CrashLogRepository
import com.smartearedfox.domain.repository.CrashRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ReportViewModel @Inject constructor(private val crashLog: CrashLogRepository) : ViewModel() {
    private val mutableIsOffered = MutableStateFlow(false)

    /** The app crashed the last time, and the user has not been asked about it. */
    val isOffered: StateFlow<Boolean> = mutableIsOffered.asStateFlow()

    fun checkCrashes() {
        viewModelScope.launch { if (crashLog.takeNew()) mutableIsOffered.value = true }
    }

    fun onOfferClose() {
        mutableIsOffered.value = false
    }

    suspend fun lastCrashes(): List<CrashRecord> = crashLog.getAll()

    /** The records are in the letter now, and the next one must not repeat them. */
    fun onReportTaken() {
        viewModelScope.launch { crashLog.clear() }
    }
}
