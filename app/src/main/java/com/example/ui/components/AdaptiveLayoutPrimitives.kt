package com.example.ui.components

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.astro.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Hardware-adaptive GPU micro-animation tier.
 * - OFF: Robolectric tests or system Animator Duration Scale = 0.
 * - LITE: Battery Saver ON, low-RAM device, < 5.5 GB total RAM, or <= 4 CPU cores.
 * - FULL: Modern 6GB+ RAM / multi-core 90Hz–144Hz devices.
 */
enum class MotionTier { OFF, LITE, FULL }

val LocalMotionTier = staticCompositionLocalOf { MotionTier.FULL }

private const val LOW_MEM_TIER_THRESHOLD_BYTES = 5_905_580_032L // 5.5 GiB

private fun evaluateMotionTier(context: Context): MotionTier {
    if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
        return MotionTier.OFF
    }
    if (!runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)) {
        return MotionTier.OFF
    }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)) {
        return MotionTier.LITE
    }
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    if (activityManager != null) {
        if (runCatching { activityManager.isLowRamDevice }.getOrDefault(false)) {
            return MotionTier.LITE
        }
        val memInfo = ActivityManager.MemoryInfo()
        val hasMemInfo = runCatching {
            activityManager.getMemoryInfo(memInfo)
            memInfo.totalMem > 0L
        }.getOrDefault(false)
        if (hasMemInfo && memInfo.totalMem < LOW_MEM_TIER_THRESHOLD_BYTES) {
            return MotionTier.LITE
        }
    }
    if (Runtime.getRuntime().availableProcessors() <= 4) {
        return MotionTier.LITE
    }
    return MotionTier.FULL
}

@Composable
fun rememberMotionTier(): MotionTier {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tier by remember(context) { mutableStateOf(evaluateMotionTier(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                tier = evaluateMotionTier(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return tier
}

/**
 * Zero-recomposition mechanical press scale driven strictly in the draw-phase graphicsLayer.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.968f
): Modifier = composed {
    if (LocalMotionTier.current == MotionTier.OFF) {
        this
    } else {
        val isPressed by interactionSource.collectIsPressedAsState()
        val scaleState = animateFloatAsState(
            targetValue = if (isPressed) pressedScale else 1f,
            animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
            label = "tactilePressScale"
        )
        this.graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
    }
}

/**
 * Lightweight zero-permission watch-crown micro-haptic tick.
 * Disabled automatically in MotionTier.OFF (Robolectric / reduced-motion).
 */
fun View.performAstroTick(tier: MotionTier) {
    if (tier == MotionTier.OFF) return
    val vibrated = runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    val effect = VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    val attrs = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK)
                    vibrator.vibrate(effect, attrs)
                    true
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    true
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vibrator.vibrate(VibrationEffect.createOneShot(12L, 90))
                    true
                }
                else -> false
            }
        } else {
            false
        }
    }.getOrDefault(false)
    if (!vibrated) {
        runCatching {
            performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }
    }
}

@Composable
fun rememberAstroTick(): () -> Unit {
    val view = LocalView.current
    val tier = LocalMotionTier.current
    return remember(view, tier) {
        { view.performAstroTick(tier) }
    }
}

/**
 * Combines draw-phase tactile press compression, watch-crown tick haptic, and Material ripple clickable handling.
 */
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.968f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val view = LocalView.current
    val tier = LocalMotionTier.current
    this
        .tactilePressScale(interactionSource = interactionSource, pressedScale = pressedScale)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = {
                view.performAstroTick(tier)
                onClick()
            }
        )
}

/**
 * Computes the adaptive column count for multi-card grids based on live available width.
 */
fun computeAdaptiveColumns(availableWidth: Dp, minCardWidth: Dp, maxCols: Int = 4): Int {
    if (minCardWidth <= 0.dp || maxCols <= 1) return 1
    return (availableWidth / minCardWidth).toInt().coerceIn(1, maxCols)
}

private data class LiveFitCacheKey(
    val text: String,
    val fontSizeSp: Float,
    val fontWeight: Int,
    val bucketedMaxWidthPx: Int,
    val fontScale: Float,
    val isTamil: Boolean
)

private data class LiveFitSignatureKey(
    val text: String,
    val fontSizeSp: Float,
    val fontWeight: Int,
    val fontScale: Float,
    val isTamil: Boolean
)

private object LiveFitTextCache {
    private const val MAX_ENTRIES = 512
    private val lock = Any()

    private val sizeCache = object : LinkedHashMap<LiveFitCacheKey, TextUnit>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LiveFitCacheKey, TextUnit>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    private val lastWidthBucketCache = object : LinkedHashMap<LiveFitSignatureKey, Int>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LiveFitSignatureKey, Int>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    fun bucketWidth(widthPx: Int): Int = if (widthPx <= 0) -1 else (widthPx / 8) * 8

