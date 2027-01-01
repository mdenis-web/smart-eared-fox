package com.smartearedfox.presentation.about

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.smartearedfox.R
import com.smartearedfox.presentation.components.TitledScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The build writes the list of libraries to resources. The engine and its models are added in `config/licenses`. */
@Composable
internal fun LicensesScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val libraries by produceState(emptyList<Library>()) {
        value = withContext(Dispatchers.IO) { context.readLibraries() }
    }
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    TitledScreen(stringResource(R.string.licenses_title), onClose, modifier) {
        LazyColumn(Modifier.fillMaxSize()) {
            items(libraries, key = Library::uniqueId) { LibraryRow(it, onClick = { openedId = it.uniqueId }) }
        }
    }
    libraries.find { it.uniqueId == openedId }?.let { LicenseText(it, onClose = { openedId = null }) }
}

@Composable
private fun LibraryRow(library: Library, onClick: () -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 12.dp),
) {
    Text(library.name, style = MaterialTheme.typography.bodyLarge)
    Text(
        text = listOf(library.uniqueId, library.artifactVersion.orEmpty(), library.licenses.joinToString { it.name })
            .filter(String::isNotEmpty)
            .joinToString(" · "),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun LicenseText(library: Library, onClose: () -> Unit) = AlertDialog(
    onDismissRequest = onClose,
    confirmButton = { TextButton(onClose) { Text(stringResource(R.string.done)) } },
    title = { Text(library.name) },
    text = {
        Text(
            text = library.licenses.joinToString("\n\n") { it.licenseContent ?: "${it.name}\n${it.url.orEmpty()}" },
            modifier = Modifier.verticalScroll(rememberScrollState()),
        )
    },
)

internal fun Context.readLibraries(): List<Library> {
    val json = resources.openRawResource(R.raw.aboutlibraries).use { it.readBytes().decodeToString() }
    return Libs.Builder().withJson(json).build().libraries.sortedBy { it.name.lowercase() }
}
