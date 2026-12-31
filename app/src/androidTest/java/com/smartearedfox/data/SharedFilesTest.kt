package com.smartearedfox.data

import android.content.Context
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.domain.model.MarkdownFile
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedFilesTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = File(context.cacheDir, "shared")

    @Before
    @After
    fun clean() {
        folder.deleteRecursively()
    }

    @Test
    fun otherAppsGetTheFileWithItsName() = runTest {
        val address = checkNotNull(files(START).write(MarkdownFile("Врач и анализы.md", "текст")))
        val text = context.contentResolver.openInputStream(address.toUri())?.use { it.reader().readText() }
        assertEquals("текст", text)
        assertEquals("Врач и анализы.md", address.toUri().lastPathSegment)
    }

    @Test
    fun oldCopiesAreErased() = runTest {
        files(START).write(MarkdownFile("old.md", ""))
        files(START + Duration.ofMinutes(50)).write(MarkdownFile("recent.md", ""))
        files(START + Duration.ofMinutes(70)).write(MarkdownFile("new.md", ""))
        assertEquals(setOf("recent.md", "new.md"), folder.walk().filter(File::isFile).map(File::getName).toSet())
    }

    private fun files(now: Instant) = SharedFiles(context, Clock.fixed(now, ZoneOffset.UTC))

    private companion object {
        val START: Instant = Instant.parse("2027-01-01T00:00:00Z")
    }
}
