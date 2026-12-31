package com.smartearedfox.presentation.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.domain.model.Page
import com.smartearedfox.presentation.theme.onTabColor
import com.smartearedfox.presentation.theme.tabColor

private val TAB_HEIGHT = 42.dp
private val SELECTED_TAB_HEIGHT = 52.dp
private val MIN_TAB_WIDTH = 48.dp
private val MAX_TAB_WIDTH = 200.dp

@Composable
internal fun PageTabs(
    pages: List<Page>,
    selected: Page?,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val index = pages.indexOfFirst { it.id == selected?.id }
    LaunchedEffect(index) {
        val shown = listState.layoutInfo
        val item = shown.visibleItemsInfo.find { it.index == index }
        val isWhole = item != null &&
            item.offset >= 0 &&
            item.offset + item.size <= shown.viewportEndOffset
        if (index >= 0 && !isWhole) listState.scrollToItem(index)
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth().padding(contentPadding).selectableGroup(),
    ) {
        items(pages, key = Page::id) { page ->
            PageTab(page, isSelected = page.id == selected?.id, onClick = { onSelect(page.id) })
        }
        item(key = "add") { AddTab(onAdd) }
    }
}

@Composable
private fun AddTab(onClick: () -> Unit) {
    val description = stringResource(R.string.page_add)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = SELECTED_TAB_HEIGHT),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .heightIn(min = TAB_HEIGHT)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(stringResource(R.string.page), maxLines = 1, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** The selected tab is higher, bold and underlined, not only of another color. */
@Composable
private fun PageTab(page: Page, isSelected: Boolean, onClick: () -> Unit) {
    // A lower tab still takes touches at the full height.
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .heightIn(min = SELECTED_TAB_HEIGHT),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(tabColor(page.color))
                .heightIn(min = if (isSelected) SELECTED_TAB_HEIGHT else TAB_HEIGHT)
                .widthIn(MIN_TAB_WIDTH, MAX_TAB_WIDTH)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (page.isPinned) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = stringResource(R.string.page_pinned),
                    tint = onTabColor(),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = page.title,
                color = onTabColor(),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (isSelected) TextDecoration.Underline else null,
            )
        }
    }
}
