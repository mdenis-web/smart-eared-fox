package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.repository.BackupFileRepository
import com.smartearedfox.domain.repository.BackupRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private val PERIOD = Duration.ofDays(30)

/** Asks for a copy not more often than once in 30 days, and only if it would have something new. */
class BackupReminder @Inject constructor(
    notebook: BackupRepository,
    private val files: BackupFileRepository,
    private val clock: Clock,
) {
    val isDue: Flow<Boolean> =
        combine(notebook.lastChangeAt, files.lastSavedAt, files.lastRemindedAt) { changedAt, savedAt, remindedAt ->
            isBackupDue(clock.instant(), changedAt, savedAt, remindedAt)
        }

    fun onLater() = files.setReminded(clock.instant())
}

/** [remindedAt] is the first start of the app if there was no reminder yet. */
internal fun isBackupDue(now: Instant, changedAt: Instant?, savedAt: Instant?, remindedAt: Instant): Boolean {
    val hasNews = changedAt != null && (savedAt == null || changedAt > savedAt)
    return hasNews && listOfNotNull(savedAt, remindedAt).all { now >= it + PERIOD }
}
