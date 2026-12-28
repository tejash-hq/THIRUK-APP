package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AppLanguage
import com.example.astro.ChandrashtamaInfo
import com.example.astro.DailyTimingCategory
import com.example.astro.DailyTimingSlot
import com.example.astro.HoraSlot
import com.example.astro.PanchangamLimbEntry
import com.example.astro.PanchangamSnapshot
import com.example.astro.TamilCalendarIndicator
import com.example.ui.BilingualStrings.caps
import com.example.ui.BilingualStrings.capsIfEn
import com.example.ui.BilingualStrings.t
import com.example.ui.PanchangamUiState
import com.example.ui.theme.ArrakisDisplayFontFamily
import com.example.ui.theme.DuneTamilFontFamily
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.cardHairlineBorder
import com.example.ui.theme.grahaPillPalette
import java.util.Calendar
import java.util.TimeZone

/**
 * Card 1: Date & City Controls + Tamil Solar Month & Day + Gregorian Header.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PanchangamDateAndCityCard(
    state: PanchangamUiState,
    lang: AppLanguage,
    onStepDay: (Int) -> Unit,
    onToday: () -> Unit,
    onPickDate: (Int, Int, Int) -> Unit,
    onOpenCityPicker: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val motionTier = LocalMotionTier.current
    val density = LocalDensity.current
    val snap = state.snapshot
    var showDatePicker by remember { mutableStateOf(false) }
    var stepDirection by remember { mutableIntStateOf(1) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = colors.cardHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_date_city_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Navigation (< PREV | TODAY | NEXT >) + Calendar Picker
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.elevated,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .tactileClickable {
                            stepDirection = -1
                            onStepDay(-1)
                        }
                        .testTag("panchangam_prev_day_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = t(lang, "Previous day", "முந்தைய நாள்"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = caps(lang, "Prev", "முன்"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .tactileClickable {
                            stepDirection = 0
                            onToday()
                        }
                        .testTag("panchangam_today_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = caps(lang, "Today", "இன்று"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.elevated,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .tactileClickable {
                            stepDirection = 1
                            onStepDay(1)
                        }
                        .testTag("panchangam_next_day_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = caps(lang, "Next", "அடு"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = t(lang, "Next day", "அடுத்த நாள்"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.elevated,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .tactileClickable { showDatePicker = true }
                        .testTag("panchangam_pick_date_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = t(lang, "Pick date", "தேதி தேர்வு"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = caps(lang, "Date", "தேதி"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // City Selector Pill (borderless elevated tile)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.elevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenCityPicker)
                    .testTag("panchangam_city_picker_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = t(lang, "Select location", "இடம் தேர்வு"),
                            tint = colors.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        AutoFitSingleLineText(
                            text = state.cityName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxFontSize = 14.sp,
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.card
                    ) {
                        Text(
                            text = state.utcOffsetDisplayText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Solar Date + Gregorian Date + Weekday Hero Strip (borderless subtle tint)
            if (snap != null) {
                val dateKey = "${snap.date.year}-${snap.date.month}-${snap.date.day}"
                val renderHeroContent: @Composable (PanchangamSnapshot) -> Unit = { s ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = capsIfEn(lang, s.tamilSolarDate.formatted(lang)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.accentGold,
                                maxLines = 2,
                                softWrap = true,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .align(Alignment.CenterVertically)
                            )
                            if (state.isComputing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accentGold
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.card
                                ) {
                                    Text(
                                        text = "${s.weekday(lang)} • ${s.weekdayLord.displayName(lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = s.gregorianDateText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${t(lang, "Sunrise", "சூரிய உதயம்")} ${s.sunriseText}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Normal,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${t(lang, "Sunset", "சூரிய அஸ்தமனம்")} ${s.sunsetText}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Normal,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentGold.copy(alpha = if (colors.isDark) 0.10f else 0.07f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (motionTier) {
                        MotionTier.FULL -> {
                            AnimatedContent(
                                targetState = snap,
                                contentKey = { "${it.date.year}-${it.date.month}-${it.date.day}" },
                                transitionSpec = {
                                    val dir = if (stepDirection < 0) -1 else 1
                                    val slidePx = with(density) { 14.dp.roundToPx() }
                                    (fadeIn(tween(145, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(145, easing = FastOutSlowInEasing)) { dir * slidePx })
                                        .togetherWith(
                                            fadeOut(tween(145, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(145, easing = FastOutSlowInEasing)) { -dir * slidePx }
                                        )
                                        .using(SizeTransform(clip = false))
                                },
                                label = "panchangamHeroDate"
                            ) { targetSnap ->
                                renderHeroContent(targetSnap)
                            }
                        }
                        MotionTier.LITE -> {
                            val latestSnapByKey = remember(dateKey) { snap }
                            Crossfade(
                                targetState = dateKey,
                                animationSpec = tween(durationMillis = 100),
                                label = "panchangamHeroDateLite"
                            ) { _ ->
                                renderHeroContent(latestSnapByKey)
                            }
                        }
                        MotionTier.OFF -> {
                            renderHeroContent(snap)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initUtcMs = remember(state.selectedDate) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(state.selectedDate.year, state.selectedDate.month - 1, state.selectedDate.day, 12, 0, 0)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initUtcMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { ms ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = ms
                            }
                            onPickDate(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(caps(lang, "OK", "சரி"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(caps(lang, "Cancel", "ரத்து"), fontWeight = FontWeight.Bold)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Card 2: Live Running Planetary Hora Banner + Collapsible 24-Hour Day/Night Schedule.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangamLiveHoraBannerCard(
    snapshot: PanchangamSnapshot,
    isExpanded: Boolean,
    lang: AppLanguage,
    onToggleExpanded: () -> Unit
) {
    val colors = LocalJyotishColors.current
    val motionTier = LocalMotionTier.current
    val activeIdx = snapshot.activeHoraIndex
    val activeSlot = activeIdx?.let { snapshot.horas.getOrNull(it) } ?: snapshot.horas.firstOrNull()
    val targetChevronDeg = if (isExpanded) 180f else 0f
    val horaChevronRot = if (motionTier == MotionTier.OFF) {
        null
    } else {
        animateFloatAsState(
            targetValue = targetChevronDeg,
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            label = "horaChevronRotation"
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = colors.cardHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_hora_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .align(Alignment.CenterVertically)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = colors.accentGold,
                        modifier = Modifier.size(18.dp)
                    )
                    AutoFitSingleLineText(
                        text = caps(lang, "Planetary Hora", "கிரக ஓரை"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxFontSize = 16.sp,
                        minFontSize = 10.5.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.elevated,
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .tactileClickable(onClick = onToggleExpanded)
                        .testTag("panchangam_hora_expand_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isExpanded) {
                                caps(lang, "Hide 24H", "24 ஓரை மறை")
                            } else {
                                caps(lang, "24H Schedule", "24 ஓரை அட்டவணை")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentGold
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer { rotationZ = horaChevronRot?.value ?: targetChevronDeg }
                        )
                    }
                }
            }

            // Highlighted Running Hora Banner (or Day's 1st Hora when viewing non-today date)
            if (activeSlot != null) {
                val (_, _, planetDotColor) = grahaPillPalette(activeSlot.lord, colors.isDark)
                val natureCol = activeSlot.natureColor
                val isLiveNow = activeIdx != null

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.elevated,
                    border = if (isLiveNow) BorderStroke(1.2.dp, colors.accentGold) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(planetDotColor)
                            )
                            Text(
                                text = if (isLiveNow) {
                                    "${caps(lang, "Now Running", "தற்போதைய ஓரை")}: ${activeSlot.lord.displayName(lang)} ${t(lang, "Hora", "ஓரை")}"
                                } else {
                                    "${caps(lang, "Sunrise Hora", "உதய ஓரை")}: ${activeSlot.lord.displayName(lang)} ${t(lang, "Hora", "ஓரை")}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 2,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeSlot.timeRangeText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Normal,
                                color = colors.textSecondary,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.card
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(natureCol)
                                    )
                                    Text(
                                        text = activeSlot.nature(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        if (isLiveNow) {
                            val targetHoraProgress = snapshot.activeHoraProgress.coerceIn(0f, 1f)
                            val displayedHoraProgress = if (motionTier == MotionTier.FULL) {
                                val anim by animateFloatAsState(
                                    targetValue = targetHoraProgress,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                    label = "horaProgressSweep"
                                )
                                anim
                            } else {
                                targetHoraProgress
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { displayedHoraProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = colors.accentGold,
                                    trackColor = colors.border.copy(alpha = 0.55f)
                                )
                                Text(
                                    text = "${(snapshot.activeHoraProgress * 100f).toInt()}% ${t(lang, "elapsed • Hora #${activeSlot.index}/24", "கடந்தது • ஓரை #${activeSlot.index}/24")}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible 24-Row Day/Night Schedule
            val renderSchedule: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)

                    // Day Horas (1..12)
                    HoraSectionHeader(
                        isDay = true,
                        title = caps(lang, "Day Horas (Sunrise → Sunset)", "பகல் ஓரைகள் (உதயம் → அஸ்தமனம்)"),
                        lang = lang
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        snapshot.horas.take(12).forEachIndexed { idx, slot ->
                            HoraScheduleRow(
                                slot = slot,
                                isActive = activeIdx == idx,
                                lang = lang
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Night Horas (13..24)
                    HoraSectionHeader(
                        isDay = false,
                        title = caps(lang, "Night Horas (Sunset → Next Sunrise)", "இரவு ஓரைகள் (அஸ்தமனம் → அடுத்த உதயம்)"),
                        lang = lang
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        snapshot.horas.drop(12).forEachIndexed { offset, slot ->
                            val globalIdx = 12 + offset
                            HoraScheduleRow(
                                slot = slot,
                                isActive = activeIdx == globalIdx,
                                lang = lang
                            )
                        }
                    }
                }
            }
            when (motionTier) {
                MotionTier.FULL -> {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn(tween(150)) + expandVertically(tween(175, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(100)) + shrinkVertically(tween(140, easing = FastOutSlowInEasing))
                    ) {
                        renderSchedule()
                    }
                }
                MotionTier.LITE -> {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn(tween(110)),
                        exit = fadeOut(tween(80))
                    ) {
                        renderSchedule()
                    }
                }
                MotionTier.OFF -> {
                    if (isExpanded) {
                        renderSchedule()
                    }
                }
            }
        }
    }
}

@Composable
private fun HoraSectionHeader(isDay: Boolean, title: String, lang: AppLanguage) {
    val colors = LocalJyotishColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay,
            contentDescription = null,
            tint = if (isDay) colors.accentGold else colors.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun HoraScheduleRow(
    slot: HoraSlot,
    isActive: Boolean,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val (_, _, planetDotColor) = grahaPillPalette(slot.lord, colors.isDark)
    val natureCol = slot.natureColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isActive) colors.accentGold.copy(alpha = if (colors.isDark) 0.14f else 0.09f)
                else colors.elevated
            )
            .then(
                if (isActive) {
                    Modifier.border(
                        width = 1.2.dp,
                        color = colors.accentGold,
                        shape = RoundedCornerShape(10.dp)
                    )
                } else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "#${slot.index}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                modifier = Modifier.width(26.dp)
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(planetDotColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = slot.lord.displayName(lang),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    softWrap = true
                )
                Text(
                    text = slot.timeRangeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Normal,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(natureCol)
        )
    }
}

/**
 * Card 3: The 5 Panchangam Limbs (Tithi + Special Vratam Tags, Vara, Nakshatra, Yoga, Karana).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangamFiveLimbsCard(
    snapshot: PanchangamSnapshot,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = colors.cardHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_five_limbs_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                LiveFitText(
                    text = caps(lang, "Five Panchangam Limbs", "பஞ்சாங்கத்தின் ஐந்து அங்கங்கள்"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxFontSize = 16.sp,
                    minFontSize = 10.5.sp,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
            }

            // Special Vratam Tags (Amavasai / Pournami / Ekadashi / Pradosham / Sankatahara Chaturthi)
            if (snapshot.vratamTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.vratamTags.forEach { tag ->
                        val col = tag.tagColor
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = col.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("vratam_tag_${tag.id}")
                        ) {
                            Text(
                                text = tag.label(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = col,
                                letterSpacing = if (lang == AppLanguage.EN) 0.5.sp else 0.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Clean unified list separated by 0.6.dp hairline dividers
            Column(modifier = Modifier.fillMaxWidth()) {
                LimbRow(
                    limbLabel = caps(lang, "Tithi", "திதி"),
                    entry = snapshot.tithi,
                    lang = lang
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)

                // 2. Vara (Weekday)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .align(Alignment.CenterVertically),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = caps(lang, "Vara (Weekday)", "வாரம் (கிழமை)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentGold
                        )
                        Text(
                            text = snapshot.weekday(lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    Text(
                        text = "${t(lang, "Lord", "அதிபதி")}: ${snapshot.weekdayLord.displayName(lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)

                LimbRow(
                    limbLabel = caps(lang, "Nakshatra", "நட்சத்திரம்"),
                    entry = snapshot.nakshatra,
                    lang = lang
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)

                LimbRow(
                    limbLabel = caps(lang, "Yoga", "யோகம்"),
                    entry = snapshot.yoga,
                    lang = lang
                )
                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)

                LimbRow(
                    limbLabel = caps(lang, "Karana", "கரணம்"),
                    entry = snapshot.karana,
                    lang = lang
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LimbRow(
    limbLabel: String,
    entry: PanchangamLimbEntry,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = limbLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.accentGold,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically)
            )
            Text(
                text = "${t(lang, "Until", "வரை")} ${entry.endsAtTimeText}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = entry.name(lang),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .align(Alignment.CenterVertically),
                maxLines = 2,
                softWrap = true
            )
            Text(
                text = entry.subLabel(lang),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
        entry.nextName(lang)?.let { nextName ->
            Text(
                text = "${t(lang, "Next", "அடுத்து")}: $nextName",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Card 4: Daily Timings (Sunrise/Sunset, Nalla Neram AM/PM, Gowri Nalla Neram AM/PM, Rahu/Yama/Kuligai).
 */
