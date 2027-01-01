package com.smartearedfox.presentation

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.smartearedfox.domain.model.AppLanguage
import com.smartearedfox.domain.model.AppTheme
import com.smartearedfox.domain.model.Deleted
import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.RestoredCount
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.model.VoiceSettings
import com.smartearedfox.presentation.about.AboutActions
import com.smartearedfox.presentation.about.AboutContent
import com.smartearedfox.presentation.about.Document
import com.smartearedfox.presentation.about.DocumentScreen
import com.smartearedfox.presentation.about.LicensesScreen
import com.smartearedfox.presentation.backup.BackupReminder
import com.smartearedfox.presentation.backup.BackupState
import com.smartearedfox.presentation.backup.RestoreDialog
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.dictation.CheckingActions
import com.smartearedfox.presentation.dictation.CheckingScreen
import com.smartearedfox.presentation.dictation.DictationScreensTest
import com.smartearedfox.presentation.dictation.DictationScreensTest.Companion.sampleDraft
import com.smartearedfox.presentation.dictation.ListeningActions
import com.smartearedfox.presentation.dictation.ListeningScreen
import com.smartearedfox.presentation.dictation.MicrophoneDenied
import com.smartearedfox.presentation.dictation.WaitingDraft
import com.smartearedfox.presentation.editor.EditorScreen
import com.smartearedfox.presentation.editor.OpenedNote
import com.smartearedfox.presentation.importing.ImportDialog
import com.smartearedfox.presentation.main.MainLayout
import com.smartearedfox.presentation.main.Tab
import com.smartearedfox.presentation.pages.NoteMenuActions
import com.smartearedfox.presentation.pages.NoteMenuContent
import com.smartearedfox.presentation.pages.PageDialog
import com.smartearedfox.presentation.pages.PagesActions
import com.smartearedfox.presentation.pages.PagesContent
import com.smartearedfox.presentation.pages.PagesContentTest.Companion.sampleNote
import com.smartearedfox.presentation.pages.PagesContentTest.Companion.samplePage
import com.smartearedfox.presentation.pages.PagesState
import com.smartearedfox.presentation.report.ConsentDialog
import com.smartearedfox.presentation.report.CrashDialog
import com.smartearedfox.presentation.report.LetterTextDialog
import com.smartearedfox.presentation.settings.AppearanceState
import com.smartearedfox.presentation.settings.SettingsActions
import com.smartearedfox.presentation.settings.SettingsContent
import com.smartearedfox.presentation.start.StartContent
import com.smartearedfox.presentation.theme.FoxTheme
import com.smartearedfox.presentation.trash.TrashContent
import com.smartearedfox.presentation.trash.TrashState
import com.smartearedfox.speech.SpeechState
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Names, sizes of touch targets and contrast, checked by the Accessibility Test Framework. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class AccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pagesLight() = check(isDark = false) { Pages(isLow = false) }

    @Test
    fun pagesDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Pages(isLow = false) }

    @Test
    fun settingsLightInLowWindow() = check(isDark = false) { Settings(isLow = true) }

    @Test
    fun settingsDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Settings(isLow = false) }

    @Test
    fun settingsDarkInLowWindowWithLargeText() = check(isDark = true, fontScale = 2f) { Settings(isLow = true) }

    @Test
    fun choiceLight() = check(isDark = false) { Choice() }

    @Test
    fun choiceDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Choice() }

    @Test
    fun pagesLightInLowWindow() = check(isDark = false) { Pages(isLow = true) }

    @Test
    fun emptyPageDark() = check(isDark = true) { Pages(isLow = false, notes = emptyList()) }

    @Test
    fun editorLight() = check(isDark = false) { Editor(isLow = false) }

    @Test
    fun editorDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Editor(isLow = false) }

    @Test
    fun editorDarkInLowWindow() = check(isDark = true) { Editor(isLow = true) }

    @Composable
    private fun Editor(isLow: Boolean) =
        EditorScreen(remember { OpenedNote("1", "Ideas", NOTES[0]) }, {}, {}, {}, isLow = isLow)

    @Test
    fun noteMenuLight() = check(isDark = false) { NoteActions() }

    @Test
    fun noteMenuDarkWithLargeText() = check(isDark = true, fontScale = 2f) { NoteActions() }

    @Composable
    private fun NoteActions() = Surface { NoteMenuContent(NOTES[0], NoteMenuActions(onMove = {})) }

    @Test
    fun listeningLight() = check(isDark = false) { Listening(isLow = false) }

    @Test
    fun listeningDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Listening(isLow = false) }

    @Test
    fun listeningDarkInLowWindow() = check(isDark = true) { Listening(isLow = true) }

    @Composable
    private fun Listening(isLow: Boolean) = ListeningScreen(
        SpeechState(ready = "Buy milk", open = "and", seconds = 555),
        "Ideas",
        "en",
        ListeningActions(),
        isLow = isLow,
    )

    @Test
    fun checkingLight() = check(isDark = false) { Checking() }

    @Test
    fun checkingDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Checking() }

    @Composable
    private fun Checking() =
        CheckingScreen(remember { sampleDraft() }, DictationScreensTest.PAGES, CheckingActions(), isLow = false)

    @Test
    fun deniedMicrophoneLight() = check(isDark = false) { MicrophoneDenied({}, {}) }

    @Test
    fun backupReminderLight() = check(isDark = false) { BackupReminder(BackupState()) }

    @Test
    fun backupReminderDarkWithLargeText() = check(isDark = true, fontScale = 2f) { BackupReminder(BackupState()) }

    @Test
    fun restoreLight() = check(isDark = false) { Restore() }

    @Test
    fun restoreDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Restore() }

    @Composable
    private fun Restore() = RestoreDialog(RestoredCount(added = 5, updated = 1), {}, {})

    @Test
    fun aboutLight() = check(isDark = false) { AboutContent(AboutActions(), {}) }

    @Test
    fun aboutDarkWithLargeText() = check(isDark = true, fontScale = 2f) { AboutContent(AboutActions(), {}) }

    @Test
    fun documentLight() = check(isDark = false) { DocumentScreen(Document.PRIVACY, {}, {}) }

    @Test
    fun documentDarkWithLargeText() = check(isDark = true, fontScale = 2f) { DocumentScreen(Document.PRIVACY, {}, {}) }

    @Test
    fun licensesLight() = check(isDark = false) { LicensesScreen({}) }

    @Test
    fun licensesDarkWithLargeText() = check(isDark = true, fontScale = 2f) { LicensesScreen({}) }

    @Test
    fun crashLight() = check(isDark = false) { CrashDialog({}, {}) }

    @Test
    fun crashDarkWithLargeText() = check(isDark = true, fontScale = 2f) { CrashDialog({}, {}) }

    @Test
    fun consentLight() = check(isDark = false) { ConsentDialog({}, {}, {}) }

    @Test
    fun consentDarkWithLargeText() = check(isDark = true, fontScale = 2f) { ConsentDialog({}, {}, {}) }

    @Test
    fun letterTextLight() = check(isDark = false) { LetterTextDialog("App: 1", {}, {}) }

    @Test
    fun letterTextDarkWithLargeText() = check(isDark = true, fontScale = 2f) { LetterTextDialog("App: 1", {}, {}) }

    @Test
    fun startLight() = check(isDark = false) { StartContent({}, {}, isLow = false) }

    @Test
    fun startDarkWithLargeText() = check(isDark = true, fontScale = 2f) { StartContent({}, {}, isLow = false) }

    @Test
    fun startInLowWindow() = check(isDark = false) { StartContent({}, {}, isLow = true) }

    @Test
    fun importLight() = check(isDark = false) { Import() }

    @Test
    fun importDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Import() }

    @Composable
    private fun Import() = ImportDialog(ImportedFile("Recipes", emptyList()), PAGES, {}, {})

    @Test
    fun waitingDraftLight() = check(isDark = false) { Surface { WaitingDraft({}) } }

    @Test
    fun waitingDraftDarkWithLargeText() = check(isDark = true, fontScale = 2f) { Surface { WaitingDraft({}) } }

    @Test
    fun trashLight() = check(isDark = false) { DeletedItems() }

    @Test
    fun trashDarkWithLargeText() = check(isDark = true, fontScale = 2f) { DeletedItems() }

    @Composable
    private fun DeletedItems() {
        val trash = Trash(PAGES.take(1).map { Deleted(it, Instant.EPOCH) }, NOTES.map { Deleted(it, Instant.EPOCH) })
        TrashContent(TrashState(trash, PAGES), {}, {}, { _, _ -> })
    }

    @Test
    fun newPageLight() = check(isDark = false) { NewPage() }

    @Test
    fun newPageDarkWithLargeText() = check(isDark = true, fontScale = 2f) { NewPage() }

    @Composable
    private fun NewPage() = PageDialog("New page", "Books", PageColor.LILAC, { _, _ -> }, {})

    @Composable
    private fun Pages(isLow: Boolean, notes: List<Note> = NOTES) =
        MainLayout(Tab.PAGES, {}, {}, isLow = isLow) { padding ->
            PagesContent(PagesState(PAGES, PAGES[1], notes), "Notebook", PagesActions(), padding, isLow = isLow)
        }

    @Composable
    private fun Settings(isLow: Boolean) = MainLayout(Tab.SETTINGS, {}, {}, isLow = isLow) { padding ->
        SettingsContent(
            voice = VoiceSettings("en"),
            appearance = AppearanceState(AppTheme.DARK, AppLanguage.SYSTEM, isUpright = true),
            backup = BackupState(Instant.EPOCH),
            actions = SettingsActions(),
            contentPadding = padding,
        )
    }

    @Composable
    private fun Choice() =
        ChoiceDialog("Theme", listOf(1 to "Light", 2 to "Dark"), selected = 1, onSelect = {}, onDismiss = {})

    private fun check(isDark: Boolean, fontScale: Float = 1f, content: @Composable () -> Unit) {
        composeRule.enableAccessibilityChecks()
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                FoxTheme(isDark, content)
            }
        }
        // A dialog has a root of its own.
        composeRule.onAllNodes(isRoot()).onLast().tryPerformAccessibilityChecks()
    }

    private companion object {
        val PAGES = PageColor.entries.map { samplePage(it.name, it.name, isPinned = it == PageColor.AMBER, color = it) }
        val NOTES = listOf(
            sampleNote(
                "1",
                "Doctor",
                "## Ask\n\n- [ ] tests\n- [x] vitamins\n\n> quote\n\n[site](https://a.b) and `code`",
            ),
            sampleNote("2", "", "Without a title"),
        )
    }
}
