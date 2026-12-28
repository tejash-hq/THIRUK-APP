package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.Graha
import com.example.astro.PlanetaryPosition
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VargaType
import com.example.export.ExportFormat
import com.example.ui.BilingualStrings
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.ChartUiState
import com.example.ui.DashaSpotlightUiState
import com.example.ui.ImmutableList
import com.example.ui.ImmutableMap
import com.example.ui.emptyImmutableList
import com.example.ui.emptyImmutableMap
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.NotoSansTamilFontFamily
import com.example.ui.theme.cardHairlineBorder
import com.example.ui.theme.chartHairlineColor
import com.example.ui.theme.grahaPillPalette

/**
 * Pre-allocated Stroke/PathEffect/CornerRadius cache so zero objects are allocated
 * inside onDraw / drawBehind / drawWithContent during 120 FPS flings.
 */
@Immutable
private data class ChartDrawCache(
    val cellBorderStroke: Stroke,
    val lagnaStrokeWidthPx: Float,
    val drishtiInsetPx: Float,
    val drishtiCornerRadius: CornerRadius,
    val drishtiSourceStroke: Stroke,
    val drishtiTargetStroke: Stroke,
    val transitCornerRadius: CornerRadius,
    val transitDashedStroke: Stroke
)

@Composable
fun SouthIndianChartCard(
    state: ChartUiState,
    activeDrishtiGraha: Graha?,
    dashaSpotlight: DashaSpotlightUiState,
    overlayTransitsOnChart: Boolean,
    overlayByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>>,
    lang: AppLanguage,
    onSelectVarga: (VargaType) -> Unit,
    onToggleDrishti: (Graha) -> Unit,
    onClearDrishti: () -> Unit,
    onClearDashaSpotlight: () -> Unit,
    onOpenSavedProfiles: () -> Unit,
    onShareChart: () -> Unit,
    onRequestExport: (ExportFormat) -> Unit
) {
    val colors = LocalJyotishColors.current
    val density = LocalDensity.current
    val motionTier = LocalMotionTier.current
    var showVargaMenu by remember { mutableStateOf(false) }

    // Cached draw primitives (zero allocations per frame)
    val drawCache = remember(density) {
        with(density) {
            val drishtiDash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            val transitDash = PathEffect.dashPathEffect(floatArrayOf(5f, 3f), 0f)
            ChartDrawCache(
                cellBorderStroke = Stroke(width = 0.9.dp.toPx()),
                lagnaStrokeWidthPx = 1.35.dp.toPx(),
                drishtiInsetPx = 2.dp.toPx(),
                drishtiCornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                drishtiSourceStroke = Stroke(width = 2.2.dp.toPx()),
                drishtiTargetStroke = Stroke(width = 2.dp.toPx(), pathEffect = drishtiDash),
                transitCornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                transitDashedStroke = Stroke(width = 0.9.dp.toPx(), pathEffect = transitDash)
            )
        }
    }

    val bodiesByRasi = state.vargaBodiesByRasi
    val lagnaRasiIndex = state.vargaLagnaRasiIndex

    // D1-only Gochara transit overlay
    val transitsByRasi: ImmutableMap<Int, ImmutableList<PlanetaryPosition>> =
        if (state.selectedVarga == VargaType.D1 && overlayTransitsOnChart) overlayByRasi else emptyImmutableMap()
    val emptyPosList = remember { emptyImmutableList<PlanetaryPosition>() }

    // D1-only Drishti & Active Dasha Spotlight (mutually exclusive)
    val activeDrishti = if (state.selectedVarga == VargaType.D1) activeDrishtiGraha else null
    val activeSpotlight = if (state.selectedVarga == VargaType.D1 && activeDrishti == null && dashaSpotlight.isEnabled) {
        dashaSpotlight
    } else {
        null
    }
    val drishtiSourceRasi = remember(activeDrishti, state.chart) {
        activeDrishti?.let { state.chart.byGraha[it]?.rasiIndex }
    }
    val drishtiTargetRasis = remember(activeDrishti, drishtiSourceRasi) {
        if (activeDrishti != null && drishtiSourceRasi != null) {
            VargaAndDignityEngine.aspectedRasis(activeDrishti, drishtiSourceRasi)
        } else {
            emptySet()
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = colors.cardHairlineBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active Profile Name Banner (borderless luxury tinted strip)
            if (!state.activeProfileName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Active Profile",
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        AutoFitSingleLineText(
                            text = state.activeProfileName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxFontSize = 16.sp,
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            // Chart Header Action Bar: Varga Selector + Saved Charts + Share + PNG + PDF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.elevated,
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("varga_dropdown")
                            .clip(RoundedCornerShape(10.dp))
                            .tactileClickable { showVargaMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.selectedVarga.title(lang),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Divisional Chart",
                                tint = colors.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showVargaMenu,
                        onDismissRequest = { showVargaMenu = false },
                        containerColor = colors.card,
                        modifier = Modifier.height(340.dp)
                    ) {
                        VargaType.entries.forEach { v ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = v.title(lang),
                                        fontWeight = if (v == state.selectedVarga) FontWeight.Bold else FontWeight.Normal,
                                        color = if (v == state.selectedVarga) colors.accentGold else colors.textPrimary
                                    )
                                },
                                onClick = {
                                    showVargaMenu = false
                                    onSelectVarga(v)
                                }
                            )
                        }
                    }
                }

                ChartHeaderActionChip(
                    icon = Icons.Default.Bookmark,
                    label = t(lang, "Saved", "சேமித்தவை") +
                        if (state.savedProfiles.isNotEmpty()) " (${state.savedProfiles.size})" else "",
                    testTag = "saved_charts_button",
                    onClick = onOpenSavedProfiles
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.Share,
                    label = t(lang, "Share", "பகிர்"),
                    testTag = "share_chart_button",
                    onClick = onShareChart
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.Image,
                    label = t(lang, "Export PNG", "PNG"),
                    testTag = "export_png_button",
                    isLoading = state.isExporting,
                    onClick = { onRequestExport(ExportFormat.PNG) }
                )

                ChartHeaderActionChip(
                    icon = Icons.Default.PictureAsPdf,
                    label = t(lang, "Export PDF", "PDF"),
                    testTag = "export_pdf_button",
                    isLoading = state.isExporting,
                    onClick = { onRequestExport(ExportFormat.PDF) }
                )
            }

            // Strict 1:1 Square South Indian 4x4 Fixed Clockwise Rasi Grid (edge-to-edge 6.dp framing & GPU-cached)
            val adaptiveMaxChartSide = minOf(
                560.dp,
                (LocalConfiguration.current.screenHeightDp.dp - 132.dp).coerceAtLeast(240.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
            Box(
                modifier = Modifier
                    .widthIn(max = adaptiveMaxChartSide)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.2.dp, colors.accentGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .background(if (colors.isDark) Color(0xFF070A12) else colors.background)
                    .testTag("south_indian_rasi_grid")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Row 0: Pisces(11), Aries(0), Taurus(1), Gemini(2)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[0][col]
                            key(rasiIdx) {
                                RasiCell(
                                    rasiIndex = rasiIdx,
                                    lagnaRasiIndex = lagnaRasiIndex,
                                    selectedVarga = state.selectedVarga,
                                    bodies = bodiesByRasi[rasiIdx] ?: emptyPosList,
                                    transitBodies = transitsByRasi[rasiIdx] ?: emptyPosList,
                                    isLagna = rasiIdx == lagnaRasiIndex,
                                    activeDrishti = activeDrishti,
                                    activeSpotlight = activeSpotlight,
                                    isDrishtiSource = drishtiSourceRasi == rasiIdx,
                                    isDrishtiTarget = rasiIdx in drishtiTargetRasis,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onTapGraha = onToggleDrishti,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }

                    // Middle 2 Rows: Col 0 (Aquarius 10, Capricorn 9) | Center 2x2 Courtyard | Col 3 (Cancer 3, Leo 4)
                    Row(modifier = Modifier.weight(2f).fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            RasiCell(
                                rasiIndex = 10,
                                lagnaRasiIndex = lagnaRasiIndex,
                                selectedVarga = state.selectedVarga,
                                bodies = bodiesByRasi[10] ?: emptyPosList,
                                transitBodies = transitsByRasi[10] ?: emptyPosList,
                                isLagna = 10 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 10,
                                isDrishtiTarget = 10 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RasiCell(
                                rasiIndex = 9,
                                lagnaRasiIndex = lagnaRasiIndex,
                                selectedVarga = state.selectedVarga,
                                bodies = bodiesByRasi[9] ?: emptyPosList,
                                transitBodies = transitsByRasi[9] ?: emptyPosList,
                                isLagna = 9 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 9,
                                isDrishtiTarget = 9 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }

                        // Center 2x2 Courtyard (Zero-Resize Floating Drishti OR Dasha Spotlight Indicator)
                        val hasTopFloatingPill = activeDrishti != null || activeSpotlight != null
                        Box(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .background(colors.elevated.copy(alpha = 0.78f))
                                .border(0.9.dp, if (colors.isDark) Color(0xFF263248) else colors.border)
                                .clickable(enabled = hasTopFloatingPill) {
                                    if (activeDrishti != null) onClearDrishti() else onClearDashaSpotlight()
                                }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("chart_center_courtyard")
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveFitText(
                                    text = state.selectedVarga.title(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasTopFloatingPill) Color.Transparent else colors.accentGold,
                                    textAlign = TextAlign.Center,
                                    maxFontSize = 14.sp,
                                    minFontSize = 8.5.sp,
                                    lang = lang
                                )
                                Text(
                                    text = state.courtyardDateTimeText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = state.cityName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (lang == AppLanguage.TA) state.ayanamsa.taShort else state.ayanamsa.enShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (state.selectedVarga == VargaType.D1 && !hasTopFloatingPill) {
                                    Text(
                                        text = t(lang, "Tap a Graha for Drishti", "பார்வைக்கு கிரகத்தைத் தொடவும்"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary.copy(alpha = 0.72f),
                                        fontSize = 9.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Floating Zero-Resize Top Pill: Drishti
                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeDrishti != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 2.dp)
                            ) {
                                activeDrishti?.let { g ->
                                    val pillPal = grahaPillPalette(g, colors.isDark)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.card,
                                        border = BorderStroke(0.8.dp, pillPal.border.copy(alpha = 0.75f)),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .testTag("drishti_clear_pill")
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(onClick = onClearDrishti)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(g.badgeColor)
                                            )
                                            LiveFitText(
                                                text = "${g.displayName(lang)} ${t(lang, "Drishti", "பார்வை")}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (lang == AppLanguage.TA) 10.sp else 10.5.sp
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                color = pillPal.content,
                                                maxFontSize = if (lang == AppLanguage.TA) 10.sp else 10.5.sp,
                                                minFontSize = 7.sp,
                                                maxLines = 2,
                                                lang = lang,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Drishti",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Floating Zero-Resize Top Pill: D1 Active Dasha Spotlight (MD-BD Axis Relation)
                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeSpotlight != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 2.dp)
                            ) {
                                activeSpotlight?.let { spot ->
                                    val relCol = Color(spot.relationColorHex)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.card,
                                        border = BorderStroke(1.2.dp, relCol.copy(alpha = 0.85f)),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier
                                            .testTag("dasha_spotlight_courtyard_pill")
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(onClick = onClearDashaSpotlight)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            LiveFitText(
                                                text = spot.relationLabel(lang),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = if (lang == AppLanguage.TA) 9.sp else 9.5.sp,
                                                    letterSpacing = if (lang == AppLanguage.EN) 0.5.sp else 0.sp
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = relCol,
                                                maxFontSize = if (lang == AppLanguage.TA) 9.sp else 9.5.sp,
                                                minFontSize = 7.sp,
                                                lang = lang,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear Dasha Spotlight",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Column (Cancer 3 on top, Leo 4 on bottom)
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            RasiCell(
                                rasiIndex = 3,
                                lagnaRasiIndex = lagnaRasiIndex,
                                selectedVarga = state.selectedVarga,
                                bodies = bodiesByRasi[3] ?: emptyPosList,
                                transitBodies = transitsByRasi[3] ?: emptyPosList,
                                isLagna = 3 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 3,
                                isDrishtiTarget = 3 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            RasiCell(
                                rasiIndex = 4,
                                lagnaRasiIndex = lagnaRasiIndex,
                                selectedVarga = state.selectedVarga,
                                bodies = bodiesByRasi[4] ?: emptyPosList,
                                transitBodies = transitsByRasi[4] ?: emptyPosList,
                                isLagna = 4 == lagnaRasiIndex,
                                activeDrishti = activeDrishti,
                                activeSpotlight = activeSpotlight,
                                isDrishtiSource = drishtiSourceRasi == 4,
                                isDrishtiTarget = 4 in drishtiTargetRasis,
                                drawCache = drawCache,
                                lang = lang,
                                onTapGraha = onToggleDrishti,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        }
                    }

                    // Row 3 (Bottom L->R): Sagittarius(8), Scorpio(7), Libra(6), Virgo(5)
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (col in 0..3) {
                            val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[3][col]
                            key(rasiIdx) {
                                RasiCell(
                                    rasiIndex = rasiIdx,
                                    lagnaRasiIndex = lagnaRasiIndex,
                                    selectedVarga = state.selectedVarga,
                                    bodies = bodiesByRasi[rasiIdx] ?: emptyPosList,
                                    transitBodies = transitsByRasi[rasiIdx] ?: emptyPosList,
                                    isLagna = rasiIdx == lagnaRasiIndex,
                                    activeDrishti = activeDrishti,
                                    activeSpotlight = activeSpotlight,
                                    isDrishtiSource = drishtiSourceRasi == rasiIdx,
                                    isDrishtiTarget = rasiIdx in drishtiTargetRasis,
                                    drawCache = drawCache,
                                    lang = lang,
                                    onTapGraha = onToggleDrishti,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                // Optical Drishti Sightline Sweep (MotionTier.FULL only; clipped outside 2x2 center courtyard)
                if (motionTier == MotionTier.FULL &&
                    activeDrishti != null &&
                    drishtiSourceRasi != null &&
                    drishtiTargetRasis.isNotEmpty()
                ) {
                    val rasiCoords = remember {
                        Array(12) { Pair(0, 0) }.also { table ->
                            for (r in 0..3) {
                                for (c in 0..3) {
                                    val idx = AstroConstants.SOUTH_INDIAN_GRID[r][c]
                                    if (idx in 0..11) table[idx] = Pair(r, c)
                                }
                            }
                        }
                    }
                    val beamDash = remember(density) {
                        with(density) { PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f) }
                    }
                    val beamProgress = remember(activeDrishti, drishtiSourceRasi) { Animatable(0f) }
                    LaunchedEffect(activeDrishti, drishtiSourceRasi) {
                        beamProgress.snapTo(0f)
                        beamProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                        )
                    }
                    val beamColor = activeDrishti.badgeColor.copy(alpha = 0.30f)
                    val dotColor = activeDrishti.badgeColor.copy(alpha = 0.55f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = beamProgress.value
                        if (p <= 0.005f) return@Canvas
                        val cellW = size.width / 4f
                        val cellH = size.height / 4f
                        val (srcRow, srcCol) = rasiCoords[drishtiSourceRasi]
                        val start = Offset((srcCol + 0.5f) * cellW, (srcRow + 0.5f) * cellH)
                        val strokePx = 1.1.dp.toPx()
                        val dotRadiusPx = 3.dp.toPx() * (0.4f + 0.6f * p)
                        clipRect(
                            left = cellW,
                            top = cellH,
                            right = cellW * 3f,
                            bottom = cellH * 3f,
                            clipOp = ClipOp.Difference
                        ) {
                            drishtiTargetRasis.forEach { targetRasi ->
                                if (targetRasi in 0..11) {
                                    val (tgtRow, tgtCol) = rasiCoords[targetRasi]
                                    val target = Offset((tgtCol + 0.5f) * cellW, (tgtRow + 0.5f) * cellH)
                                    val end = lerpOffset(start, target, p)
                                    drawLine(
                                        color = beamColor,
                                        start = start,
                                        end = end,
                                        strokeWidth = strokePx,
                                        cap = StrokeCap.Round,
                                        pathEffect = beamDash
                                    )
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotRadiusPx,
                                        center = end
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RasiCell(
    rasiIndex: Int,
    lagnaRasiIndex: Int,
    selectedVarga: VargaType,
    bodies: ImmutableList<PlanetaryPosition>,
    transitBodies: ImmutableList<PlanetaryPosition>,
    isLagna: Boolean,
    activeDrishti: Graha?,
    activeSpotlight: DashaSpotlightUiState?,
    isDrishtiSource: Boolean,
    isDrishtiTarget: Boolean,
    drawCache: ChartDrawCache,
    lang: AppLanguage,
    onTapGraha: (Graha) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val motionTier = LocalMotionTier.current
    val drishtiColor = activeDrishti?.badgeColor ?: colors.accentGold
    val isDrishtiHighlighted = isDrishtiSource || isDrishtiTarget
    val targetDrishtiAlpha = if (isDrishtiHighlighted) 1f else 0f
    val drishtiRingAlphaState = if (motionTier == MotionTier.OFF) {
        null
    } else {
        animateFloatAsState(
            targetValue = targetDrishtiAlpha,
            animationSpec = tween(
                durationMillis = if (motionTier == MotionTier.FULL) 150 else 100,
                easing = FastOutSlowInEasing
            ),
            label = "drishtiRingAlpha"
        )
    }
    var lastDrishtiColor by remember { mutableStateOf(drishtiColor) }
    var lastDrishtiWasSource by remember { mutableStateOf(isDrishtiSource) }
    if (isDrishtiHighlighted) {
        lastDrishtiColor = drishtiColor
        lastDrishtiWasSource = isDrishtiSource
    }
    val isDimmed = activeDrishti != null && !isDrishtiSource && !isDrishtiTarget
    val dimFactor = if (isDimmed) 0.7f else 1f

    val isMdOwned = activeSpotlight != null && rasiIndex in activeSpotlight.mdOwnedRasis.set
    val isBdOwned = activeSpotlight != null && rasiIndex in activeSpotlight.bdOwnedRasis.set

    val rawHairline = if (colors.isDark) Color(0xFF263248) else colors.border
    val cellHairline = if (isDimmed) rawHairline.copy(alpha = rawHairline.alpha * dimFactor) else rawHairline
    val lagnaStrokeCol = if (isDimmed) colors.lagnaStroke.copy(alpha = colors.lagnaStroke.alpha * dimFactor) else colors.lagnaStroke
    val cellBg = when {
        isDrishtiSource -> drishtiColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
        isDrishtiTarget -> drishtiColor.copy(alpha = if (colors.isDark) 0.12f else 0.08f)
        isMdOwned -> colors.accentGold.copy(alpha = (if (colors.isDark) 0.11f else 0.06f) * dimFactor)
        isBdOwned -> colors.textPrimary.copy(alpha = (if (colors.isDark) 0.07f else 0.04f) * dimFactor)
        else -> {
            val baseBg = if (colors.isDark) Color(0xFF070A12) else colors.card
            if (isDimmed) baseBg.copy(alpha = dimFactor) else baseBg
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .background(cellBg)
            .drawBehind {
                drawRect(
                    color = cellHairline,
                    style = drawCache.cellBorderStroke
                )
                if (isLagna) {
                    val d1 = size.minDimension * 0.22f
                    val d2 = size.minDimension * 0.34f
                    drawLine(lagnaStrokeCol, Offset(0f, d1), Offset(d1, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                    drawLine(lagnaStrokeCol, Offset(0f, d2), Offset(d2, 0f), strokeWidth = drawCache.lagnaStrokeWidthPx)
                }
            }
            .drawWithContent {
                drawContent()
                val ringAlpha = drishtiRingAlphaState?.value ?: targetDrishtiAlpha
                if (ringAlpha > 0.005f) {
                    val inset = drawCache.drishtiInsetPx
                    drawRoundRect(
                        color = lastDrishtiColor.copy(alpha = ringAlpha),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = drawCache.drishtiCornerRadius,
                        style = if (lastDrishtiWasSource) drawCache.drishtiSourceStroke else drawCache.drishtiTargetStroke
                    )
                }
            }
    ) {
        val cellWidthDp = maxWidth
        val isUltraCompactCell = cellWidthDp < 60.dp
        val isCompactCell = cellWidthDp < 72.dp
        val cellPad = when {
            isUltraCompactCell -> 3.dp
            isCompactCell -> 4.dp
            else -> 6.dp
        }
        val cornerScale = (maxWidth.value / 82f).coerceIn(0.78f, 1.15f)
        Box(modifier = Modifier.fillMaxSize().padding(cellPad)) {
        // House number (1–12) anchored at bottom-left, followed by MD/BD ownership dots when D1 Spotlight is active
        val houseNumber = ((rasiIndex - lagnaRasiIndex + 12) % 12) + 1
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = houseNumber.toString(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = (8f * cornerScale).coerceIn(6.5f, 9.5f).sp,
                    lineHeight = (9f * cornerScale).coerceIn(8f, 11f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textSecondary.copy(alpha = 0.78f * dimFactor),
                maxLines = 1,
                softWrap = false
            )
            if (isMdOwned) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isDimmed) colors.accentGold.copy(alpha = dimFactor) else colors.accentGold)
                )
            }
            if (isBdOwned) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isDimmed) colors.textSecondary.copy(alpha = dimFactor) else colors.textSecondary)
                )
            }
        }

        Text(
            text = capsIfEn(lang, AstroConstants.RASIS[rasiIndex].shortName(lang)),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = if (lang == AppLanguage.TA) NotoSansTamilFontFamily else MaterialTheme.typography.titleSmall.fontFamily,
                fontSize = ((if (lang == AppLanguage.TA) 7.5f else 8f) * cornerScale).coerceIn(6.5f, 9.5f).sp,
                lineHeight = ((if (lang == AppLanguage.TA) 11.5f else 9.5f) * cornerScale).coerceIn(8.5f, 13.5f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (lang == AppLanguage.EN) 0.45.sp else 0.sp
            ),
            color = colors.textSecondary.copy(alpha = 0.85f * dimFactor),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.TopEnd)
        )

        val count = bodies.size
        val baseFontSize = when {
            count <= 1 -> 12.sp
            count == 2 -> 10.5.sp
            count <= 4 -> 9.sp
            else -> 8.sp
        }
        val fontSize = when {
            isUltraCompactCell -> (baseFontSize.value * 0.76f).coerceAtLeast(6.5f).sp
            isCompactCell -> (baseFontSize.value - 1f).coerceAtLeast(7f).sp
            cellWidthDp > 96.dp -> (baseFontSize.value * 1.12f).coerceAtMost(14f).sp
            else -> baseFontSize
        }
        val baseHPad = when {
            count <= 1 -> 7.dp
            count == 2 -> 5.dp
            else -> 3.5.dp
        }
        val baseVPad = when {
            count <= 1 -> 4.dp
            count == 2 -> 2.5.dp
            else -> 1.5.dp
        }
        val hPad = when {
            isUltraCompactCell -> (baseHPad - 2.dp).coerceAtLeast(1.5.dp)
            isCompactCell -> (baseHPad - 1.dp).coerceAtLeast(2.dp)
            else -> baseHPad
        }
        val vPad = when {
            isUltraCompactCell -> (baseVPad - 1.5.dp).coerceAtLeast(0.5.dp)
            isCompactCell -> (baseVPad - 1.dp).coerceAtLeast(1.dp)
            else -> baseVPad
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val pillGap = if (count <= 2) 4.dp else 2.dp
                val renderPills: @Composable () -> Unit = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(pillGap, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(pillGap, Alignment.CenterVertically)
                    ) {
                        bodies.items.forEach { pos ->
                            key(pos.graha) {
                                val pal = grahaPillPalette(pos.graha, colors.isDark)
                                val isSelectedDrishti = activeDrishti == pos.graha

                                val spotTag = if (activeSpotlight != null) {
                                    buildList(3) {
                                        if (activeSpotlight.mdLord == pos.graha) add(t(lang, "MD", "த"))
                                        if (activeSpotlight.bdLord == pos.graha) add(t(lang, "BD", "பு"))
                                        if (activeSpotlight.adLord == pos.graha) add(t(lang, "AD", "அ"))
                                    }.joinToString("·").takeIf { it.isNotEmpty() }
                                } else {
                                    null
                                }
                                val isSpotlightParticipant = spotTag != null
                                val pillAlpha = (if (activeSpotlight != null && !isSpotlightParticipant) 0.35f else 1f) * dimFactor
                                val spotGlowColor = when {
                                    activeSpotlight?.mdLord == pos.graha -> colors.accentGold
                                    activeSpotlight?.bdLord == pos.graha -> colors.textPrimary.copy(alpha = 0.85f)
                                    else -> Color(0xFF10B981)
                                }
                                val pillShape = RoundedCornerShape(6.dp)
                                val baseJewel = pos.graha.badgeColor
                                val rawPillBg = if (colors.isDark) {
                                    val blendRatio = when {
                                        isSelectedDrishti -> 0.34f
                                        isSpotlightParticipant -> 0.24f
                                        else -> 0.16f
                                    }
                                    lerp(Color(0xFF0B101B), baseJewel, blendRatio)
                                } else {
                                    when {
                                        isSelectedDrishti -> baseJewel.copy(alpha = 0.22f)
                                        isSpotlightParticipant -> spotGlowColor.copy(alpha = 0.14f)
                                        else -> pal.container
                                    }
                                }
                                val rawPillBorderColor = when {
                                    isSpotlightParticipant -> spotGlowColor.copy(alpha = 0.85f)
                                    isSelectedDrishti -> pal.border
                                    else -> pal.border.copy(alpha = if (colors.isDark) 0.72f else 0.65f)
                                }
                                val pillBg = if (pillAlpha < 1f) rawPillBg.copy(alpha = rawPillBg.alpha * pillAlpha) else rawPillBg
                                val pillBorderColor = if (pillAlpha < 1f) rawPillBorderColor.copy(alpha = rawPillBorderColor.alpha * pillAlpha) else rawPillBorderColor
                                val pillTextColor = if (pillAlpha < 1f) pal.content.copy(alpha = pal.content.alpha * pillAlpha) else pal.content
                                val spotTagColor = if (pillAlpha < 1f) spotGlowColor.copy(alpha = spotGlowColor.alpha * pillAlpha) else spotGlowColor

                                val label = pos.graha.shortLabel(lang) +
                                    if (pos.isRetrograde) BilingualStrings.retroShort(lang) else ""
                                Box(
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(pillBg)
                                        .border(
                                            width = if (isSpotlightParticipant || isSelectedDrishti) 1.dp else 0.9.dp,
                                            color = pillBorderColor,
                                            shape = pillShape
                                        )
                                        .tactileClickable(enabled = pos.graha.isPhysicalDrishti) {
                                            onTapGraha(pos.graha)
                                        }
                                        .padding(horizontal = hPad, vertical = vPad)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(if (count <= 2) 3.dp else 2.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = fontSize,
                                                lineHeight = (fontSize.value + 1.5f).sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = pillTextColor,
                                            maxLines = 1
                                        )
                                        if (spotTag != null) {
                                            Text(
                                                text = spotTag,
                                                fontSize = 7.sp,
                                                lineHeight = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = spotTagColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (motionTier == MotionTier.FULL) {
                    Crossfade(
                        targetState = selectedVarga,
                        animationSpec = tween(durationMillis = 135),
                        label = "rasiVargaCrossfade"
                    ) { _ ->
                        renderPills()
                    }
                } else {
                    renderPills()
                }
            }

            val hasTransits = transitBodies.isNotEmpty()
            var lastTransitBodies by remember { mutableStateOf(transitBodies) }
            if (hasTransits) {
                lastTransitBodies = transitBodies
            }
            val targetPresence = if (hasTransits) 1f else 0f
            val overlayPresence = if (motionTier == MotionTier.OFF) {
                null
            } else {
                animateFloatAsState(
                    targetValue = targetPresence,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    label = "transitOverlayPop"
                )
            }
            val currentPresence = overlayPresence?.value ?: targetPresence
            if ((hasTransits || currentPresence > 0.01f) && lastTransitBodies.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.graphicsLayer {
                        val p = overlayPresence?.value ?: targetPresence
                        alpha = p
                        val s = 0.85f + 0.15f * p
                        scaleX = s
                        scaleY = s
                    }
                ) {
                    lastTransitBodies.items.forEach { tPos ->
                        key(tPos.graha) {
                            val tCol = if (isDimmed) tPos.graha.badgeColor.copy(alpha = dimFactor) else tPos.graha.badgeColor
                            val tStrokeCol = tPos.graha.badgeColor.copy(alpha = 0.85f * dimFactor)
                            Box(
                                modifier = Modifier
                                    .drawBehind {
                                        drawRoundRect(
                                            color = tStrokeCol,
                                            cornerRadius = drawCache.transitCornerRadius,
                                            style = drawCache.transitDashedStroke
                                        )
                                    }
                                    .padding(horizontal = 3.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = tPos.graha.transitLabel(lang),
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tCol,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun ChartHeaderActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    isLoading: Boolean = false,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalJyotishColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) colors.accentGold else colors.elevated,
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .tactileClickable(enabled = !isLoading, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = if (isActive) colors.onAccentPrimary else colors.accentGold
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isActive) colors.onAccentPrimary else colors.accentGold,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) colors.onAccentPrimary else colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
