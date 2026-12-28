package com.example

import android.animation.ValueAnimator
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.astro.PoruthamStatus
import com.example.export.ExportFormat
import com.example.ui.AppearanceUiState
import com.example.ui.JyotishViewModel
import com.example.ui.components.ActiveStudyChartBanner
import com.example.ui.components.BirthInputsCard
import com.example.ui.components.CalculationAndThemeBottomSheet
import com.example.ui.components.CitySearchBottomSheet
import com.example.ui.components.DashaFlatRowItem
import com.example.ui.components.ExportChoiceDialog
import com.example.ui.components.JyotishNavigationDrawerSheet
import com.example.ui.components.JyotishTopAppBar
import com.example.ui.components.LocalMotionTier
import com.example.ui.components.MotionTier
import com.example.ui.components.rememberMotionTier
import com.example.ui.components.MajorTransitsStrip
import com.example.ui.components.PanchangamChandrashtamaCard
import com.example.ui.components.PanchangamDailyTimingsCard
import com.example.ui.components.PanchangamDateAndCityCard
import com.example.ui.components.PanchangamFiveLimbsCard
import com.example.ui.components.PanchangamLiveHoraBannerCard
import com.example.ui.components.PlanetaryPositionsTableCard
import com.example.ui.components.PoruthamAllHarmoniousBannerCard
import com.example.ui.components.PoruthamClashCheckRow
import com.example.ui.components.PoruthamClashHeaderCard
import com.example.ui.components.PoruthamInputsSection
import com.example.ui.components.PoruthamSideBySideChartsCard
import com.example.ui.components.PoruthamSummaryAndSignaturesCard
import com.example.ui.components.PoruthamTimelineAndSandhiCard
import com.example.ui.components.SavedProfilesBottomSheet
import com.example.ui.components.SouthIndianChartCard
import com.example.ui.components.StudyChartItemCard
import com.example.ui.components.StudyChartsEmptyResultCard
import com.example.ui.components.StudyChartsFilterHeaderCard
import com.example.ui.components.StudyChartsLoadingCard
import com.example.ui.components.TimeMachineControlsCard
import com.example.ui.components.TimeMachineMatchRowItem
import com.example.ui.components.TimeMachineResultsHeaderCard
import com.example.ui.components.TimeMachineSandboxCard
import com.example.ui.components.VimshottariDashaHeaderCard
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.ThirukanidhaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private enum class CityPickerTarget {
    MODE1_BIRTH,
    PANCHANGAM,
    PORUTHAM_BRIDE,
    PORUTHAM_GROOM
}

// Number of top-level LazyColumn items preceding the flattened Dasha rows in Mode 1:
// 0: birth_inputs, 1: south_indian_chart, 2: planetary_table, 3: major_transits, 4: dasha_header
private const val MODE1_DASHA_ROWS_START_INDEX = 5

class MainActivity : ComponentActivity() {

