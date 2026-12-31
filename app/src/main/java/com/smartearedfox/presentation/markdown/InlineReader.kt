package com.smartearedfox.presentation.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

private val BOLD = SpanStyle(fontWeight = FontWeight.Bold)
private val ITALIC = SpanStyle(fontStyle = FontStyle.Italic)
private val STRUCK = SpanStyle(textDecoration = TextDecoration.LineThrough)
private val MONOSPACE = SpanStyle(fontFamily = FontFamily.Monospace)

/** A mark with a backslash is only a character. */
private val ESCAPED = Regex("""\\(\p{Punct})""")

/** Links to files and to parts of other apps are not opened. */
private val SAFE_LINK = Regex("(https?://|mailto:|tel:).+", RegexOption.IGNORE_CASE)

/** Turns the text of one block into styled text. Line breaks stay where the user made them. */
internal class InlineReader(private val source: String, private val linkStyles: TextLinkStyles?) {
    private val builder = AnnotatedString.Builder()
    private var isLineStart = true

    fun read(node: ASTNode): AnnotatedString {
        node.children.ifEmpty { listOf(node) }.forEach(::append)
        return builder.toAnnotatedString().trimEnd()
    }

    private fun append(node: ASTNode) {
        when (node.type) {
            MarkdownElementTypes.STRONG -> builder.withStyle(BOLD) { appendInside(node, markers = 2) }

            MarkdownElementTypes.EMPH -> builder.withStyle(ITALIC) { appendInside(node, markers = 1) }

            GFMElementTypes.STRIKETHROUGH -> builder.withStyle(STRUCK) {
                appendInside(node, node.children.takeWhile { it.type == GFMTokenTypes.TILDE }.size)
            }

            MarkdownElementTypes.CODE_SPAN -> builder.withStyle(MONOSPACE) { append(raw(node).trim('`').trim()) }

            MarkdownElementTypes.INLINE_LINK -> appendLink(node)

            MarkdownElementTypes.AUTOLINK, GFMTokenTypes.GFM_AUTOLINK -> {
                val text = raw(node).removeSurrounding("<", ">")
                appendLink(text, text) { append(text) }
            }

            MarkdownTokenTypes.EOL -> append("\n")

            // The line break after it is enough.
            MarkdownTokenTypes.HARD_LINE_BREAK, MarkdownTokenTypes.BLOCK_QUOTE -> Unit

            MarkdownTokenTypes.WHITE_SPACE -> if (!isLineStart) append(raw(node))

            else -> append(raw(node).replace(ESCAPED, "$1"))
        }
    }

    private fun append(text: String) {
        if (text.isEmpty()) return
        builder.append(text)
        isLineStart = text.endsWith('\n')
    }

    private fun appendInside(node: ASTNode, markers: Int) =
        node.children.drop(markers).dropLast(markers).forEach(::append)

    private fun appendLink(node: ASTNode) {
        val text = node.children.find { it.type == MarkdownElementTypes.LINK_TEXT }
        val url = node.children.find { it.type == MarkdownElementTypes.LINK_DESTINATION }?.let(::raw).orEmpty()
        appendLink(url.removeSurrounding("<", ">"), raw(node)) { text?.let { appendInside(it, markers = 1) } }
    }

    /** Shows [fallback] if the link must not be opened. */
    private fun appendLink(url: String, fallback: String, content: () -> Unit) {
        val address = if (url.startsWith("www.", ignoreCase = true)) "https://$url" else url
        if (SAFE_LINK.matches(address)) {
            builder.withLink(LinkAnnotation.Url(address, linkStyles)) { content() }
        } else {
            append(fallback)
        }
    }

    private fun raw(node: ASTNode) = node.getTextInNode(source).toString()
}

private fun AnnotatedString.trimEnd(): AnnotatedString = subSequence(0, text.trimEnd().length)
