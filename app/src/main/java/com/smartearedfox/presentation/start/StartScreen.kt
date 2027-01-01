package com.smartearedfox.presentation.start

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.presentation.about.Document
import com.smartearedfox.presentation.about.DocumentScreen
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.components.textWithLinks

private val MAX_WIDTH = 480.dp

/** The first start, and the next one after a significant change of the documents. */
@Composable
internal fun StartScreen(onAccept: () -> Unit, modifier: Modifier = Modifier) {
    var document by rememberSaveable { mutableStateOf<Document?>(null) }
    document?.let {
        DocumentScreen(it, onOpen = { other -> document = other }, onClose = { document = null }, modifier)
    }
        ?: StartContent(onAccept, onDocument = { document = it }, modifier)
}

@Composable
internal fun StartContent(
    onAccept: () -> Unit,
    onDocument: (Document) -> Unit,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
) = Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    if (isLow) {
        // On a phone on its side the button stays in sight next to the text.
        Row(Modifier.windowInsetsPadding(WindowInsets.screenEdges), verticalAlignment = Alignment.CenterVertically) {
            Part(Modifier.weight(1f)) { Welcome() }
            Part(Modifier.weight(1f)) { Consent(onAccept, onDocument) }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.windowInsetsPadding(WindowInsets.screenEdges),
        ) {
            Part(Modifier.weight(1f)) { Welcome() }
            Part { Consent(onAccept, onDocument) }
        }
    }
}

@Composable
private fun Part(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
        .verticalScroll(rememberScrollState())
        .widthIn(max = MAX_WIDTH)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    content = content,
)

@Composable
private fun Welcome() {
    Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(168.dp, 144.dp))
    Text(
        text = stringResource(R.string.start_title),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = stringResource(R.string.start_text),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_lock), null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.start_private), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Consent(onAccept: () -> Unit, onDocument: (Document) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val links = Document.entries.associate { document -> stringResource(document.title) to { onDocument(document) } }
    Text(
        text = textWithLinks(stringResource(R.string.start_consent), links),
        color = scheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
    Button(
        onClick = onAccept,
        colors = ButtonDefaults.buttonColors(scheme.primaryContainer, scheme.onPrimaryContainer),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Text(stringResource(R.string.start_accept), fontWeight = FontWeight.Bold)
    }
}
