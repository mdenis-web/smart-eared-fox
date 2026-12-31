package com.smartearedfox.presentation.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.theme.tabColor

@Composable
fun PagesScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: PagesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val firstPageTitle = stringResource(R.string.first_page)
    LaunchedEffect(Unit) { viewModel.onOpen(firstPageTitle) }
    // Nothing is shown while the pages are read: a short "no notes" would frighten.
    state?.let { PagesContent(it, viewModel::onPageSelect, contentPadding, modifier) }
}

@Composable
internal fun PagesContent(
    state: PagesState,
    onPageSelect: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
) {
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues(
        start = contentPadding.calculateStartPadding(direction),
        end = contentPadding.calculateEndPadding(direction),
    )
    val feeds = rememberSaveableStateHolder()
    Column(modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        if (!isLow) {
            Text(
                text = stringResource(R.string.notebook_title),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(sides).padding(20.dp, 12.dp).semantics { heading() },
            )
        }
        PageTabs(state.pages, state.selected, onPageSelect, sides)
        state.selected?.let { page ->
            HorizontalDivider(thickness = 3.dp, color = tabColor(page.color))
            // Every page keeps its place in the list.
            feeds.SaveableStateProvider(page.id) {
                NoteFeed(
                    page = page,
                    notes = state.notes,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(sides),
                )
            }
        }
    }
}