    fun get(key: LiveFitCacheKey): TextUnit? = synchronized(lock) { sizeCache[key] }

    fun getLastWidthBucket(signature: LiveFitSignatureKey): Int = synchronized(lock) {
        lastWidthBucketCache[signature] ?: -1
    }

    fun put(signature: LiveFitSignatureKey, bucketedWidthPx: Int, fitted: TextUnit) {
        if (bucketedWidthPx <= 0) return
        val key = LiveFitCacheKey(
            text = signature.text,
            fontSizeSp = signature.fontSizeSp,
            fontWeight = signature.fontWeight,
            bucketedMaxWidthPx = bucketedWidthPx,
            fontScale = signature.fontScale,
            isTamil = signature.isTamil
        )
        synchronized(lock) {
            sizeCache[key] = fitted
            lastWidthBucketCache[signature] = bucketedWidthPx
        }
    }
}

/**
 * Zero-jank self-fitting text primitive that never clips static labels, headings, degrees,
 * Rasis, or Nakshatras with an ellipsis ("...").
 *
 * Uses a direct [Text] node (no nested BoxWithConstraints) so it supports intrinsic
 * measurements safely inside [LiveSplitRow], [Row] weights, and LazyColumn items at 120fps.
 * Uses a bounded 512-entry LRU cache so recycled/re-entered list rows render at their exact
 * fitted font size on frame #1 with zero second-pass re-measurement.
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
    val resolvedWeight = fontWeight ?: style.fontWeight
    val weightKey = resolvedWeight?.weight ?: -1
    val styleFontSizeSp = if (style.fontSize.isSpecified) style.fontSize.value else resolvedMaxSp
    val signature = remember(text, styleFontSizeSp, weightKey, fontScale, isTamil) {
        LiveFitSignatureKey(
            text = text,
            fontSizeSp = styleFontSizeSp,
            fontWeight = weightKey,
            fontScale = fontScale,
            isTamil = isTamil
        )
    }

    var lastWidthPx by remember(signature, resolvedMaxSp, resolvedMinSp) {
        mutableIntStateOf(-1)
    }
    var currentFontSize by remember(
        signature,
        style.fontFamily,
        style.letterSpacing,
        maxLines,
        resolvedMaxSp,
        resolvedMinSp
    ) {
        val lastBucket = LiveFitTextCache.getLastWidthBucket(signature)
        val cached = if (lastBucket > 0) {
            LiveFitTextCache.get(
                LiveFitCacheKey(
                    text = text,
                    fontSizeSp = styleFontSizeSp,
                    fontWeight = weightKey,
                    bucketedMaxWidthPx = lastBucket,
                    fontScale = fontScale,
                    isTamil = isTamil
                )
            )
        } else {
            null
        }
        val initial = if (cached != null && cached.value in resolvedMinSp..resolvedMaxSp) {
            cached
        } else {
            resolvedMaxSp.sp
        }
        mutableStateOf(initial)
    }

    val appliedFontSize = currentFontSize.value.coerceIn(resolvedMinSp, resolvedMaxSp).sp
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
        fontWeight = resolvedWeight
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
            val bucket = LiveFitTextCache.bucketWidth(layoutResult.size.width)
            val currentSp = currentFontSize.value
            if (overflows && currentSp > resolvedMinSp) {
                val steppedDown = min(currentSp * 0.92f, currentSp - 0.5f)
                val nextSize = max(resolvedMinSp, steppedDown).sp
                if (nextSize.value < currentSp) {
                    currentFontSize = nextSize
                    if (bucket > 0) {
                        LiveFitTextCache.put(signature, bucket, nextSize)
                    }
                }
            } else if (bucket > 0) {
                LiveFitTextCache.put(signature, bucket, appliedFontSize)
            }
        },
        modifier = modifier.onSizeChanged { size ->
            if (size.width <= 0) return@onSizeChanged
            val prevWidth = lastWidthPx
            if (abs(size.width - prevWidth) > 1) {
                lastWidthPx = size.width
            }
            if (prevWidth in 1 until size.width - 4) {
                val bucket = LiveFitTextCache.bucketWidth(size.width)
                val cachedForNewWidth = LiveFitTextCache.get(
                    LiveFitCacheKey(
                        text = text,
                        fontSizeSp = styleFontSizeSp,
                        fontWeight = weightKey,
                        bucketedMaxWidthPx = bucket,
                        fontScale = fontScale,
                        isTamil = isTamil
                    )
                )
                val target = if (cachedForNewWidth != null && cachedForNewWidth.value in resolvedMinSp..resolvedMaxSp) {
                    cachedForNewWidth
                } else {
                    resolvedMaxSp.sp
                }
                if (target != currentFontSize) {
                    currentFontSize = target
                }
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