    private val viewModel: JyotishViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val currentMode = activeDisplay?.mode
            val bestMode = activeDisplay?.supportedModes
                ?.filter { mode ->
                    currentMode == null ||
                        (mode.physicalWidth == currentMode.physicalWidth &&
                            mode.physicalHeight == currentMode.physicalHeight)
                }
                ?.maxByOrNull { it.refreshRate }
            if (bestMode != null && (currentMode == null || bestMode.refreshRate > currentMode.refreshRate + 1f)) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        }
        intent?.data?.let { viewModel.applyDeepLink(it) }

        setContent {
            val appearance by viewModel.appearanceState.collectAsStateWithLifecycle()
            val motionTier = rememberMotionTier()
            var isRadialWipeActive by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalMotionTier provides motionTier) {
                ThirukanidhaTheme(
                    themePreference = appearance.themePreference,
                    themePalette = appearance.themePalette,
                    language = appearance.language,
                    isRadialWipeActive = isRadialWipeActive
                ) {
                    ThirukanidhaAppRoot(
                        viewModel = viewModel,
                        appearance = appearance,
                        onRadialWipeActiveChange = { isRadialWipeActive = it }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { viewModel.applyDeepLink(it) }
    }
}

@Composable
private fun ThirukanidhaAppRoot(
    viewModel: JyotishViewModel,
    appearance: AppearanceUiState,
    onRadialWipeActiveChange: (Boolean) -> Unit
) {
    val appMode by viewModel.appModeState.collectAsStateWithLifecycle()
    val colors = LocalJyotishColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerAnim = remember { Animatable(0f) }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var isDrawerMounted by remember { mutableStateOf(false) }
    var drawerWidthPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val studyChartsListState = rememberLazyListState()

    val drawerSlideSpec = remember {
        tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
    }

    val openDrawer: () -> Unit = {
        isDrawerMounted = true
        isDrawerOpen = true
        coroutineScope.launch {
            drawerAnim.animateTo(1f, animationSpec = drawerSlideSpec)
        }
    }

    val closeDrawer: (onClosed: (() -> Unit)?) -> Unit = { onClosed ->
        isDrawerOpen = false
        coroutineScope.launch {
            try {
                drawerAnim.animateTo(0f, animationSpec = drawerSlideSpec)
            } finally {
                isDrawerMounted = false
            }
            onClosed?.invoke()
        }
    }

    val rootGraphicsLayer = rememberGraphicsLayer()
    val circlePath = remember { Path() }
    val revealProgress = remember { Animatable(0f) }
    var toggleButtonOrigin by remember { mutableStateOf(Offset.Zero) }
    var revealOrigin by remember { mutableStateOf(Offset.Zero) }
    var revealSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var isTransitionRunning by remember { mutableStateOf(false) }

    val onToggleThemeWithReveal: (Boolean) -> Unit = { currentlyDark ->
        if (!isTransitionRunning) {
            if (!ValueAnimator.areAnimatorsEnabled()) {
                viewModel.toggleTheme(currentlyDark)
            } else {
                isTransitionRunning = true
                val originSnapshot = toggleButtonOrigin
                coroutineScope.launch {
                    try {
                        val snapshot = runCatching {
                            withContext(Dispatchers.Main) {
                                rootGraphicsLayer.toImageBitmap()
                            }
                        }.getOrNull()

                        if (snapshot == null) {
                            viewModel.toggleTheme(currentlyDark)
                            return@launch
                        }

                        revealOrigin = originSnapshot
                        revealSnapshot = snapshot
                        onRadialWipeActiveChange(true)
                        revealProgress.snapTo(0f)
                        viewModel.toggleTheme(currentlyDark)
                        // Allow one frame so the new theme renders cleanly at full contrast underneath
                        withFrameNanos { }
                        revealProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 400,
                                easing = FastOutSlowInEasing
                            )
                        )
                    } finally {
                        revealSnapshot = null
                        onRadialWipeActiveChange(false)
                        isTransitionRunning = false
                    }
                }
            }
        }
    }

    var cityPickerTarget by remember { mutableStateOf<CityPickerTarget?>(null) }
    var showProfilesSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var poruthamProfilePickerForBride by remember { mutableStateOf<Boolean?>(null) }

    // Back closes navigation drawer first; otherwise returns smoothly to Mode 1 Birth Chart
    BackHandler(enabled = isDrawerOpen) {
        closeDrawer(null)
    }
    BackHandler(enabled = !isDrawerOpen && appMode != AppMode.BIRTH_CHART) {
        viewModel.setAppMode(AppMode.BIRTH_CHART)
    }

    // Isolated snackbar & export dialog observer so Drishti/Transits/Dasha never recompose Scaffold root
    SnackbarAndExportHost(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        lang = appearance.language
    )

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    rootGraphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(rootGraphicsLayer)
                }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Underlying Scaffold isolated on its own GPU layer so sliding the drawer causes zero re-renders
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer()
                        .background(colors.background)
                        .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier),
                    containerColor = colors.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.navigationBarsPadding()
                        )
                    },
                    topBar = {
                        TopAppBarSection(
                            viewModel = viewModel,
                            appMode = appMode,
                            appearance = appearance,
                            onOpenDrawer = openDrawer,
                            onOpenSettings = { showSettingsSheet = true },
                            onToggleTheme = onToggleThemeWithReveal,
                            onToggleButtonPositioned = { center -> toggleButtonOrigin = center }
                        )
                    }
                ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val motionTier = LocalMotionTier.current
                val renderMode: @Composable (AppMode) -> Unit = { mode ->
                    when (mode) {
                        AppMode.BIRTH_CHART -> {
                            Mode1BirthChartLazyList(
                                viewModel = viewModel,
                                lang = appearance.language,
                                onOpenCitySheet = { cityPickerTarget = CityPickerTarget.MODE1_BIRTH },
                                onOpenSavedProfiles = { showProfilesSheet = true }
                            )
                        }
                        AppMode.PANCHANGAM -> {
                            Mode4PanchangamLazyList(
                                viewModel = viewModel,
                                lang = appearance.language,
                                onOpenCityPicker = { cityPickerTarget = CityPickerTarget.PANCHANGAM }
                            )
                        }
                        AppMode.TIME_MACHINE -> {
                            Mode2TimeMachineLazyList(
                                viewModel = viewModel,
                                lang = appearance.language
                            )
                        }
                        AppMode.PORUTHAM -> {
                            Mode3PoruthamLazyList(
                                viewModel = viewModel,
                                lang = appearance.language,
                                onRequestLoadProfileSheet = { isBride ->
                                    poruthamProfilePickerForBride = isBride
                                },
                                onOpenCityPicker = { isBride ->
                                    cityPickerTarget = if (isBride) {
                                        CityPickerTarget.PORUTHAM_BRIDE
                                    } else {
                                        CityPickerTarget.PORUTHAM_GROOM
                                    }
                                }
                            )
                        }
                        AppMode.STUDY_CHARTS -> {
                            Mode5StudyChartsLazyList(
                                viewModel = viewModel,
                                lang = appearance.language,
                                lazyListState = studyChartsListState
                            )
                        }
                    }
                }
                when (motionTier) {
                    MotionTier.FULL -> AnimatedContent(
                        targetState = appMode,
                        transitionSpec = {
                            (fadeIn(tween(155, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(155, easing = FastOutSlowInEasing)) { it / 40 })
                                .togetherWith(fadeOut(tween(90)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "appModeTransition"
                    ) { mode ->
                        renderMode(mode)
                    }
                    MotionTier.LITE -> Crossfade(
                        targetState = appMode,
                        animationSpec = tween(110),
                        label = "appModeCrossfade"
                    ) { mode ->
                        renderMode(mode)
                    }
                    MotionTier.OFF -> renderMode(appMode)
                }
            }
        }

                // Lightweight left-edge swipe-to-open trigger (below top app bar so menu button always receives taps cleanly)
                if (!isDrawerMounted) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(24.dp)
                            .padding(top = 80.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        isDrawerMounted = true
                                    },
                                    onDragEnd = {
                                        if (drawerAnim.value > 0.25f) {
                                            isDrawerOpen = true
                                            coroutineScope.launch {
                                                drawerAnim.animateTo(1f, animationSpec = drawerSlideSpec)
                                            }
                                        } else {
                                            closeDrawer(null)
                                        }
                                    },
                                    onDragCancel = {
                                        closeDrawer(null)
                                    }
                                ) { change, dragAmount ->
                                    if (dragAmount > 0f || drawerAnim.value > 0f) {
                                        change.consume()
                                        val w = if (drawerWidthPx > 0f) drawerWidthPx else with(density) { 310.dp.toPx() }
                                        val next = (drawerAnim.value + dragAmount / w).coerceIn(0f, 1f)
                                        coroutineScope.launch { drawerAnim.snapTo(next) }
                                    }
                                }
                            }
                    )
                }

                // GPU-isolated flat scrim & custom sliding drawer (180ms FastOutSlowInEasing, zero Scaffold re-layout)
                if (isDrawerMounted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = drawerAnim.value }
                            .background(Color.Black.copy(alpha = 0.62f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { closeDrawer(null) }
                            )
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .align(Alignment.CenterStart)
                            .onSizeChanged { sz ->
                                if (sz.width > 0) drawerWidthPx = sz.width.toFloat()
                            }
                            .graphicsLayer {
                                val w = if (drawerWidthPx > 0f) drawerWidthPx else with(density) { 310.dp.toPx() }
                                translationX = -w * (1f - drawerAnim.value)
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (drawerAnim.value < 0.60f) {
                                            closeDrawer(null)
                                        } else {
                                            isDrawerOpen = true
                                            coroutineScope.launch {
                                                drawerAnim.animateTo(1f, animationSpec = drawerSlideSpec)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        if (drawerAnim.value < 0.60f) {
                                            closeDrawer(null)
                                        } else {
                                            coroutineScope.launch {
                                                drawerAnim.animateTo(1f, animationSpec = drawerSlideSpec)
                                            }
                                        }
                                    }
                                ) { change, dragAmount ->
                                    val w = if (drawerWidthPx > 0f) drawerWidthPx else with(density) { 310.dp.toPx() }
                                    if (dragAmount < 0f || drawerAnim.value < 1f) {
                                        change.consume()
                                        val next = (drawerAnim.value + dragAmount / w).coerceIn(0f, 1f)
                                        coroutineScope.launch { drawerAnim.snapTo(next) }
                                    }
                                }
                            }
                    ) {
                        DrawerSheetHost(
                            viewModel = viewModel,
                            activeMode = appMode,
                            lang = appearance.language,
                            onSelectMode = { nextMode ->
                                closeDrawer {
                                    if (nextMode != appMode) {
                                        viewModel.setAppMode(nextMode)
                                    }
                                }
                            },
                            onOpenSavedCharts = {
                                closeDrawer {
                                    showProfilesSheet = true
                                }
                            }
                        )
                    }
                }
            }
        }

        // Hardware-accelerated single-snapshot radial wipe overlay (zero pointer modifiers = 100% pass-through)
        val activeSnapshot = revealSnapshot
        if (activeSnapshot != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = if (revealOrigin == Offset.Zero) {
                    Offset(size.width, 0f)
                } else {
                    revealOrigin
                }
                val maxRadius = hypot(
                    maxOf(origin.x, size.width - origin.x),
                    maxOf(origin.y, size.height - origin.y)
                )
                val currentRadius = (maxRadius * revealProgress.value).coerceAtLeast(0f)
                circlePath.reset()
                circlePath.addOval(Rect(center = origin, radius = currentRadius))
                clipPath(path = circlePath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = activeSnapshot,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt())
                    )
                }
            }
        }
    }

    cityPickerTarget?.let { target ->
        CitySearchSheetHost(
            viewModel = viewModel,
            target = target,
            lang = appearance.language,
            onDismiss = { cityPickerTarget = null }
        )
    }

    if (showProfilesSheet) {
        SavedProfilesSheetHost(
            viewModel = viewModel,
            lang = appearance.language,
            onDismiss = { showProfilesSheet = false }
        )
    }

    if (showSettingsSheet) {
        CalculationSettingsSheetHost(
            viewModel = viewModel,
            appearance = appearance,
            isDarkTheme = colors.isDark,
            onToggleTheme = onToggleThemeWithReveal,
            onDismiss = { showSettingsSheet = false }
        )
    }

    poruthamProfilePickerForBride?.let { isBride ->
        PoruthamSavedProfilePickerHost(
            viewModel = viewModel,
            isBride = isBride,
            lang = appearance.language,
            onDismiss = { poruthamProfilePickerForBride = null }
        )
    }
}

