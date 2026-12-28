package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Compatibility wrapper delegating directly to [LiveFitText] so existing call sites
 * automatically inherit intrinsic-safe measurement, zero ellipsis, and Tamil ligature clearance.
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
    minFontSize: TextUnit = 8.sp,
    stepSp: Float = 0.5f,
    contentAlignment: Alignment = Alignment.CenterStart
) {
    val resolvedAlign = textAlign ?: when (contentAlignment) {
        Alignment.Center, Alignment.TopCenter, Alignment.BottomCenter -> TextAlign.Center
        Alignment.CenterEnd, Alignment.TopEnd, Alignment.BottomEnd -> TextAlign.End
        else -> null
    }
    LiveFitText(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        textAlign = resolvedAlign,
        maxLines = 1,
        maxFontSize = maxFontSize,
        minFontSize = minFontSize
    )
}
