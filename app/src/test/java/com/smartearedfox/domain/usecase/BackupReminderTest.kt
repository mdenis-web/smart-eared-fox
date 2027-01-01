package com.smartearedfox.domain.usecase

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupReminderTest {
    private val now = Instant.parse("2027-03-01T00:00:00Z")

    private fun daysAgo(days: Long) = now - Duration.ofDays(days)

    @Test
    fun `a month of use without a copy is a reason`() {
        assertTrue(isBackupDue(now, changedAt = daysAgo(1), savedAt = null, remindedAt = daysAgo(30)))
        assertFalse(isBackupDue(now, changedAt = daysAgo(1), savedAt = null, remindedAt = daysAgo(29)))
    }

    @Test
    fun `nothing new is not a reason`() {
        assertFalse(isBackupDue(now, changedAt = null, savedAt = null, remindedAt = daysAgo(90)))
        assertFalse(isBackupDue(now, changedAt = daysAgo(50), savedAt = daysAgo(40), remindedAt = daysAgo(90)))
    }

    @Test
    fun `a month passes after the last copy and after the last reminder`() {
        assertTrue(isBackupDue(now, changedAt = daysAgo(1), savedAt = daysAgo(31), remindedAt = daysAgo(90)))
        assertFalse(isBackupDue(now, changedAt = daysAgo(1), savedAt = daysAgo(5), remindedAt = daysAgo(90)))
        assertFalse(isBackupDue(now, changedAt = daysAgo(1), savedAt = daysAgo(90), remindedAt = daysAgo(5)))
    }
}
