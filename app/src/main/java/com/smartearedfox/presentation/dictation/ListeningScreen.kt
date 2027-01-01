package com.smartearedfox.presentation.dictation

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.languageName
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.settings.SpeechLanguageDialog
import com.smartearedfox.speech.SpeechPhase
import com.smartearedfox.speech.SpeechRequest
import com.smartearedfox.speech.SpeechState

private val MAX_WIDTH = 720.dp
private val STOP_SIZE = 96.dp
private val LOW_STOP_SIZE = 72.dp
private val WAVE = 16.dp
private const val WAVE_MS = 1_200
private const val WAVE_ALPHA = 0.35f
private const val LAST_SECONDS = 60

internal class ListeningActions(
    val onStop: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onLanguageSelect: (String) -> Unit = {},
)

/** Nothing here is spoken by TalkBack by itself: the microphone would hear it. */
@Composable
internal fun ListeningScreen(
    speech: SpeechState,
    pageTitle: String,
    language: String,
    actions: ListeningActions,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Back must not lose the words.
    BackHandler(onBack = actions.onStop)
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.windowInsetsPadding(WindowInsets.screenEdges)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 4.dp, end = 4.dp),
            ) {
                Text(
                    text = pageTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isLow) LanguageButton(language, actions.onLanguageSelect)
                TextButton(actions.onCancel) { Text(stringResource(R.string.cancel)) }
            }
            if (isLow) {
                Row(Modifier.weight(1f)) {
                    Words(speech, Modifier.weight(1f).fillMaxHeight())
                    Controls(
                        speech = speech,
                        onStop = actions.onStop,
                        modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        size = LOW_STOP_SIZE,
                    )
                }
            } else {
                Words(speech, Modifier.weight(1f).fillMaxWidth())
                Controls(speech, actions.onStop, Modifier.fillMaxWidth())
                LanguageButton(
                    selected = language,
                    onSelect = actions.onLanguageSelect,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun LanguageButton(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { isChoosing = true }, modifier = modifier) {
        Text(stringResource(R.string.record_language, languageName(selected)))
    }
    if (isChoosing) {
        SpeechLanguageDialog(
            selected = selected,
            onSelect = {
                isChoosing = false
                onSelect(it)
            },
            onDismiss = { isChoosing = false },
        )
    }
}

@Composable
private fun Words(speech: SpeechState, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }
    val text = buildAnnotatedString {
        append(speech.ready)
        if (speech.ready.isNotEmpty() && speech.open.isNotEmpty()) append(' ')
        withStyle(SpanStyle(color = scheme.onSurfaceVariant)) {
            append(if (speech.text.isEmpty()) stringResource(R.string.record_speak) else speech.open)
        }
    }
    Box(modifier.verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(text, Modifier.widthIn(max = MAX_WIDTH), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Controls(speech: SpeechState, onStop: () -> Unit, modifier: Modifier = Modifier, size: Dp = STOP_SIZE) {
    val isListening = speech.phase == SpeechPhase.LISTENING
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val time = DateUtils.formatElapsedTime(speech.seconds.toLong())
        Text(
            text =
                stringResource(
                    if (isListening) R.string.record_listening else R.string.record_finishing,
                ) + " · " + time,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        StopButton(isListening, size, onStop)
        val isLastMinute = speech.seconds >= SpeechRequest.MAX_SECONDS - LAST_SECONDS
        val hint = when {
            // The place of the text stays, so the button does not jump.
            !isListening -> ""

            isLastMinute -> stringResource(R.string.record_last_minute)

            else -> stringResource(R.string.record_finish_hint)
        }
        Text(
            text = hint,
            color = if (isLastMinute) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StopButton(isListening: Boolean, size: Dp, onStop: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(WAVE)) {
        if (isListening) Wave(size)
        Surface(
            onClick = onStop,
            enabled = isListening,
            shape = CircleShape,
            color = if (isListening) scheme.primaryContainer else scheme.surfaceVariant,
            contentColor = scheme.onPrimaryContainer,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isListening) {
                    Icon(
                        painterResource(R.drawable.ic_stop),
                        stringResource(R.string.record_finish),
                        Modifier.size(44.dp),
                    )
                } else {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

/** Stands still when animations are off in the system. */
@Composable
private fun Wave(size: Dp) {
    val color = MaterialTheme.colorScheme.primaryContainer
    val growth by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(WAVE_MS), RepeatMode.Reverse),
    )
    Box(
        Modifier.size(size).drawBehind {
            drawCircle(color, this.size.minDimension / 2 + WAVE.toPx() * growth, alpha = WAVE_ALPHA)
        },
    )
}
