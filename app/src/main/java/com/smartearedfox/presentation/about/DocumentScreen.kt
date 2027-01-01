package com.smartearedfox.presentation.about

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.domain.usecase.toMarkdownParts
import com.smartearedfox.presentation.components.TitledScreen
import com.smartearedfox.presentation.components.openPage
import com.smartearedfox.presentation.markdown.MarkdownText

private val MAX_WIDTH = 720.dp

/** Stands for the folder of the documents in their links to each other. */
private const val FOLDER = "https://document/"
private val LOCAL_LINK = Regex("""]\(([\w.-]+\.md)\)""")

/** The files are in `docs/legal`, and the site shows the same ones. */
enum class Document(@get:StringRes val title: Int, @get:StringRes val file: Int) {
    TERMS(R.string.terms_title, R.string.terms_file),
    PRIVACY(R.string.privacy_title, R.string.privacy_file),
}

@Composable
internal fun DocumentScreen(
    document: Document,
    onOpen: (Document) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val terms = stringResource(R.string.terms_file)
    val privacy = stringResource(R.string.privacy_file)
    val file = stringResource(document.file)
    val text = remember(context, file) { context.readDocument(file) }
    val links = object : UriHandler {
        override fun openUri(uri: String) = when (uri) {
            FOLDER + terms -> onOpen(Document.TERMS)
            FOLDER + privacy -> onOpen(Document.PRIVACY)
            else -> context.openPage(uri)
        }
    }
    TitledScreen(stringResource(document.title), onClose, modifier) {
        // The other document starts from its beginning.
        key(document) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CompositionLocalProvider(LocalUriHandler provides links) {
                    MarkdownText(
                        source = text,
                        onCheck = { _, _ -> },
                        modifier = Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

private fun Context.readDocument(file: String): String =
    assets.open(file).use { it.readBytes().decodeToString() }.toDocumentText()

/** Without the title: the screen has it. */
internal fun String.toDocumentText(): String =
    toMarkdownParts().body.trim().substringAfter('\n').trim().replace(LOCAL_LINK, "]($FOLDER$1)")
