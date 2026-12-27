package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Self-adapting single-line text that steps font size down in 0.5.sp increments
 * down to [minFontSize] whenever the rendered text would overflow horizontally,
 * ensuring titles, headings, and compact badges stay legible with zero ellipsis truncation.
 */
@Composable
fun AutoFitSingleLineText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxFontSize: TextUnit = if (style.fontSize.isSpecified) style.fontSize else 14.sp,
    minFontSize: TextUnit = 9.sp,
    stepSp: Float = 0.5f,
    contentAlignment: Alignment = Alignment.CenterStart
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        val availableWidth = maxWidth
        var currentSizeSp by remember(
            text,
            availableWidth,
            maxFontSize,
            minFontSize,
            style.fontFamily,
            style.letterSpacing,
            fontWeight,
            fontScale
        ) {
            mutableStateOf(maxFontSize.value)
        }
        var readyToDraw by remember(
            text,
            availableWidth,
            maxFontSize,
            minFontSize,
            style.fontFamily,
            style.letterSpacing,
            fontWeight,
            fontScale
        ) {
            mutableStateOf(false)
        }

        val resolvedSize = currentSizeSp.coerceAtLeast(minFontSize.value).sp
        val resolvedLineHeight = if (style.lineHeight.isSpecified && maxFontSize.value > 0f) {
            (style.lineHeight.value * (currentSizeSp / maxFontSize.value))
                .coerceAtLeast(currentSizeSp * 1.12f)
                .sp
        } else {
            (currentSizeSp * 1.18f).sp
        }

        Text(
            text = text,
            color = color,
            style = style.copy(
                fontSize = resolvedSize,
                lineHeight = resolvedLineHeight,
                fontWeight = fontWeight ?: style.fontWeight
            ),
            textAlign = textAlign,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            onTextLayout = { layoutResult ->
                if ((layoutResult.didOverflowWidth || layoutResult.hasVisualOverflow) &&
                    currentSizeSp > minFontSize.value
                ) {
                    currentSizeSp = (currentSizeSp - stepSp).coerceAtLeast(minFontSize.value)
                } else {
                    readyToDraw = true
                }
            },
            modifier = Modifier.drawWithContent {
                if (readyToDraw || currentSizeSp <= minFontSize.value) {
                    drawContent()
                }
            }
        )
    }
}
