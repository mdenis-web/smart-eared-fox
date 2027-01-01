package com.smartearedfox.presentation.report

import android.content.res.Resources
import android.os.Build
import com.smartearedfox.BuildConfig
import com.smartearedfox.R
import com.smartearedfox.domain.repository.CrashRecord
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC)

/** The text of the letter. It has nothing from the notes and nothing that tells who the user is. */
internal fun Resources.errorReport(crashes: List<CrashRecord>): String = getString(
    R.string.report_body,
    "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    "${Build.MANUFACTURER} ${Build.MODEL}",
    "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    crashes.toReportText().ifEmpty { getString(R.string.report_no_crashes) },
)

internal fun List<CrashRecord>.toReportText(): String = joinToString("\n\n") { crash ->
    listOf("${TIME.format(crash.time)} ${crash.appVersion} ${crash.type}", crash.place)
        .filter(String::isNotEmpty)
        .joinToString("\n")
}
