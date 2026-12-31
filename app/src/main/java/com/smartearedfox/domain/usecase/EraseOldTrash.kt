package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.repository.TrashRepository
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

/** Deleted pages and notes can be returned during this time. */
const val TRASH_DAYS = 30

/** Runs at every start of the app. */
class EraseOldTrash @Inject constructor(private val trash: TrashRepository, private val clock: Clock) {
    suspend operator fun invoke() = trash.erase(clock.instant() - Duration.ofDays(TRASH_DAYS.toLong()))
}
