package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.DashaNode
import com.example.ui.BilingualStrings
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.t
import com.example.ui.DashaUiState
import com.example.ui.FlatDashaRow
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.cardHairlineBorder
import com.example.ui.theme.grahaPillPalette
import com.example.ui.theme.jyotishFilledTextFieldColors
import java.util.Locale

/**
 * Pure VisualTransformation that renders up to 8 raw digits ("11032010") as "11/03/2010"
 * with an exact, monotonic bidirectional OffsetMapping so typing and backspacing across
 * slashes never jumps or sticks the cursor.
 */
class DateMaskVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(8)
        val out = buildString(10) {
            for (i in raw.indices) {
                append(raw[i])
                if ((i == 1 || i == 3) && i < raw.lastIndex) {
                    append('/')
                }
            }
        }
        val rawLen = raw.length
        val outLen = out.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val mapped = when {
                    offset <= 2 -> offset
                    offset <= 4 -> offset + 1
                    else -> offset + 2
                }
                return mapped.coerceIn(0, outLen)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val mapped = when {
                    offset <= 2 -> offset
                    offset <= 5 -> offset - 1
                    else -> offset - 2
                }
                return mapped.coerceIn(0, rawLen)
            }
        }
        return TransformedText(AnnotatedString(out), offsetMapping)
    }
}

