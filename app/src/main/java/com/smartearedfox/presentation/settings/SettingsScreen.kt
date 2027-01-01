package com.smartearedfox.presentation.settings

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.model.AppLanguage
import com.smartearedfox.domain.model.AppTheme
import com.smartearedfox.domain.model.VoiceSettings
import com.smartearedfox.domain.usecase.TRASH_DAYS
import com.smartearedfox.presentation.backup.BackupState
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.isLargeScreen
import com.smartearedfox.presentation.pages.noteDate
import java.time.LocalDate

private val MAX_WIDTH = 640.dp

private enum class SettingsDialog { THEME, LANGUAGE }

@get:StringRes
private val AppTheme.title: Int
    get() = when (this) {
        AppTheme.SYSTEM -> R.string.settings_as_system
        AppTheme.LIGHT -> R.string.settings_theme_light
        AppTheme.DARK -> R.string.settings_theme_dark
    }

/** Every language is written in itself, so that it can be found after a wrong choice. */
@get:StringRes
private val AppLanguage.title: Int
    get() = when (this) {
        AppLanguage.SYSTEM -> R.string.settings_as_system
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.RUSSIAN -> R.string.language_russian
    }

@Composable
internal fun SettingsScreen(
    onImportClick: () -> Unit,
    onTrashClick: () -> Unit,
    onAboutClick: () -> Unit,
    backup: BackupState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val voice by viewModel.voice.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val isUpright by viewModel.isUpright.collectAsStateWithLifecycle()
    var language by rememberSaveable { mutableStateOf(viewModel.language()) }
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val activity = LocalActivity.current
    LifecycleResumeEffect(Unit) {
        language = viewModel.language()
        onPauseOrDispose {}
    }

    val actions = SettingsActions(
        onVoiceChange = viewModel::onVoiceChange,
        onThemeClick = { dialog = SettingsDialog.THEME },
        onLanguageClick = { dialog = SettingsDialog.LANGUAGE },
        onUprightChange = viewModel::onUprightChange,
        onImportClick = onImportClick,
        onTrashClick = onTrashClick,
        onAboutClick = onAboutClick,
    )
    SettingsContent(
        voice = voice,
        appearance = AppearanceState(theme, language, isUpright),
        backup = backup,
        actions = actions,
        contentPadding = contentPadding,
        modifier = modifier,
    )
    when (dialog) {
        null -> Unit

        SettingsDialog.THEME -> ChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = AppTheme.entries.map { it to stringResource(it.title) },
            selected = theme,
            onSelect = {
                dialog = null
                viewModel.onThemeChange(it)
            },
            onDismiss = { dialog = null },
        )

        SettingsDialog.LANGUAGE -> ChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = AppLanguage.entries.map { it to stringResource(it.title) },
            selected = language,
            onSelect = {
                dialog = null
                language = it
                viewModel.onLanguageChange(it)
                // Newer versions restart the screen themselves.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
            },
            onDismiss = { dialog = null },
        )
    }
}

internal data class AppearanceState(val theme: AppTheme, val language: AppLanguage, val isUpright: Boolean)

internal class SettingsActions(
    val onVoiceChange: (VoiceSettings) -> Unit = {},
    val onThemeClick: () -> Unit = {},
    val onLanguageClick: () -> Unit = {},
    val onUprightChange: (Boolean) -> Unit = {},
    val onImportClick: () -> Unit = {},
    val onTrashClick: () -> Unit = {},
    val onAboutClick: () -> Unit = {},
)

@Composable
internal fun SettingsContent(
    voice: VoiceSettings,
    appearance: AppearanceState,
    backup: BackupState,
    actions: SettingsActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val direction = LocalLayoutDirection.current
    Column(
        modifier
            .fillMaxSize()
            // The rows do not go under the clock.
            .padding(top = contentPadding.calculateTopPadding())
            .verticalScroll(rememberScrollState())
            .padding(
                start = contentPadding.calculateStartPadding(direction),
                end = contentPadding.calculateEndPadding(direction),
                bottom = contentPadding.calculateBottomPadding(),
            )
            .widthIn(max = MAX_WIDTH)
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_settings),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).semantics { heading() },
        )
        VoiceSection(voice, actions.onVoiceChange)
        SectionTitle(R.string.settings_appearance)
        SettingRow(
            stringResource(R.string.settings_theme),
            stringResource(appearance.theme.title),
            actions.onThemeClick,
        )
        SettingRow(
            title = stringResource(R.string.settings_language),
            text = stringResource(appearance.language.title),
            onClick = actions.onLanguageClick,
        )
        if (!LocalConfiguration.current.isLargeScreen()) {
            SwitchRow(stringResource(R.string.settings_upright), appearance.isUpright, actions.onUprightChange)
        }
        SectionTitle(R.string.settings_notes)
        BackupRows(backup)
        SettingRow(stringResource(R.string.import_file), stringResource(R.string.import_hint), actions.onImportClick)
        SettingRow(
            title = stringResource(R.string.trash),
            text = pluralStringResource(R.plurals.trash_kept, TRASH_DAYS, TRASH_DAYS),
            onClick = actions.onTrashClick,
        )
        SectionTitle(R.string.settings_app)
        SettingRow(stringResource(R.string.about), stringResource(R.string.about_text), actions.onAboutClick)
    }
}

@Composable
private fun BackupRows(backup: BackupState) {
    val last = backup.lastSavedAt?.let { stringResource(R.string.backup_last, noteDate(it, LocalDate.now())) }
    SettingRow(
        title = stringResource(R.string.backup_save),
        text = listOfNotNull(stringResource(R.string.backup_hint), last).joinToString(" "),
        onClick = backup.onSaveClick,
    )
    SettingRow(stringResource(R.string.restore_from), stringResource(R.string.restore_hint), backup.onRestoreClick)
}
