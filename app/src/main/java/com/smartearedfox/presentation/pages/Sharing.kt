package com.smartearedfox.presentation.pages

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.smartearedfox.R
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.usecase.toFile
import com.smartearedfox.domain.usecase.toPlainText
import com.smartearedfox.presentation.components.Messages

/** Android stops the app if it hands over about a megabyte at once. */
private const val MAX_TEXT_LENGTH = 100_000

internal enum class ShareWay(@get:StringRes val title: Int, @get:DrawableRes val icon: Int) {
    TEXT(R.string.share_text, R.drawable.ic_share),
    FILE(R.string.share_file, R.drawable.ic_file),
    COPY(R.string.copy, R.drawable.ic_copy),
}

/** Notes leave the app only here, and only after the user has chosen it. */
internal class Sharing(
    private val context: Context,
    private val messages: Messages,
    private val writeFile: (MarkdownFile, (String?) -> Unit) -> Unit,
) {
    fun share(note: Note, way: ShareWay) = share(way, note::toPlainText) { note.toFile(note.name()) }

    fun share(page: Page, notes: List<Note>, way: ShareWay) =
        share(way, { page.toPlainText(notes) }) { page.toFile(notes) }

    private fun share(way: ShareWay, text: () -> String, file: () -> MarkdownFile) {
        when (way) {
            ShareWay.TEXT -> withText(text()) { send(textIntent().putExtra(Intent.EXTRA_TEXT, it)) }
            ShareWay.COPY -> withText(text(), ::copy)
            ShareWay.FILE -> writeFile(file(), ::sendFile)
        }
    }

    private fun withText(text: String, action: (String) -> Unit) =
        if (text.length > MAX_TEXT_LENGTH) show(R.string.share_too_long) else action(text)

    private fun copy(text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
        // Newer versions say it themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) show(R.string.copied)
    }

    private fun sendFile(address: String?) {
        if (address == null) {
            show(R.string.share_failed)
            return
        }
        val intent = Intent(Intent.ACTION_SEND)
            .setType("text/markdown")
            .putExtra(Intent.EXTRA_STREAM, address.toUri())
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send(intent)
    }

    private fun textIntent() = Intent(Intent.ACTION_SEND).setType("text/plain")

    private fun send(intent: Intent) = context.startActivity(Intent.createChooser(intent, null))

    private fun show(@StringRes text: Int) = messages.show(context.getString(text))
}

@Composable
internal fun rememberSharing(messages: Messages, viewModel: NoteViewModel): Sharing {
    val context = LocalContext.current
    return remember(context, messages, viewModel) { Sharing(context, messages, viewModel::onFileShare) }
}