@Composable
private fun DrawerSheetHost(
    viewModel: JyotishViewModel,
    activeMode: AppMode,
    lang: AppLanguage,
    onSelectMode: (AppMode) -> Unit,
    onOpenSavedCharts: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    JyotishNavigationDrawerSheet(
        activeMode = activeMode,
        savedProfilesCount = chartState.savedProfiles.items.size,
        lang = lang,
        onSelectMode = onSelectMode,
        onOpenSavedCharts = onOpenSavedCharts
    )
}

/**
 * Mode 1: Single top-level flattened LazyColumn with virtualized Dasha rows
 * and smooth animateScrollToItem on Jump to Current Dasha & DD/MM/YYYY Go lookup.
 */
@Composable
private fun Mode1BirthChartLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCitySheet: () -> Unit,
    onOpenSavedProfiles: () -> Unit
) {
    val dashaState by viewModel.dashaState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    // Persistent one-shot scroll channel: never self-cancels mid-flight
    LaunchedEffect(viewModel) {
        viewModel.dashaScrollCommands.collectLatest { cmd ->
            withFrameNanos { }
            snapshotFlow { lazyListState.layoutInfo.totalItemsCount }
                .first { it >= MODE1_DASHA_ROWS_START_INDEX + cmd.totalFlatRowCount }
            val rowIndex = viewModel.dashaState.value.flatVisibleRows.items
                .indexOfFirst { it.id == cmd.targetNodeId }
            if (rowIndex < 0) return@collectLatest

            val targetIndex = MODE1_DASHA_ROWS_START_INDEX + rowIndex
            val info = lazyListState.layoutInfo
            val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
            val desiredTopOffset = (viewportHeight * 0.25f).toInt()
            val visibleItem = info.visibleItemsInfo.firstOrNull { it.index == targetIndex }

            if (visibleItem != null) {
                val isFullyVisibleAtBottomWall = !lazyListState.canScrollForward &&
                    visibleItem.offset >= 0 &&
                    visibleItem.offset + visibleItem.size <= info.viewportEndOffset
                if (!isFullyVisibleAtBottomWall) {
                    val rawDelta = (visibleItem.offset - desiredTopOffset).toFloat()
                    if ((rawDelta > 12f && lazyListState.canScrollForward) ||
                        (rawDelta < -12f && lazyListState.canScrollBackward)
                    ) {
                        lazyListState.animateScrollBy(
                            value = rawDelta,
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                        )
                    }
                }
            } else {
                lazyListState.animateScrollToItem(
                    index = targetIndex,
                    scrollOffset = -desiredTopOffset
                )
            }
        }
    }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val horizontalMargin = when {
        widthDp >= 840 -> 32.dp
        widthDp >= 600 -> 24.dp
        else -> 14.dp
    }
    val sectionGap = if (widthDp >= 600) 24.dp else 20.dp

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1080.dp),
        contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item(key = "birth_inputs", contentType = "birth_inputs") {
            Box(modifier = Modifier.padding(bottom = sectionGap)) {
                BirthInputsSection(
                    viewModel = viewModel,
                    lang = lang,
                    onOpenCitySheet = onOpenCitySheet
                )
            }
        }

        item(key = "south_indian_chart", contentType = "south_indian_chart") {
            Box(modifier = Modifier.padding(bottom = sectionGap)) {
                SouthIndianChartSection(
                    viewModel = viewModel,
                    lang = lang,
                    onOpenSavedProfiles = onOpenSavedProfiles
                )
            }
        }

        item(key = "planetary_table", contentType = "planetary_table") {
            Box(modifier = Modifier.padding(bottom = sectionGap)) {
                PlanetaryTableSection(
                    viewModel = viewModel,
                    lang = lang
                )
            }
        }

        item(key = "major_transits", contentType = "major_transits") {
            Box(modifier = Modifier.padding(bottom = sectionGap)) {
                MajorTransitsSection(
                    viewModel = viewModel,
                    lang = lang
                )
            }
        }

        item(key = "dasha_header", contentType = "dasha_header") {
            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                DashaHeaderSection(
                    viewModel = viewModel,
                    dashaState = dashaState,
                    lang = lang
                )
            }
        }

        // Virtualized flat Dasha hierarchy (Mahadasha -> Bhukti -> Antaram -> Sookshma -> Prana)
        items(
            items = dashaState.flatVisibleRows.items,
            key = { it.id },
            contentType = { "dasha_row" }
        ) { row ->
            val dashaMotionTier = LocalMotionTier.current
            val animMod = if (dashaState.isBulkJumpFrame) {
                Modifier
            } else when (dashaMotionTier) {
                MotionTier.FULL -> Modifier.animateItem(
                    fadeInSpec = tween(145),
                    fadeOutSpec = tween(95),
                    placementSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioNoBouncy
                    )
                )
                MotionTier.LITE -> Modifier.animateItem(
                    fadeInSpec = tween(105),
                    fadeOutSpec = null,
                    placementSpec = null
                )
                MotionTier.OFF -> Modifier
            }
            Box(modifier = animMod.padding(bottom = 8.dp)) {
                DashaFlatRowItem(
                    row = row,
                    lang = lang,
                    onToggleNode = viewModel::toggleDashaNode
                )
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Drawer Screen #2: Flattened LazyColumn for Panchangam & Planetary Hora.
 */
@Composable
private fun Mode4PanchangamLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit
) {
    val panchangamState by viewModel.panchangamState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    // Immediately refresh live Hora when returning to the app on ON_RESUME
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPanchangamLiveClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Live 60-second Hora clock ticker while Panchangam screen is visible
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            viewModel.refreshPanchangamLiveClock()
        }
    }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val horizontalMargin = when {
        widthDp >= 840 -> 32.dp
        widthDp >= 600 -> 24.dp
        else -> 14.dp
    }
    val sectionGap = if (widthDp >= 600) 24.dp else 20.dp

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1080.dp),
        contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        item(key = "panchangam_date_city", contentType = "panchangam_date_city") {
            PanchangamDateAndCityCard(
                state = panchangamState,
                lang = lang,
                onStepDay = viewModel::stepPanchangamDay,
                onToday = viewModel::setPanchangamToday,
                onPickDate = viewModel::setPanchangamDate,
                onOpenCityPicker = onOpenCityPicker
            )
        }

        val snap = panchangamState.snapshot
        if (snap != null) {
            item(key = "panchangam_live_hora", contentType = "panchangam_live_hora") {
                PanchangamLiveHoraBannerCard(
                    snapshot = snap,
                    isExpanded = panchangamState.isHoraListExpanded,
                    lang = lang,
                    onToggleExpanded = viewModel::togglePanchangamHoraExpanded
                )
            }

            item(key = "panchangam_five_limbs", contentType = "panchangam_five_limbs") {
                PanchangamFiveLimbsCard(
                    snapshot = snap,
                    lang = lang
                )
            }

            item(key = "panchangam_daily_timings", contentType = "panchangam_daily_timings") {
                PanchangamDailyTimingsCard(
                    snapshot = snap,
                    lang = lang
                )
            }

            item(key = "panchangam_chandrashtama", contentType = "panchangam_chandrashtama") {
                PanchangamChandrashtamaCard(
                    chandrashtama = snap.chandrashtama,
                    lang = lang
                )
            }
        }

        item(key = "panchangam_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Mode 2: Single top-level flattened LazyColumn with virtualized Reverse Time-Machine match rows.
 */
@Composable
private fun Mode2TimeMachineLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val tmState by viewModel.timeMachineState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    val widthDp = LocalConfiguration.current.screenWidthDp
    val horizontalMargin = when {
        widthDp >= 840 -> 32.dp
        widthDp >= 600 -> 24.dp
        else -> 14.dp
    }
    val sectionGap = if (widthDp >= 600) 24.dp else 20.dp

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1080.dp),
        contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        item(key = "tm_sandbox", contentType = "tm_sandbox") {
            TimeMachineSandboxCard(
                state = tmState,
                lang = lang,
                onSelectPoolGraha = viewModel::selectPoolGraha,
                onPlaceGrahaInRasi = viewModel::placeGrahaInRasi,
                onRemoveGraha = viewModel::removeSandboxGraha,
                onClearSandbox = viewModel::clearSandbox
            )
        }

        item(key = "tm_controls", contentType = "tm_controls") {
            TimeMachineControlsCard(
                state = tmState,
                lang = lang,
                onUpdateYears = viewModel::updateTimeMachineYears,
                onSelectLocation = viewModel::selectTimeMachineLocation,
                onToggleOverridePartial = viewModel::toggleTimeMachineOverridePartial,
                onStartSearch = viewModel::startTimeMachineSearch,
                onCancelSearch = viewModel::cancelTimeMachineSearch
            )
        }

        if (tmState.tmHasSearched && !tmState.tmIsSearching) {
            item(key = "tm_results_header", contentType = "tm_results_header") {
                TimeMachineResultsHeaderCard(
                    state = tmState,
                    lang = lang
                )
            }

            itemsIndexed(
                items = tmState.formattedMatches.items,
                key = { _, item -> item.key },
                contentType = { _, _ -> "tm_match_row" }
            ) { idx, item ->
                val tmMotionTier = LocalMotionTier.current
                val animMod = when (tmMotionTier) {
                    MotionTier.FULL -> Modifier.animateItem(
                        fadeInSpec = tween(145),
                        fadeOutSpec = tween(95),
                        placementSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        )
                    )
                    MotionTier.LITE -> Modifier.animateItem(
                        fadeInSpec = tween(105),
                        fadeOutSpec = null,
                        placementSpec = null
                    )
                    MotionTier.OFF -> Modifier
                }
                Box(modifier = animMod) {
                    TimeMachineMatchRowItem(
                        item = item,
                        index = idx,
                        lang = lang,
                        onLoadMatch = viewModel::loadTimeMachineMatchIntoMode1
                    )
                }
            }
        }

        item(key = "tm_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Mode 3: Flattened, virtualized LazyColumn for Lagna & Dasha Match (Porutham).
 */
@Composable
private fun Mode3PoruthamLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onRequestLoadProfileSheet: (Boolean) -> Unit,
    onOpenCityPicker: (Boolean) -> Unit
) {
    val poruthamState by viewModel.poruthamState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()
    val nonHarmoniousChecks = remember(poruthamState.clashChecks) {
        poruthamState.clashChecks.items.filter { it.status != PoruthamStatus.HARMONIOUS }
    }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val horizontalMargin = when {
        widthDp >= 840 -> 32.dp
        widthDp >= 600 -> 24.dp
        else -> 14.dp
    }
    val sectionGap = if (widthDp >= 600) 24.dp else 20.dp

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1080.dp),
        contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        item(key = "porutham_inputs", contentType = "porutham_inputs") {
            PoruthamInputsSection(
                state = poruthamState,
                lang = lang,
                onRequestLoadProfileSheet = onRequestLoadProfileSheet,
                onDateSelected = viewModel::updatePoruthamDate,
                onTimeSelected = viewModel::updatePoruthamTime,
                onOpenCityPicker = onOpenCityPicker,
                onSwap = viewModel::swapPoruthamCharts,
                onUpdateStartYear = viewModel::updatePoruthamStartYear,
                onToggleSideBySide = viewModel::togglePoruthamSideBySideCharts
            )
        }

        if (poruthamState.showSideBySideCharts) {
            item(key = "porutham_side_charts", contentType = "porutham_side_charts") {
                val poruthamMotionTier = LocalMotionTier.current
                val animMod = when (poruthamMotionTier) {
                    MotionTier.FULL -> Modifier.animateItem(
                        fadeInSpec = tween(145),
                        fadeOutSpec = tween(95),
                        placementSpec = spring(
                            stiffness = Spring.StiffnessMediumLow,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        )
                    )
                    MotionTier.LITE -> Modifier.animateItem(
                        fadeInSpec = tween(110),
                        fadeOutSpec = null,
                        placementSpec = null
                    )
                    MotionTier.OFF -> Modifier
                }
                Box(modifier = animMod) {
                    PoruthamSideBySideChartsCard(
                        bride = poruthamState.bride,
                        groom = poruthamState.groom,
                        lang = lang
                    )
                }
            }
        }

        val analysis = poruthamState.analysis
        if (analysis != null) {
            item(key = "porutham_summary", contentType = "porutham_summary") {
                PoruthamSummaryAndSignaturesCard(
                    analysis = analysis,
                    isComputing = poruthamState.isComputing,
                    lang = lang
                )
            }

            item(key = "porutham_clash_header", contentType = "porutham_clash_header") {
                PoruthamClashHeaderCard(
                    analysis = analysis,
                    lang = lang
                )
            }

            if (nonHarmoniousChecks.isEmpty()) {
                item(key = "porutham_all_harmonious", contentType = "porutham_all_harmonious") {
                    PoruthamAllHarmoniousBannerCard(lang = lang)
                }
            } else {
                items(
                    items = nonHarmoniousChecks,
                    key = { it.id },
                    contentType = { "porutham_clash_row" }
                ) { check ->
                    PoruthamClashCheckRow(
                        check = check,
                        lang = lang
                    )
                }
            }

            item(key = "porutham_timeline", contentType = "porutham_timeline") {
                PoruthamTimelineAndSandhiCard(
                    analysis = analysis,
                    segments = poruthamState.timelineSegments,
                    asymmetricClashes = poruthamState.asymmetricClashes,
                    doubleChallenging = poruthamState.doubleChallengingWindows,
                    sandhiOverlaps = poruthamState.dashaSandhiOverlaps,
                    lang = lang
                )
            }
        }

        item(key = "porutham_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(32.dp))
        }
    }
}