/**
 * Top-level LazyColumn header card for Vimshottari Dasha.
 * Raw DD/MM/YYYY digits stay strictly local in rememberSaveable inside DashaLookupInputBar
 * so typing never triggers ViewModel emissions or recomposes any other section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VimshottariDashaHeaderCard(
    state: DashaUiState,
    isSpotlightEnabled: Boolean,
    lang: AppLanguage,
    onToggleSpotlight: () -> Unit,
    onJumpToCurrent: () -> Unit,
    onLookupSubmit: (String) -> Unit,
    onClearLookup: () -> Unit,
    onClearError: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val bal = state.dashaTree.balanceAtBirth
    val capsSpacing = if (lang == AppLanguage.EN) 0.25.sp else 0.sp

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = colors.cardHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vimshottari_dasha_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Title + ACTIVE NOW pill
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = caps(lang, "Vimshottari Dasha Tree", "விம்ஷோத்தரி தசை"),
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = capsSpacing),
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accentGold.copy(alpha = 0.16f),
                    border = BorderStroke(0.9.dp, colors.accentGold.copy(alpha = 0.6f)),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = caps(lang, "Active Now", "நடப்பு"),
                        fontSize = 9.5.sp,
                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentGold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Precomputed Current Active Mahadasha -> Bhukti -> Antaram line
            state.currentActivePath?.let { path ->
                val activeChainText = if (lang == AppLanguage.TA) {
                    "[ ${path.maha.lord.taName} → ${path.bhukti.lord.taName} → ${path.antaram.lord.taName} ]"
                } else {
                    "[ ${path.maha.lord.enName.uppercase(Locale.US)} → ${path.bhukti.lord.enName.uppercase(Locale.US)} → ${path.antaram.lord.enName.uppercase(Locale.US)} ]"
                }
                Text(
                    text = activeChainText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colors.accentGold,
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .testTag("dasha_current_active_chain")
                )
            }

            // Action Controls Row: D1 SPOTLIGHT + Jump to Current Dasha
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Compact D1 SPOTLIGHT toggle chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSpotlightEnabled) colors.accentGold else colors.elevated,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSpotlightEnabled) colors.accentGold else colors.accentGold.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleSpotlight)
                        .testTag("d1_spotlight_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isSpotlightEnabled) colors.onAccentPrimary else colors.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = caps(lang, "D1 Spotlight", "தசா ஒளிர்வு"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = if (lang == AppLanguage.EN) 0.65.sp else 0.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSpotlightEnabled) colors.onAccentPrimary else colors.accentGold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.elevated,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onJumpToCurrent)
                        .testTag("jump_current_dasha_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = t(lang, "Jump to Current Dasha", "நடப்பு தசைக்கு செல்"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Active Lookup Summary Chip — clean wrapping layout so all 3 planets are NEVER truncated
            if (state.dashaLookupSummary != null) {
                val sum = state.dashaLookupSummary
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.17f else 0.12f),
                    border = BorderStroke(1.1.dp, colors.accentGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dasha_lookup_summary_badge")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            state.targetLookupDateLabel?.let { dateStr ->
                                Text(
                                    text = "$dateStr:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentGold
                                )
                            }
                            Text(
                                text = "[ ${sum.maha.lord.displayName(lang)} → ${sum.bhukti.lord.displayName(lang)} → ${sum.antaram.lord.displayName(lang)} ]",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onClearLookup)
                                .testTag("clear_dasha_lookup_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear date lookup",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Isolated Local-State DD/MM/YYYY Input + GO Button
            DashaLookupInputBar(
                resetToken = state.lookupResetToken,
                hasError = state.dashaLookupError != null,
                lang = lang,
                onClearError = onClearError,
                onSubmitDigits = onLookupSubmit
            )

            if (state.dashaLookupError != null) {
                Text(
                    text = state.dashaLookupError,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFEF4444)
                )
            }

            // Birth Nakshatra & Balance at Birth Metadata Banner (clean borderless elevated tile)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.elevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    val stacked = maxWidth < 210.dp
                    val balanceText = if (lang == AppLanguage.TA) {
                        "${bal.lord.taName}: ${bal.years}ஆ ${bal.months}மா ${bal.days}நா"
                    } else {
                        "${bal.lord.enName}: ${bal.years}y ${bal.months}m ${bal.days}d"
                    }
                    val nakshatraText = "${state.dashaTree.birthNakshatra.name(lang)}-${state.dashaTree.birthPada}"
                    if (stacked) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AutoFitSingleLineText(
                                    text = caps(lang, "Birth Nakshatra", "ஜென்ம நட்சத்திரம்"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                    maxFontSize = 11.sp,
                                    minFontSize = 8.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AutoFitSingleLineText(
                                    text = nakshatraText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxFontSize = 14.sp,
                                    minFontSize = 9.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AutoFitSingleLineText(
                                    text = caps(lang, "Balance at Birth", "ஜென்ம தசை இருப்பு"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                    maxFontSize = 11.sp,
                                    minFontSize = 8.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AutoFitSingleLineText(
                                    text = balanceText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxFontSize = 14.sp,
                                    minFontSize = 9.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AutoFitSingleLineText(
                                    text = caps(lang, "Birth Nakshatra", "ஜென்ம நட்சத்திரம்"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                    maxFontSize = 11.sp,
                                    minFontSize = 8.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AutoFitSingleLineText(
                                    text = nakshatraText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxFontSize = 14.sp,
                                    minFontSize = 9.5.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AutoFitSingleLineText(
                                    text = caps(lang, "Balance at Birth", "ஜென்ம தசை இருப்பு"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.End,
                                    maxFontSize = 11.sp,
                                    minFontSize = 8.5.sp,
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AutoFitSingleLineText(
                                    text = balanceText,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    maxFontSize = 14.sp,
                                    minFontSize = 9.5.sp,
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Isolated compact TextField scope: stores ONLY raw digits (0..8) in rememberSaveable.
 * Typing only recomposes this single row until Go / IME Done is triggered.
 */
@Composable
private fun DashaLookupInputBar(
    resetToken: Int,
    hasError: Boolean,
    lang: AppLanguage,
    onClearError: () -> Unit,
    onSubmitDigits: (String) -> Unit
) {
    val colors = LocalJyotishColors.current
    val dateMask = remember { DateMaskVisualTransformation() }
    val capsSpacing = if (lang == AppLanguage.EN) 0.6.sp else 0.sp
    var rawDigits by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(resetToken) {
        if (resetToken > 0) {
            rawDigits = ""
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedTextField(
            value = rawDigits,
            onValueChange = { incoming ->
                val clean = incoming.filter { it in '0'..'9' }.take(8)
                if (clean != rawDigits) {
                    rawDigits = clean
                    if (hasError) onClearError()
                }
            },
            placeholder = {
                Text(
                    text = "DD/MM/YYYY",
                    fontSize = 12.sp,
                    color = colors.textSecondary.copy(alpha = 0.7f)
                )
            },
            singleLine = true,
            isError = hasError,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = dateMask,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Go
            ),
            keyboardActions = KeyboardActions(
                onGo = { onSubmitDigits(rawDigits) },
                onDone = { onSubmitDigits(rawDigits) }
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            colors = jyotishFilledTextFieldColors(colors),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("dasha_date_input")
        )

        Spacer(Modifier.width(8.dp))

        Button(
            onClick = { onSubmitDigits(rawDigits) },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accentGold),
            modifier = Modifier
                .height(50.dp)
                .testTag("dasha_go_button")
        ) {
            Text(
                text = caps(lang, "Go", "செல்"),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = capsSpacing),
                fontWeight = FontWeight.Bold,
                color = colors.onAccentPrimary
            )
        }
    }
}

