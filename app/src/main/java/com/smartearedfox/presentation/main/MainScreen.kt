package com.smartearedfox.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.smartearedfox.R
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.pages.PagesScreen
import com.smartearedfox.presentation.settings.SettingsScreen
import kotlinx.coroutines.launch

@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    var tab by rememberSaveable { mutableStateOf(Tab.PAGES) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notReady = stringResource(R.string.record_not_ready)
    val screens = rememberSaveableStateHolder()
    BackHandler(enabled = tab != Tab.PAGES) { tab = Tab.PAGES }
    MainLayout(
        selected = tab,
        onSelect = { tab = it },
        onMicClick = {
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(notReady)
            }
        },
        modifier = modifier,
        snackbar = snackbar,
    ) { padding ->
        // Every tab keeps its place in the list.
        screens.SaveableStateProvider(tab.name) {
            when (tab) {
                Tab.PAGES -> PagesScreen(padding)
                Tab.SETTINGS -> SettingsScreen(padding)
            }
        }
    }
}

/** The content gets the padding that keeps it clear of the bar, and may scroll under it. */
@Composable
internal fun MainLayout(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable (PaddingValues) -> Unit,
) {
    val edges = WindowInsets.screenEdges
    val besideBar = if (isLow) {
        Modifier.windowInsetsPadding(edges.only(WindowInsetsSides.Start)).padding(start = sideBarThickness())
    } else {
        Modifier
    }
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            Scaffold(
                modifier = besideBar,
                bottomBar = { if (!isLow) BottomFoxBar(selected, onSelect, onMicClick) },
                snackbarHost = { SnackbarHost(snackbar) },
                contentWindowInsets = edges,
            ) { padding -> content(if (isLow) padding.clearOfRing() else padding) }
            if (isLow) SideFoxBar(selected, onSelect, onMicClick)
        }
    }
}

/** The ring around the microphone stands out of the side bar over the content. */
@Composable
private fun PaddingValues.clearOfRing(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction) + BUMP,
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding(),
    )
}