/**
 * Drawer Screen #5: Flattened, virtualized LazyColumn for 36 Verified Rodden AA Study Charts
 * with preserved LazyListState across Mode 1 <-> Study List transitions.
 */
@Composable
private fun Mode5StudyChartsLazyList(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    lazyListState: LazyListState
) {
    val studyState by viewModel.studyChartsState.collectAsStateWithLifecycle()

    val widthDp = LocalConfiguration.current.screenWidthDp
    val horizontalMargin = when {
        widthDp >= 840 -> 32.dp
        widthDp >= 600 -> 24.dp
        else -> 14.dp
    }
    val sectionGap = if (widthDp >= 600) 24.dp else 20.dp
    val availableContentDp = minOf(widthDp, 1080) - (horizontalMargin.value.toInt() * 2)
    val useTwoColumnStudyGrid = availableContentDp >= 640

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 1080.dp),
        contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap)
    ) {
        item(key = "study_filter_header", contentType = "study_filter_header") {
            StudyChartsFilterHeaderCard(
                state = studyState,
                lang = lang,
                onSearchQueryChange = viewModel::updateStudySearchQuery,
                onSelectCategory = viewModel::selectStudyCategory,
                onSelectLagna = viewModel::selectStudyLagnaFilter,
                onClearFilters = viewModel::clearStudyFilters
            )
        }

        if (studyState.isComputing && !studyState.hasComputed) {
            item(key = "study_loading", contentType = "study_loading") {
                StudyChartsLoadingCard(lang = lang)
            }
        } else if (studyState.filteredCards.isEmpty() && studyState.hasComputed) {
            item(key = "study_empty", contentType = "study_empty") {
                StudyChartsEmptyResultCard(
                    lang = lang,
                    onClearFilters = viewModel::clearStudyFilters
                )
            }
        } else if (useTwoColumnStudyGrid) {
            val pairs = studyState.filteredCards.items.chunked(2)
            items(
                items = pairs,
                key = { pair -> "${pair[0].record.id}_${pair.getOrNull(1)?.record?.id ?: "single"}" },
                contentType = { "study_chart_row" }
            ) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    StudyChartItemCard(
                        card = pair[0],
                        lang = lang,
                        onOpenChart = { viewModel.loadStudyChartIntoMode1(pair[0].record) },
                        modifier = Modifier.weight(1f)
                    )
                    val second = pair.getOrNull(1)
                    if (second != null) {
                        StudyChartItemCard(
                            card = second,
                            lang = lang,
                            onOpenChart = { viewModel.loadStudyChartIntoMode1(second.record) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(
                items = studyState.filteredCards.items,
                key = { it.record.id },
                contentType = { "study_chart_card" }
            ) { card ->
                StudyChartItemCard(
                    card = card,
                    lang = lang,
                    onOpenChart = { viewModel.loadStudyChartIntoMode1(card.record) }
                )
            }
        }

        item(key = "study_bottom_spacer", contentType = "spacer") {
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ---- Strictly Isolated Section Scopes (Zero Cascading Recompositions) ----

@Composable
private fun TopAppBarSection(
    viewModel: JyotishViewModel,
    appMode: AppMode,
    appearance: AppearanceUiState,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleButtonPositioned: (Offset) -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    JyotishTopAppBar(
        appMode = appMode,
        ayanamsa = chartState.ayanamsa,
        dashaYearType = chartState.dashaYearType,
        appearance = appearance,
        onOpenDrawer = onOpenDrawer,
        onOpenSettings = onOpenSettings,
        onToggleTheme = onToggleTheme,
        onToggleButtonPositioned = onToggleButtonPositioned
    )
}

@Composable
private fun CalculationSettingsSheetHost(
    viewModel: JyotishViewModel,
    appearance: AppearanceUiState,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    CalculationAndThemeBottomSheet(
        ayanamsa = chartState.ayanamsa,
        dashaYearType = chartState.dashaYearType,
        nodeType = chartState.nodeType,
        selectedPalette = appearance.themePalette,
        isDarkTheme = isDarkTheme,
        lang = appearance.language,
        onAyanamsaChange = viewModel::setAyanamsa,
        onDashaYearTypeChange = viewModel::setDashaYearType,
        onNodeTypeChange = viewModel::setNodeType,
        onSelectPalette = viewModel::selectThemePalette,
        onToggleLanguage = viewModel::toggleLanguage,
        onToggleTheme = onToggleTheme,
        onDismiss = onDismiss
    )
}

@Composable
private fun BirthInputsSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenCitySheet: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        chartState.activeStudyChart?.let { studyRecord ->
            ActiveStudyChartBanner(
                record = studyRecord,
                lang = lang,
                onReturnToStudyList = { viewModel.setAppMode(AppMode.STUDY_CHARTS) },
                onClearStudyChart = viewModel::clearActiveStudyChart
            )
        }
        BirthInputsCard(
            state = chartState,
            lang = lang,
            onDateSelected = viewModel::updateDate,
            onTimeSelected = viewModel::updateTime,
            onNowClicked = viewModel::setNowInActiveTimezone,
            onOpenCitySheet = onOpenCitySheet,
            onCoordsEdited = viewModel::onCoordinatesEdited,
            onSelectManualUtcOffset = viewModel::selectManualUtcOffset,
            onResetAutoTimezone = viewModel::resetToAutoTimezone
        )
    }
}

@Composable
private fun SouthIndianChartSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onOpenSavedProfiles: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val activeDrishti by viewModel.drishtiState.collectAsStateWithLifecycle()
    val dashaSpotlight by viewModel.dashaSpotlightState.collectAsStateWithLifecycle()
    val overlayTransits by viewModel.overlayTransitsState.collectAsStateWithLifecycle()
    val transitsState by viewModel.transitsState.collectAsStateWithLifecycle()
    val colors = LocalJyotishColors.current
    val context = LocalContext.current

    SouthIndianChartCard(
        state = chartState,
        activeDrishtiGraha = activeDrishti,
        dashaSpotlight = dashaSpotlight,
        overlayTransitsOnChart = overlayTransits,
        overlayByRasi = transitsState.overlayByRasi,
        lang = lang,
        onSelectVarga = viewModel::selectVarga,
        onToggleDrishti = viewModel::toggleDrishti,
        onClearDrishti = viewModel::clearDrishti,
        onClearDashaSpotlight = viewModel::clearDashaSpotlight,
        onOpenSavedProfiles = onOpenSavedProfiles,
        onShareChart = {
            val summary = viewModel.buildShareSummaryText()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Thirukanidha Jyotish Chart")
                putExtra(Intent.EXTRA_TEXT, summary)
            }
            context.startActivity(
                Intent.createChooser(
                    sendIntent,
                    context.getString(R.string.share_chart_chooser_title)
                )
            )
        },
        onRequestExport = { format: ExportFormat ->
            viewModel.requestExport(context, format, colors.isDark)
        }
    )
}

@Composable
private fun PlanetaryTableSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val activeDrishti by viewModel.drishtiState.collectAsStateWithLifecycle()

    PlanetaryPositionsTableCard(
        formattedPositions = chartState.formattedPositions,
        parivartanaPairs = chartState.parivartanaPairs,
        selectedVarga = chartState.selectedVarga,
        activeDrishtiGraha = activeDrishti,
        lang = lang,
        onTapGrahaRow = viewModel::toggleDrishti
    )
}