/**
 * Virtualized flat row item rendered directly in the top-level LazyColumn.
 * Zero DateFormat calls, zero animateColorAsState allocations, full multi-level custom date highlight.
 */
@Composable
fun DashaFlatRowItem(
    row: FlatDashaRow,
    lang: AppLanguage,
    onToggleNode: (DashaNode) -> Unit
) {
    val colors = LocalJyotishColors.current
    val planetColor = Color(row.lord.badgeColorHex)
    val indentDp = ((row.level - 1) * 16).dp
    val isHighlighted = row.isLookupMatch || row.isFocusHighlight || row.isActiveNow

    val containerColor = when {
        row.isLookupMatch -> colors.accentGold.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
        row.isFocusHighlight -> colors.accentGold.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
        row.isActiveNow -> colors.accentGold.copy(alpha = if (colors.isDark) 0.10f else 0.07f)
        row.level == 1 -> colors.card
        else -> colors.elevated
    }
    val borderStroke = when {
        row.isLookupMatch || row.isFocusHighlight -> BorderStroke(1.dp, colors.accentGold)
        row.isActiveNow -> BorderStroke(0.8.dp, colors.accentGold.copy(alpha = 0.45f))
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentDp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = row.canExpand) { onToggleNode(row.node) }
            .testTag("dasha_row_${row.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Subtle 1.5.dp left accent bar for nested / expanded sub-levels
            if (row.level > 1 || row.isExpanded) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(
                            if (isHighlighted) colors.accentGold
                            else planetColor.copy(alpha = 0.65f)
                        )
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Line 1: [7.dp Dot] + Planet Name + Level Label + optional Target Date pill on left, Chevron on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(planetColor)
                        )

                        Text(
                            text = row.lord.displayName(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )

                        Text(
                            text = BilingualStrings.dashaLevelName(lang, row.level),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        // Compact inline Target Date Pill Badge on matching Maha / Bhukti / Antaram / Sookshma / Prana cards
                        if (row.isLookupMatch && row.targetLookupDateLabel != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.accentGold,
                                modifier = Modifier.testTag("dasha_lookup_match_pill_${row.id}")
                            ) {
                                Text(
                                    text = row.targetLookupDateLabel,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onAccentPrimary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (row.isActiveNow) {
                            Text(
                                text = row.progressPercentLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = colors.accentGold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (row.canExpand) {
                        Icon(
                            imageVector = if (row.isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (row.isExpanded) "Collapse" else "Expand",
                            tint = if (row.isLookupMatch) colors.accentGold else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Line 2: Full Start Date – End Date range + compact Y/M/D duration (Levels 1..3 only)
                val durLabel = row.durationLabel(lang)
                val dateLineText = remember(row.dateRangeText, durLabel, row.isLookupMatch, row.isActiveNow, colors) {
                    buildAnnotatedString {
                        append(row.dateRangeText)
                        if (durLabel != null) {
                            withStyle(
                                SpanStyle(
                                    color = colors.textSecondary.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            ) {
                                append("  •  ")
                            }
                            withStyle(
                                SpanStyle(
                                    color = if (row.isLookupMatch || row.isActiveNow) colors.accentGold else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append(durLabel)
                            }
                        }
                    }
                }
                Text(
                    text = dateLineText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isHighlighted) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false
                )

                if (row.isActiveNow) {
                    LinearProgressIndicator(
                        progress = { row.progressFraction },
                        color = colors.accentGold,
                        trackColor = colors.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}
