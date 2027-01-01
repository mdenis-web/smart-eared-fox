package com.smartearedfox.presentation.report

import com.smartearedfox.domain.repository.CrashLogRepository
import com.smartearedfox.domain.repository.CrashRecord
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val crashLog = object : CrashLogRepository {
        private var crashes = listOf(CrashRecord(Instant.EPOCH, "1.0 (1)", "ANR", ""))
        private var isNew = true

        override suspend fun takeNew(): Boolean = isNew.also { isNew = false }

        override suspend fun getAll(): List<CrashRecord> = crashes

        override suspend fun clear() {
            crashes = emptyList()
        }
    }
    private val viewModel by lazy { ReportViewModel(crashLog) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `a report is offered once after a crash`() {
        viewModel.checkCrashes()
        assertTrue(viewModel.isOffered.value)

        viewModel.onOfferClose()
        viewModel.checkCrashes()
        assertFalse(viewModel.isOffered.value)
    }

    @Test
    fun `records from a written report do not get into the next one`() = runTest {
        assertEquals(1, viewModel.lastCrashes().size)
        viewModel.onReportTaken()
        assertEquals(0, viewModel.lastCrashes().size)
    }
}
