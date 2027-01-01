package com.smartearedfox.presentation.about

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** These parts are not Gradle dependencies, so nothing else notices that their versions are old. */
class LicensesTest {
    @Test
    fun `the list has the engine and Rust that the app is built with`() {
        val commit = find("speech/build.gradle.kts", """tinyAsrCommit = "(\w+)"""")
        assertTrue(commit.startsWith(find("config/licenses/libraries/tinyasr.json", VERSION)))
        val rust = find("speech/rust-toolchain.toml", """channel = "(.+)"""")
        assertTrue(rust == find("config/licenses/libraries/rust.json", VERSION))
    }

    private fun find(file: String, pattern: String): String =
        checkNotNull(Regex(pattern).find(File("..", file).readText())).groupValues[1]

    private companion object {
        const val VERSION = """"artifactVersion": "(.+)""""
    }
}
