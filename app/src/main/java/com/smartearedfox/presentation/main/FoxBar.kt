package com.smartearedfox.presentation.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartearedfox.R
import com.smartearedfox.presentation.components.screenEdges
import kotlin.math.atan2
import kotlin.math.sqrt

private val THICKNESS = 64.dp
private val SIDE_THICKNESS = 80.dp
private const val MAX_SIDE_SCALE = 1.5f
private val MIC_SIZE = 72.dp

/** How far the center of the button is inside the bar. */
private val MIC_DEPTH = 17.dp

/** From the center of the button to the edge that goes around it: a gap of 8 dp. */
private val RING = 44.dp

/** Rounds the corner where the ring meets the straight edge. */
private val FILLET = 14.dp

/** How far the ring stands out of the bar. */
internal val BUMP = RING - MIC_DEPTH
private val MIC_MARGIN = RING - MIC_SIZE / 2

/** Directions from the center of an arc, in degrees. */
private const val DOWN = 90f
private const val LEFT = 180f

/** The bar at the bottom. Its edge goes around the microphone, and the content is seen on both sides of it. */
@Composable
fun BottomFoxBar(selected: Tab, onSelect: (Tab) -> Unit, onMicClick: () -> Unit, modifier: Modifier = Modifier) {
    val insets = WindowInsets.screenEdges.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    val fill = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outlineVariant
    val background = Modifier.drawBehind {
        val left = insets.getLeft(this, layoutDirection)
        val center = left + (size.width - left - insets.getRight(this, layoutDirection)) / 2
        val edge = edgePath(size.width, center, size.height)
        edge.translate(Offset(0f, BUMP.toPx()))
        drawEdge(edge, fill, line)
    }
    Box(modifier.fillMaxWidth().then(background)) {
        // Taps between the buttons must not reach the content under the bar.
        Spacer(Modifier.matchParentSize().padding(top = BUMP).pointerInput(Unit) {})
        Row(Modifier.windowInsetsPadding(insets).heightIn(min = BUMP + THICKNESS)) {
            val item = Modifier.weight(1f).padding(top = BUMP).heightIn(min = THICKNESS)
            TabButton(Tab.PAGES, selected, onSelect, item)
            MicButton(onMicClick, Modifier.padding(horizontal = 12.dp).padding(top = MIC_MARGIN))
            TabButton(Tab.SETTINGS, selected, onSelect, item)
        }
    }
}

/** The width of the side bar without the ring and the insets. */
@Composable
internal fun sideBarThickness(): Dp = SIDE_THICKNESS * LocalDensity.current.fontScale.coerceIn(1f, MAX_SIDE_SCALE)

/** The same bar at the start side, for a low window. */
@Composable
fun SideFoxBar(selected: Tab, onSelect: (Tab) -> Unit, onMicClick: () -> Unit, modifier: Modifier = Modifier) {
    val insets = WindowInsets.screenEdges.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
    val fill = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outlineVariant
    val background = Modifier.drawBehind {
        val top = insets.getTop(this)
        val center = top + (size.height - top - insets.getBottom(this)) / 2
        val edge = edgePath(size.height, center, size.width)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        // Turns the edge from the top to the right side, or to the left one.
        val turn = Matrix().apply {
            values[Matrix.ScaleX] = 0f
            values[Matrix.ScaleY] = 0f
            values[Matrix.SkewY] = 1f
            values[Matrix.SkewX] = if (isRtl) 1f else -1f
            values[Matrix.TranslateX] = if (isRtl) BUMP.toPx() else size.width - BUMP.toPx()
        }
        edge.transform(turn)
        drawEdge(edge, fill, line)
    }
    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier.fillMaxHeight().then(
            background,
        ).windowInsetsPadding(insets).width(sideBarThickness() + BUMP),
    ) {
        val item = Modifier.weight(1f).padding(end = BUMP).fillMaxWidth()
        TabButton(Tab.PAGES, selected, onSelect, item)
        MicButton(onMicClick, Modifier.padding(end = MIC_MARGIN))
        TabButton(Tab.SETTINGS, selected, onSelect, item)
    }
}

@Composable
private fun TabButton(tab: Tab, selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val isSelected = tab == selected
    val scheme = MaterialTheme.colorScheme
    val color = if (isSelected) scheme.primary else scheme.onSurfaceVariant
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.selectable(isSelected, role = Role.Tab, onClick = { onSelect(tab) }).padding(4.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            Icon(painterResource(tab.icon), contentDescription = null)
            Text(
                text = stringResource(tab.title),
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 12.sp),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MicButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = scheme.primaryContainer,
        contentColor = scheme.onPrimaryContainer,
        modifier = modifier.size(MIC_SIZE),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_mic), stringResource(R.string.record), Modifier.size(32.dp))
        }
    }
}

private fun DrawScope.drawEdge(edge: Path, fill: Color, line: Color) {
    drawPath(edge, fill)
    drawPath(edge, line, style = Stroke(1.dp.toPx()))
}

/** A bar whose straight edge is at zero height, with a ring around the button at [center]. */
private fun DrawScope.edgePath(length: Float, center: Float, depth: Float): Path {
    val ring = RING.toPx()
    val fillet = FILLET.toPx()
    val micDepth = MIC_DEPTH.toPx()
    // The circle of the fillet touches both the edge and the ring.
    val rise = micDepth + fillet
    val offset = sqrt((ring + fillet) * (ring + fillet) - rise * rise)
    val angle = Math.toDegrees(atan2(rise, offset).toDouble()).toFloat()
    // The other sides are out of sight.
    val outside = 2.dp.toPx()
    return Path().apply {
        moveTo(-outside, 0f)
        lineTo(center - offset, 0f)
        arcTo(Rect(Offset(center - offset, -fillet), fillet), DOWN, angle - DOWN, false)
        arcTo(Rect(Offset(center, micDepth), ring), LEFT + angle, LEFT - 2 * angle, false)
        arcTo(Rect(Offset(center + offset, -fillet), fillet), LEFT - angle, angle - DOWN, false)
        lineTo(length + outside, 0f)
        lineTo(length + outside, depth + outside)
        lineTo(-outside, depth + outside)
        close()
    }
}