@Composable
fun PanchangamDailyTimingsCard(
    snapshot: PanchangamSnapshot,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = colors.cardHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_daily_timings_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = caps(lang, "Daily Timings", "தினசரி நேரங்கள்"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            // Sunrise & Sunset Side-by-Side Hero Row (borderless elevated tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SunHorizonPill(
                    icon = Icons.Default.WbSunny,
                    label = caps(lang, "Sunrise", "சூரிய உதயம்"),
                    timeText = snapshot.sunriseText,
                    tint = colors.accentGold,
                    modifier = Modifier.weight(1f)
                )
                SunHorizonPill(
                    icon = Icons.Default.WbTwilight,
                    label = caps(lang, "Sunset", "சூரிய அஸ்தமனம்"),
                    timeText = snapshot.sunsetText,
                    tint = Color(0xFF06B6D4),
                    modifier = Modifier.weight(1f)
                )
            }

            // Responsive 1-col / 2-col unified hairline-divided timing slots
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = computeAdaptiveColumns(maxWidth, minCardWidth = 220.dp, maxCols = 2) >= 2
                val rows = if (twoCol) snapshot.dailyTimings.chunked(2) else null
                if (twoCol && rows != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        rows.forEachIndexed { idx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                TimingSlotTile(pair[0], lang, Modifier.weight(1f))
                                if (pair.size > 1) {
                                    TimingSlotTile(pair[1], lang, Modifier.weight(1f))
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                            if (idx < rows.lastIndex) {
                                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        snapshot.dailyTimings.forEachIndexed { idx, slot ->
                            TimingSlotTile(slot, lang, Modifier.fillMaxWidth())
                            if (idx < snapshot.dailyTimings.lastIndex) {
                                HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)
                            }
                        }
                    }
                }
            }

            // Subordinate Tamil Calendar sub-section (standard 6 AM–6 PM printed timings + 4 daily indicators)
            val tc = snapshot.tamilCalendar
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = colors.accentGold.copy(alpha = 0.22f)
                )
                Spacer(Modifier.height(6.dp))
                LiveFitText(
                    text = caps(lang, "Tamil Calendar", "தமிழ் நாள்காட்டி"),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = if (lang == AppLanguage.TA) DuneTamilFontFamily else ArrakisDisplayFontFamily,
                        letterSpacing = if (lang == AppLanguage.EN) 0.3.sp else 0.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = colors.accentGold,
                    maxFontSize = if (lang == AppLanguage.TA) 11.5.sp else 12.sp,
                    minFontSize = 9.sp,
                    maxLines = 1,
                    modifier = Modifier.testTag("tamil_calendar_section_title")
                )
                Spacer(Modifier.height(6.dp))

                // 7 standard 6 AM–6 PM printed timing slots (1-col < 460dp, 2-col >= 460dp)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val tcTwoCol = maxWidth >= 460.dp
                    val tcRows = if (tcTwoCol) tc.timings.chunked(2) else null
                    if (tcTwoCol && tcRows != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tcRows.forEachIndexed { idx, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    TimingSlotTile(pair[0], lang, Modifier.weight(1f))
                                    if (pair.size > 1) {
                                        TimingSlotTile(pair[1], lang, Modifier.weight(1f))
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                                if (idx < tcRows.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.border.copy(alpha = 0.55f),
                                        thickness = 0.6.dp
                                    )
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tc.timings.forEachIndexed { idx, slot ->
                                TimingSlotTile(slot, lang, Modifier.fillMaxWidth())
                                if (idx < tc.timings.lastIndex) {
                                    HorizontalDivider(
                                        color = colors.border.copy(alpha = 0.55f),
                                        thickness = 0.6.dp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 4 traditional daily indicators (1-col < 340dp, 2x2 340..<680dp, 4-col >= 680dp)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val indicatorCols = when {
                        maxWidth >= 680.dp -> 4
                        maxWidth >= 340.dp -> 2
                        else -> 1
                    }
                    val rows = tc.indicators.chunked(indicatorCols)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tamil_calendar_indicators_grid"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { indicator ->
                                    TamilCalendarIndicatorTile(
                                        indicator = indicator,
                                        lang = lang,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(indicatorCols - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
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
private fun TamilCalendarIndicatorTile(
    indicator: TamilCalendarIndicator,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val accent = when (indicator.category) {
        DailyTimingCategory.AUSPICIOUS -> Color(0xFF10B981)
        DailyTimingCategory.NEUTRAL_REPEAT -> Color(0xFFF59E0B)
        DailyTimingCategory.INAUSPICIOUS -> Color(0xFFEF4444)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.elevated)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("tamil_calendar_indicator_${indicator.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            LiveFitText(
                text = indicator.label(lang),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
                maxFontSize = 10.5.sp,
                minFontSize = 7.5.sp,
                maxLines = 2
            )
        }
        LiveFitText(
            text = indicator.value(lang),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxFontSize = 12.5.sp,
            minFontSize = 9.sp,
            maxLines = 2
        )
        Text(
            text = indicator.subValue(lang),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Normal,
            color = colors.textSecondary,
            lineHeight = 14.sp,
            maxLines = 3
        )
    }
}

@Composable
private fun SunHorizonPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    timeText: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.elevated)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LiveFitText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                maxFontSize = 11.sp,
                minFontSize = 7.5.sp,
                maxLines = 2
            )
            AutoFitSingleLineText(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxFontSize = 14.sp,
                minFontSize = 10.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimingSlotTile(
    slot: DailyTimingSlot,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalJyotishColors.current
    val accent = when (slot.category) {
        DailyTimingCategory.AUSPICIOUS -> Color(0xFF10B981)
        DailyTimingCategory.NEUTRAL_REPEAT -> Color(0xFFF59E0B)
        DailyTimingCategory.INAUSPICIOUS -> Color(0xFFEF4444)
    }
    FlowRow(
        modifier = modifier.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(end = 8.dp)
                .align(Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            AutoFitSingleLineText(
                text = slot.title(lang),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxFontSize = 12.sp,
                minFontSize = 9.sp
            )
        }
        Text(
            text = slot.timeRangeText,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
    }
}

/**
 * Card 5: Chandrashtama Alert + Automatic Personal Saved-Profiles Scanner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanchangamChandrashtamaCard(
    chandrashtama: ChandrashtamaInfo,
    lang: AppLanguage
) {
    val colors = LocalJyotishColors.current
    val roseAlert = Color(0xFFEF4444)
    val hasPersonalAlert = chandrashtama.affectedProfileNames.isNotEmpty()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        border = BorderStroke(
            width = if (hasPersonalAlert) 1.4.dp else 1.dp,
            color = if (hasPersonalAlert) roseAlert else colors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("panchangam_chandrashtama_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = roseAlert,
                    modifier = Modifier.size(18.dp)
                )
                AutoFitSingleLineText(
                    text = caps(lang, "Chandrashtama Alert", "சந்திராஷ்டம எச்சரிக்கை"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxFontSize = 16.sp,
                    minFontSize = 10.5.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            // Personal Saved Profile Alert Banner
            if (hasPersonalAlert) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = roseAlert.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panchangam_personal_chandrashtama_alert")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = roseAlert,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = caps(lang, "Saved Chart Alert", "சேமித்த ஜாதக எச்சரிக்கை"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roseAlert
                            )
                            Text(
                                text = "${t(lang, "Active Chandrashtama for", "சந்திராஷ்டமம் நடக்கும் ஜாதகம்")}: ${chandrashtama.affectedProfileNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Normal,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Primary Chandrashtama Details (borderless elevated tile)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.elevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = caps(lang, "Affected Natal Rasi", "பாதிக்கப்படும் ஜன்ம ராசி"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = roseAlert.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = chandrashtama.affectedRasi.name(lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roseAlert,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "${t(lang, "Nakshatras", "நட்சத்திரங்கள்")}: ${chandrashtama.affectedNakshatras(lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textPrimary
                    )

                    Text(
                        text = "${t(lang, "Transit Moon", "கோச்சார சந்திரன்")}: ${chandrashtama.transitMoonRasi.name(lang)} (${chandrashtama.transitMoonNakshatra.name(lang)})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.textSecondary
                    )

                    if (chandrashtama.secondaryAffectedRasi != null && chandrashtama.transitionTimeText != null) {
                        HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 0.6.dp)
                        Text(
                            text = "${t(lang, "Shifts at", "மாறும் நேரம்")} ${chandrashtama.transitionTimeText} → ${chandrashtama.secondaryAffectedRasi.name(lang)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentGold
                        )
                    }
                }
            }
        }
    }
}
