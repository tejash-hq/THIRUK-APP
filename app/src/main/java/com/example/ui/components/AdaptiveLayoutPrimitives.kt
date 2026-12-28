package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Computes the adaptive column count for multi-card grids based on live available width.
 */
fun computeAdaptiveColumns(availableWidth: Dp, minCardWidth: Dp, maxCols: Int = 4): Int {
    if (minCardWidth <= 0.dp || maxCols <= 1) return 1
    return (availableWidth / minCardWidth).toInt().coerceIn(1, maxCols)
}

/**
 * Zero-jank self-fitting text primitive that never clips static labels, headings, degrees,
 * Rasis, or Nakshatras with an ellipsis ("...").
 *
 * Uses a direct [Text] node (no nested BoxWithConstraints) so it supports intrinsic
 * measurements safely inside [LiveSplitRow], [Row] weights, and LazyColumn items at 120fps.
 * Automatically resets its cached font size when the available width expands (rotation/unfold).
 */
@Composable
fun LiveFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    maxFontSize: TextUnit = if (style.fontSize.isSpecified) style.fontSize else 14.sp,
    minFontSize: TextUnit = 8.sp,
    lang: AppLanguage = LocalAppLanguage.current
) {
    val fontScale = LocalDensity.current.fontScale
    val isTamil = lang == AppLanguage.TA || text.any { it in '\u0B80'..'\u0BFF' }
    val resolvedMaxSp = maxFontSize.value.coerceAtLeast(minFontSize.value)
    val resolvedMinSp = minFontSize.value.coerceAtLeast(6f)

    var lastWidthPx by remember(text, maxFontSize, minFontSize, fontScale) {
        mutableIntStateOf(-1)
    }
    var currentSizeSp by remember(
        text,
        style.fontFamily,
        style.letterSpacing,
        fontWeight,
        maxLines,
        resolvedMaxSp,
        resolvedMinSp,
        fontScale
    ) {
        mutableStateOf(resolvedMaxSp)
    }

    val appliedFontSize = currentSizeSp.coerceIn(resolvedMinSp, resolvedMaxSp).sp
    val minLineHeightFactor = if (isTamil) 1.38f else 1.15f
    val appliedLineHeight = if (style.lineHeight.isSpecified && resolvedMaxSp > 0f) {
        val scaled = style.lineHeight.value * (appliedFontSize.value / resolvedMaxSp)
        max(scaled, appliedFontSize.value * minLineHeightFactor).sp
    } else {
        (appliedFontSize.value * minLineHeightFactor).sp
    }

    val resolvedStyle = style.copy(
        fontSize = appliedFontSize,
        lineHeight = appliedLineHeight,
        fontWeight = fontWeight ?: style.fontWeight
    )

    Text(
        text = text,
        color = color,
        style = resolvedStyle,
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
        onTextLayout = { layoutResult ->
            val overflows = if (maxLines == 1) {
                layoutResult.didOverflowWidth || layoutResult.hasVisualOverflow
            } else {
                layoutResult.didOverflowHeight || layoutResult.hasVisualOverflow
            }
            if (overflows && currentSizeSp > resolvedMinSp) {
                val steppedDown = min(currentSizeSp * 0.92f, currentSizeSp - 0.5f)
                val nextSizeSp = max(resolvedMinSp, steppedDown)
                if (nextSizeSp < currentSizeSp) {
                    currentSizeSp = nextSizeSp
                }
            }
        },
        modifier = modifier.onSizeChanged { size ->
            // Re-expand cleanly if container grows (rotation, split-screen resize, foldable unfold).
            if (lastWidthPx in 1 until size.width - 4 && currentSizeSp < resolvedMaxSp) {
                currentSizeSp = resolvedMaxSp
            }
            if (size.width > 0 && abs(size.width - lastWidthPx) > 1) {
                lastWidthPx = size.width
            }
        }
    )
}

