package com.smartearedfox.presentation.about

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartearedfox.BuildConfig
import com.smartearedfox.R
import com.smartearedfox.presentation.components.SOURCE_CODE_URL
import com.smartearedfox.presentation.components.TitledScreen
import com.smartearedfox.presentation.components.openPage
import com.smartearedfox.presentation.report.Letter
import com.smartearedfox.presentation.report.WriteLetter
import com.smartearedfox.presentation.settings.SectionTitle
import com.smartearedfox.presentation.settings.SettingRow

private val MAX_WIDTH = 640.dp

internal class AboutActions(
    val onLetter: (Letter) -> Unit = {},
    val onDocument: (Document) -> Unit = {},
    val onSourceCode: () -> Unit = {},
    val onLicenses: () -> Unit = {},
)

@Composable
internal fun AboutScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var document by rememberSaveable { mutableStateOf<Document?>(null) }
    var areLicensesOpen by rememberSaveable { mutableStateOf(false) }
    var letter by rememberSaveable { mutableStateOf<Letter?>(null) }
    val actions = AboutActions(
        onLetter = { letter = it },
        onDocument = { document = it },
        onSourceCode = { context.openPage(SOURCE_CODE_URL) },
        onLicenses = { areLicensesOpen = true },
    )
    val opened = document
    when {
        opened != null -> DocumentScreen(opened, { document = it }, onClose = { document = null }, modifier)
        areLicensesOpen -> LicensesScreen(onClose = { areLicensesOpen = false }, modifier)
        else -> AboutContent(actions, onClose, modifier)
    }
    letter?.let { kind ->
        WriteLetter(
            letter = kind,
            onPolicy = {
                letter = null
                document = Document.PRIVACY
            },
            onClose = { letter = null },
        )
    }
}

@Composable
internal fun AboutContent(actions: AboutActions, onClose: () -> Unit, modifier: Modifier = Modifier) =
    TitledScreen(stringResource(R.string.about), onClose, modifier) {
        Column(Modifier.verticalScroll(rememberScrollState()).widthIn(max = MAX_WIDTH).padding(bottom = 12.dp)) {
            AppName()
            SectionTitle(R.string.about_contact)
            Item(R.string.about_write, R.string.about_write_text) { actions.onLetter(Letter.MESSAGE) }
            Item(R.string.about_report, R.string.about_report_text) { actions.onLetter(Letter.REPORT) }
            SectionTitle(R.string.about_documents)
            Item(R.string.terms_title, R.string.terms_text) { actions.onDocument(Document.TERMS) }
            Item(R.string.privacy_title, R.string.privacy_text) { actions.onDocument(Document.PRIVACY) }
            SectionTitle(R.string.about_open_source)
            Item(R.string.about_source, R.string.about_source_text, actions.onSourceCode)
            Item(R.string.licenses_title, R.string.licenses_text, actions.onLicenses)
        }
    }

@Composable
private fun Item(@StringRes title: Int, @StringRes text: Int, onClick: () -> Unit) =
    SettingRow(stringResource(title), stringResource(text), onClick)

@Composable
private fun AppName() = Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
) {
    Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(84.dp, 72.dp))
    Column {
        Text(
            text = stringResource(R.string.app_name),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
