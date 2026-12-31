package com.smartearedfox.presentation.pages

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.smartearedfox.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

internal enum class NoteDay { TODAY, YESTERDAY, THIS_YEAR, OTHER_YEAR }

internal fun noteDay(date: LocalDate, today: LocalDate): NoteDay = when {
    date == today -> NoteDay.TODAY
    date == today.minusDays(1) -> NoteDay.YESTERDAY
    date.year == today.year -> NoteDay.THIS_YEAR
    else -> NoteDay.OTHER_YEAR
}

/** Short and in the language of the app. The clock is 12 or 24 hours long, as in the phone settings. */
@Composable
internal fun noteDate(instant: Instant, today: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    val time = DateFormat.getTimeFormat(LocalContext.current).format(Date.from(instant))
    fun format(skeleton: String) =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)
    return when (noteDay(date, today)) {
        NoteDay.TODAY -> stringResource(R.string.date_today, time)
        NoteDay.YESTERDAY -> stringResource(R.string.date_yesterday, time)
        NoteDay.THIS_YEAR -> stringResource(R.string.date_other, format("dMMM"), time)
        NoteDay.OTHER_YEAR -> stringResource(R.string.date_other, format("dMMMy"), time)
    }
}