@Composable
private fun DashaHeaderSection(
    viewModel: JyotishViewModel,
    dashaState: com.example.ui.DashaUiState,
    lang: AppLanguage
) {
    val dashaSpotlight by viewModel.dashaSpotlightState.collectAsStateWithLifecycle()
    VimshottariDashaHeaderCard(
        state = dashaState,
        isSpotlightEnabled = dashaSpotlight.isEnabled,
        lang = lang,
        onToggleSpotlight = viewModel::toggleDashaSpotlight,
        onJumpToCurrent = viewModel::jumpToCurrentDasha,
        onLookupSubmit = viewModel::submitDashaDateLookup,
        onClearLookup = viewModel::clearDashaLookup,
        onClearError = viewModel::clearDashaLookupError
    )
}

@Composable
private fun MajorTransitsSection(
    viewModel: JyotishViewModel,
    lang: AppLanguage
) {
    val transitsState by viewModel.transitsState.collectAsStateWithLifecycle()
    val overlayTransits by viewModel.overlayTransitsState.collectAsStateWithLifecycle()

    MajorTransitsStrip(
        state = transitsState,
        overlayTransitsOnChart = overlayTransits,
        lang = lang,
        onToggleOverlay = viewModel::toggleOverlayTransits,
        onResetToToday = viewModel::resetTransitsToToday
    )
}

