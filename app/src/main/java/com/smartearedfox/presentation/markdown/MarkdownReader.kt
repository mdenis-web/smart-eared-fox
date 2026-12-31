package com.smartearedfox.presentation.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLinkStyles
import com.smartearedfox.presentation.markdown.MarkdownBlock.Checkbox
import com.smartearedfox.presentation.markdown.MarkdownBlock.Type
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser

private const val BULLET = "•"

private val HEADINGS: Map<IElementType, Type> = mapOf(
    MarkdownElementTypes.ATX_1 to Type.HEADING_1,
    MarkdownElementTypes.SETEXT_1 to Type.HEADING_1,
    MarkdownElementTypes.ATX_2 to Type.HEADING_2,
    MarkdownElementTypes.SETEXT_2 to Type.HEADING_2,
    MarkdownElementTypes.ATX_3 to Type.HEADING_3,
    MarkdownElementTypes.ATX_4 to Type.HEADING_3,
    MarkdownElementTypes.ATX_5 to Type.HEADING_3,
    MarkdownElementTypes.ATX_6 to Type.HEADING_3,
)
private val HEADING_TEXTS = setOf(MarkdownTokenTypes.ATX_CONTENT, MarkdownTokenTypes.SETEXT_CONTENT)
private val LISTS = setOf(MarkdownElementTypes.UNORDERED_LIST, MarkdownElementTypes.ORDERED_LIST)
private val CODE = setOf(MarkdownElementTypes.CODE_FENCE, MarkdownElementTypes.CODE_BLOCK)
private val CODE_LINES =
    setOf(MarkdownTokenTypes.CODE_FENCE_CONTENT, MarkdownTokenTypes.CODE_LINE, MarkdownTokenTypes.EOL)
private val BETWEEN_BLOCKS =
    setOf(MarkdownTokenTypes.EOL, MarkdownTokenTypes.WHITE_SPACE, MarkdownTokenTypes.BLOCK_QUOTE)

/** Splits a note into blocks. What the app cannot show, such as a table, stays as it is written: no text disappears. */
internal fun readMarkdown(source: String, linkStyles: TextLinkStyles? = null): List<MarkdownBlock> =
    MarkdownReader(source, linkStyles).read()

private class MarkdownReader(private val source: String, private val linkStyles: TextLinkStyles?) {
    private val blocks = mutableListOf<MarkdownBlock>()

    fun read(): List<MarkdownBlock> {
        val parser = MarkdownParser(GFMFlavourDescriptor(), false, CancellationToken.NonCancellable)
        parser.buildMarkdownTreeFromString(source as CharSequence).children.forEach { addBlock(it) }
        return blocks
    }

    private fun addBlock(node: ASTNode, indent: Int = 0, textType: Type = Type.TEXT) {
        when (val type = node.type) {
            in BETWEEN_BLOCKS -> Unit

            in HEADINGS -> {
                val content = node.children.find { it.type in HEADING_TEXTS }
                add(HEADINGS.getValue(type), content?.let(::inline) ?: AnnotatedString(""), indent)
            }

            in LISTS -> addList(node, indent, textType)

            in CODE -> add(Type.CODE, AnnotatedString(codeOf(node)), indent)

            MarkdownElementTypes.PARAGRAPH -> add(textType, inline(node), indent)

            MarkdownElementTypes.BLOCK_QUOTE -> node.children.forEach { addBlock(it, indent + 1, Type.QUOTE) }

            MarkdownTokenTypes.HORIZONTAL_RULE -> add(Type.LINE, AnnotatedString(""), indent)

            else -> add(textType, AnnotatedString(node.getTextInNode(source).toString()), indent)
        }
    }

    private fun add(type: Type, text: AnnotatedString, indent: Int) {
        blocks += MarkdownBlock(type, text, indent)
    }

    private fun addList(list: ASTNode, indent: Int, textType: Type) {
        val items = list.children.filter { it.type == MarkdownElementTypes.LIST_ITEM }
        val firstNumber = items.firstOrNull()?.children?.find { it.type == MarkdownTokenTypes.LIST_NUMBER }
            ?.getTextInNode(source)?.filter(Char::isDigit)?.toString()?.toLongOrNull()
        items.forEachIndexed { index, item ->
            val content = item.children.filter {
                it.type !in BETWEEN_BLOCKS &&
                    it.type != MarkdownTokenTypes.LIST_BULLET &&
                    it.type != MarkdownTokenTypes.LIST_NUMBER &&
                    it.type != GFMTokenTypes.CHECK_BOX
            }
            val text = content.firstOrNull()?.takeIf { it.type == MarkdownElementTypes.PARAGRAPH }
            blocks += MarkdownBlock(
                type = textType,
                text = text?.let(::inline) ?: AnnotatedString(""),
                indent = indent,
                marker = firstNumber?.let { "${it + index}." } ?: BULLET,
                checkbox = item.children.find { it.type == GFMTokenTypes.CHECK_BOX }?.let(::checkbox),
            )
            content.filter { it != text }.forEach { addBlock(it, indent + 1, textType) }
        }
    }

    private fun checkbox(node: ASTNode): Checkbox {
        val offset = source.indexOf('[', node.startOffset)
        return Checkbox(offset, isChecked = source[offset + 1] != ' ')
    }

    private fun codeOf(node: ASTNode): String = node.children
        .filter { it.type in CODE_LINES }
        .joinToString("") { it.getTextInNode(source) }
        .trimIndent()
        .trim('\n')

    private fun inline(node: ASTNode) = InlineReader(source, linkStyles).read(node)
}