/**
 * Intrinsic-measuring 2-slot row that places [left] and [right] side-by-side as equal-width
 * columns when both fit comfortably within [constraints.maxWidth] without crushing content,
 * and stacks them vertically with [gap] spacing otherwise.
 */
@Composable
fun LiveSplitRow(
    modifier: Modifier = Modifier,
    gap: Dp = 12.dp,
    minColumnWidth: Dp = 108.dp,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit
) {
    SubcomposeLayout(modifier = modifier) { constraints ->
        val gapPx = gap.roundToPx()
        val maxWidthPx = constraints.maxWidth
        val hasBounded = constraints.hasBoundedWidth && maxWidthPx != Constraints.Infinity

        val leftMeasurables = subcompose("left", left)
        val rightMeasurables = subcompose("right", right)

        if (!hasBounded) {
            val leftPlaceables = leftMeasurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val rightPlaceables = rightMeasurables.map { it.measure(constraints.copy(minWidth = 0)) }
            val leftW = leftPlaceables.maxOfOrNull { it.width } ?: 0
            val rightW = rightPlaceables.maxOfOrNull { it.width } ?: 0
            val totalW = leftW + gapPx + rightW
            val totalH = max(
                leftPlaceables.maxOfOrNull { it.height } ?: 0,
                rightPlaceables.maxOfOrNull { it.height } ?: 0
            )
            return@SubcomposeLayout layout(totalW, totalH) {
                leftPlaceables.forEach { it.placeRelative(0, 0) }
                rightPlaceables.forEach { it.placeRelative(leftW + gapPx, 0) }
            }
        }

        val halfWidthPx = ((maxWidthPx - gapPx) / 2).coerceAtLeast(0)
        // Scale the readable floor gently with fontScale so accessibility text stacks cleanly.
        val fontScaledFloorPx = (minColumnWidth.toPx() * fontScale.coerceIn(1f, 1.35f)).toInt()

        val leftMinIntrinsic = runCatching {
            leftMeasurables.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0
        }.getOrDefault(0)
        val rightMinIntrinsic = runCatching {
            rightMeasurables.maxOfOrNull { it.minIntrinsicWidth(Constraints.Infinity) } ?: 0
        }.getOrDefault(0)

        val requiredColPx = max(fontScaledFloorPx, max(leftMinIntrinsic, rightMinIntrinsic))
        val placeSideBySide = halfWidthPx >= requiredColPx

        if (placeSideBySide) {
            val colConstraints = Constraints(
                minWidth = halfWidthPx,
                maxWidth = halfWidthPx,
                minHeight = 0,
                maxHeight = constraints.maxHeight
            )
            val leftPlaceables = leftMeasurables.map { it.measure(colConstraints) }
            val rightPlaceables = rightMeasurables.map { it.measure(colConstraints) }
            val rowH = max(
                leftPlaceables.maxOfOrNull { it.height } ?: 0,
                rightPlaceables.maxOfOrNull { it.height } ?: 0
            )
            layout(maxWidthPx, rowH) {
                leftPlaceables.forEach { it.placeRelative(0, 0) }
                rightPlaceables.forEach { it.placeRelative(halfWidthPx + gapPx, 0) }
            }
        } else {
            val stackConstraints = Constraints(
                minWidth = maxWidthPx,
                maxWidth = maxWidthPx,
                minHeight = 0,
                maxHeight = constraints.maxHeight
            )
            val leftPlaceables = leftMeasurables.map { it.measure(stackConstraints) }
            val rightPlaceables = rightMeasurables.map { it.measure(stackConstraints) }
            val leftH = leftPlaceables.maxOfOrNull { it.height } ?: 0
            val rightH = rightPlaceables.maxOfOrNull { it.height } ?: 0
            val totalH = leftH + gapPx + rightH
            layout(maxWidthPx, totalH) {
                leftPlaceables.forEach { it.placeRelative(0, 0) }
                rightPlaceables.forEach { it.placeRelative(0, leftH + gapPx) }
            }
        }
    }
}
