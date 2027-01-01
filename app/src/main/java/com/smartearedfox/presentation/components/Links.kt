package com.smartearedfox.presentation.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.core.net.toUri
import com.smartearedfox.R

internal const val CONTACT_EMAIL = "smartearedfox@example.com"
internal const val SOURCE_CODE_URL = "https://github.com/mdenis-web/smart-eared-fox"

/** The app has no access to the internet: a browser opens the page. */
internal fun Context.openPage(url: String) {
    if (!open(Intent(Intent.ACTION_VIEW, url.toUri()))) {
        Toast.makeText(this, R.string.no_app_for_link, Toast.LENGTH_LONG).show()
    }
}

/**
 * Opens a draft that the user sends. Returns false when the device has no mail app.
 * Call it only after the consent, because the letter says that it is given.
 */
internal fun Context.writeEmail(subject: String, body: String): Boolean {
    val address = "mailto:$CONTACT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
    return open(Intent(Intent.ACTION_SENDTO, address.toUri()))
}

private fun Context.open(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** Every key of [links] can be tapped in the text. A key that is not there is skipped. */
@Composable
internal fun textWithLinks(text: String, links: Map<String, () -> Unit>): AnnotatedString {
    val color = MaterialTheme.colorScheme.primary
    val styles = TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline))
    val places = links.keys.map { it to text.indexOf(it) }.filter { (_, start) -> start >= 0 }.sortedBy { it.second }
    return buildAnnotatedString {
        var end = 0
        places.forEach { (link, start) ->
            append(text.substring(end, start))
            withLink(LinkAnnotation.Clickable(link, styles) { links.getValue(link)() }) { append(link) }
            end = start + link.length
        }
        append(text.substring(end))
    }
}