@Composable
private fun SnackbarAndExportHost(
    viewModel: JyotishViewModel,
    snackbarHostState: SnackbarHostState,
    lang: AppLanguage
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(chartState.snackbarMessage) {
        chartState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    chartState.pendingExportFile?.let { exported ->
        ExportChoiceDialog(
            exported = exported,
            lang = lang,
            onSaveToDevice = { viewModel.savePendingExportToDevice(context) },
            onShare = { viewModel.sharePendingExport(context) },
            onDismiss = viewModel::dismissExportDialog
        )
    }
}

@Composable
private fun CitySearchSheetHost(
    viewModel: JyotishViewModel,
    target: CityPickerTarget,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    CitySearchBottomSheet(
        query = chartState.citySearchQuery,
        results = chartState.citySearchResults,
        isSearching = chartState.isSearchingCities,
        lang = lang,
        onQueryChange = viewModel::onCityQueryChanged,
        onSelectCity = { city ->
            when (target) {
                CityPickerTarget.MODE1_BIRTH -> viewModel.selectCity(city)
                CityPickerTarget.PANCHANGAM -> viewModel.selectPanchangamCity(city)
                CityPickerTarget.PORUTHAM_BRIDE -> viewModel.selectPoruthamCity(true, city)
                CityPickerTarget.PORUTHAM_GROOM -> viewModel.selectPoruthamCity(false, city)
            }
        },
        onDismiss = onDismiss
    )
}

@Composable
private fun SavedProfilesSheetHost(
    viewModel: JyotishViewModel,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SavedProfilesBottomSheet(
        savedProfiles = chartState.savedProfiles,
        profileSearchMeta = chartState.savedProfileSearchMetadata,
        activeProfileId = chartState.activeProfileId,
        activeProfileName = chartState.activeProfileName,
        lang = lang,
        onSaveProfile = { name, notes -> viewModel.saveCurrentChartAsProfile(name, notes) },
        onLoadProfile = viewModel::loadProfile,
        onTogglePinProfile = viewModel::togglePinSavedProfile,
        onRenameOrUpdate = viewModel::renameOrUpdateProfile,
        onDeleteProfile = viewModel::deleteProfile,
        onBackupProfilesToUri = { uri -> viewModel.backupProfilesToUri(context, uri) },
        onRestoreProfilesFromUri = { uri -> viewModel.restoreProfilesFromUri(context, uri) },
        onDismiss = onDismiss
    )
}

@Composable
private fun PoruthamSavedProfilePickerHost(
    viewModel: JyotishViewModel,
    isBride: Boolean,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val chartState by viewModel.chartState.collectAsStateWithLifecycle()
    SavedProfilesBottomSheet(
        savedProfiles = chartState.savedProfiles,
        profileSearchMeta = chartState.savedProfileSearchMetadata,
        activeProfileId = null,
        activeProfileName = null,
        lang = lang,
        isPickerOnly = true,
        onLoadProfile = { profile -> viewModel.loadSavedProfileIntoPorutham(isBride, profile) },
        onDismiss = onDismiss
    )
}
