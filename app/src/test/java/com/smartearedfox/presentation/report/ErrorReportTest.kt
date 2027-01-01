package com.smartearedfox.presentation.report

import com.smartearedfox.domain.repository.CrashRecord
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorReportTest {
    @Test
    fun `a crash has its version and place`() {
        val time = Instant.parse("2026-12-24T09:08:07Z")
        val crashes = listOf(
            CrashRecord(time, "1.0 (7)", "ANR", "    at a.b"),
            CrashRecord(time, "1.0 (7)", "NATIVE_CRASH", ""),
        )
        assertEquals(
            listOf(
                "2026-12-24 09:08:07 UTC 1.0 (7) ANR",
                "    at a.b",
                "",
                "2026-12-24 09:08:07 UTC 1.0 (7) NATIVE_CRASH",
            ),
            crashes.toReportText().lines(),
        )
    }
}
