package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.astro.AppLanguage
import com.example.astro.AppMode
import com.example.astro.AyanamsaType
import com.example.astro.DashaYearType
import com.example.astro.EphemerisEngine
import com.example.astro.GocharaEngine
import com.example.astro.Graha
import com.example.astro.NodeType
import com.example.astro.PanchangamEngine
import com.example.astro.PoruthamEngine
import com.example.astro.TimeMachineMatch
import com.example.astro.VargaType
import com.example.astro.VimshottariDashaEngine
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.data.StudyChartsRepository
import com.example.data.ThemePalette
import com.example.data.ThemePreference
import com.example.ui.AppearanceUiState
import com.example.ui.ChartUiState
import com.example.ui.DashaSpotlightUiState
import com.example.ui.DashaUiState
import com.example.ui.FlatDashaRow
import com.example.ui.FormattedPositionRow
import com.example.ui.FormattedTimeMachineMatch
import com.example.ui.FormattedTransitCard
import com.example.ui.PanchangamUiState
import com.example.ui.PoruthamPersonState
import com.example.ui.PoruthamUiState
import com.example.ui.StudyChartsUiState
import com.example.ui.TimeMachineUiState
import com.example.ui.TransitsUiState
import com.example.ui.components.BirthInputsCard
import com.example.ui.components.DashaFlatRowItem
import com.example.ui.components.JyotishTopAppBar
import com.example.ui.components.MajorTransitsStrip
import com.example.ui.components.PanchangamChandrashtamaCard
import com.example.ui.components.PanchangamDailyTimingsCard
import com.example.ui.components.PanchangamDateAndCityCard
import com.example.ui.components.PanchangamFiveLimbsCard
import com.example.ui.components.PanchangamLiveHoraBannerCard
import com.example.ui.components.PlanetaryPositionsTableCard
import com.example.ui.components.PoruthamClashCheckRow
import com.example.ui.components.PoruthamClashHeaderCard
import com.example.ui.components.PoruthamInputsSection
import com.example.ui.components.PoruthamSideBySideChartsCard
import com.example.ui.components.PoruthamSummaryAndSignaturesCard
import com.example.ui.components.PoruthamTimelineAndSandhiCard
import com.example.ui.components.SouthIndianChartCard
import com.example.ui.components.StudyChartItemCard
import com.example.ui.components.StudyChartsFilterHeaderCard
import com.example.ui.components.TimeMachineControlsCard
import com.example.ui.components.TimeMachineMatchRowItem
import com.example.ui.components.TimeMachineResultsHeaderCard
import com.example.ui.components.TimeMachineSandboxCard
import com.example.ui.components.VimshottariDashaHeaderCard
import com.example.ui.theme.LocalJyotishColors
import com.example.ui.theme.ThirukanidhaTheme
import com.example.ui.toImmutableList
import com.example.ui.toImmutableMap
import com.example.ui.toImmutableSet
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Automated responsive layout verification across 5 device classes × 2 languages (EN & TA)
 * and all 5 primary screens using Compose SemanticsActions.GetTextLayoutResult.
 *
 * Guarantees zero visual overflow and zero ellipsis truncation on static UI labels and
 * astrological data (whitelisting only unbounded user-typed strings such as city/profile names).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ResponsiveZeroTruncationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private data class DeviceConfig(
        val name: String,
        val widthDp: Int,
        val heightDp: Int,
        val fontScale: Float = 1.0f
    )

    private val deviceConfigs = listOf(
        DeviceConfig("FoldableOuter_280x640", 280, 640, 1.0f),
        DeviceConfig("SmallPhone_320x640", 320, 640, 1.0f),
        DeviceConfig("StandardPhoneLargeFont_360x800", 360, 800, 1.25f),
        DeviceConfig("LandscapePhone_800x360", 800, 360, 1.0f),
        DeviceConfig("WideTablet_1024x768", 1024, 768, 1.0f)
    )

    private val allowedEllipsisSubstrings = setOf(
        "Chennai",
        "Madurai",
        "Search name",
        "பெயர், ஊர்",
        "Type city name",
        "ஊர் பெயரை உள்ளிடவும்"
    )

    private object Fixtures {
        val chennai = LocationAndTimezoneService.CHENNAI_DEFAULT
        val birthDt = LocalDateTimeParts(2002, 9, 11, 6, 30, 0)
        val birthEpochMs = LocationAndTimezoneService.localToEpochMillis(birthDt, 330)
        val groomDt = LocalDateTimeParts(1999, 3, 21, 14, 15, 0)
        val groomEpochMs = LocationAndTimezoneService.localToEpochMillis(groomDt, 330)

        val chart = EphemerisEngine.calculateChart(
            epochMillis = birthEpochMs,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE
        )
        val groomChart = EphemerisEngine.calculateChart(
            epochMillis = groomEpochMs,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE
        )

        val formattedPositions = chart.positions.map { pos ->
            FormattedPositionRow(
                position = pos,
                dmsText = pos.formatDms(),
                padaText = pos.pada.toString(),
                isCombust = false,
                isVargottama = false,
                isParivartana = false
            )
        }.toImmutableList()

        val d1BodiesByRasi = chart.positions
            .filter { it.graha != Graha.LAGNA }
            .groupBy { it.rasi.index }
            .mapValues { (_, list) -> list.toImmutableList() }
            .toImmutableMap()

        val groomD1BodiesByRasi = groomChart.positions
            .filter { it.graha != Graha.LAGNA }
            .groupBy { it.rasi.index }
            .mapValues { (_, list) -> list.toImmutableList() }
            .toImmutableMap()

        val chartState = ChartUiState(
            ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE,
            dashaYearType = DashaYearType.SAVANA,
            dateTime = birthDt,
            dateDisplayText = "11/09/2002",
            timeDisplayText = "06:30:00",
            ageBadgeEn = "24 yrs • 3 mos",
            ageBadgeTa = "24 வயது • 3 மாதம்",
            courtyardDateTimeText = "11/09/2002 • 06:30:00",
            courtyardCoordsText = "13.08°N, 80.27°E",
            utcOffsetDisplayText = "UTC+05:30",
            ayanamsaDisplayText = "Lahiri 23°53'",
            cityName = chennai.name,
            latitude = chennai.latitude,
            longitude = chennai.longitude,
            latitudeText = "13.0827",
            longitudeText = "80.2707",
            ianaTimezone = chennai.ianaTimezone,
            utcOffsetMinutes = 330,
            chart = chart,
            formattedPositions = formattedPositions,
            selectedVarga = VargaType.D1,
            vargaBodiesByRasi = d1BodiesByRasi,
            vargaLagnaRasiIndex = chart.lagna.rasi.index
        )

        val gochara = GocharaEngine.computeGocharaSnapshot(
            targetEpochMillis = birthEpochMs + 86_400_000L * 365L * 24L,
            natalMoonRasiIndex = chart.moon.rasi.index,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE,
            isSyncedToDashaDate = false
        )

        val overlayByRasi = gochara.overlayPositions.values
            .groupBy { it.rasi.index }
            .mapValues { (_, list) -> list.toImmutableList() }
            .toImmutableMap()

        val transitsState = TransitsUiState(
            gocharaSnapshot = gochara,
            formattedCards = gochara.cards.map { c ->
                val ketuText = c.ketuSubNoteDegree?.let { deg -> "%.2f°".format(Locale.US, deg) }
                FormattedTransitCard(
                    data = c,
                    compactDegText = c.position.formatCompactDeg(),
                    ketuDegText = ketuText,
                    peyarchiWindowText = "01/2026 – 06/2027"
                )
            }.toImmutableList(),
            overlayByRasi = overlayByRasi,
            isLoadingTransits = false,
            transitTargetDateLabel = "15/09/2026"
        )

        val dashaTree = VimshottariDashaEngine.buildTree(
            birthEpochMillis = birthEpochMs,
            moonSiderealLongitude = chart.moon.siderealLongitude,
            dashaYearType = DashaYearType.SAVANA
        )

        val dashaRows = dashaTree.mahadashas.take(3).mapIndexed { idx, node ->
            FlatDashaRow(
                id = node.id,
                node = node,
                level = node.level,
                lord = node.lord,
                canExpand = true,
                isExpanded = idx == 0,
                isActiveNow = idx == 1,
                progressFraction = if (idx == 1) 0.42f else 0f,
                progressPercentLabel = if (idx == 1) "42%" else "0%",
                isLookupMatch = false,
                isFocusHighlight = idx == 1,
                targetLookupDateLabel = null,
                dateRangeText = "11/09/2002 – 11/09/2018",
                durationLabelEn = "16 yrs",
                durationLabelTa = "16 ஆண்டு"
            )
        }.toImmutableList()

        val dashaState = DashaUiState(
            dashaTree = dashaTree,
            flatVisibleRows = dashaRows
        )

        val panchangamSnapshot = PanchangamEngine.computePanchangam(
            date = birthDt,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            utcOffsetMinutes = 330,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            savedProfiles = emptyList(),
            nowEpochMillis = birthEpochMs
        )

        val panchangamState = PanchangamUiState(
            selectedDate = birthDt,
            cityName = chennai.name,
            latitude = chennai.latitude,
            longitude = chennai.longitude,
            ianaTimezone = chennai.ianaTimezone,
            utcOffsetMinutes = 330,
            utcOffsetDisplayText = "UTC+05:30",
            isComputing = false,
            hasComputed = true,
            isHoraListExpanded = true,
            snapshot = panchangamSnapshot
        )

        val groomDashaTree = VimshottariDashaEngine.buildTree(
            birthEpochMillis = groomEpochMs,
            moonSiderealLongitude = groomChart.moon.siderealLongitude,
            dashaYearType = DashaYearType.SAVANA
        )

        val poruthamAnalysis = PoruthamEngine.analyze(
            brideChart = chart,
            brideDashaTree = dashaTree,
            groomChart = groomChart,
            groomDashaTree = groomDashaTree,
            matchStartYear = 2026,
            nowEpochMillis = birthEpochMs + 86_400_000L * 365L * 24L
        )

        val bridePerson = PoruthamPersonState(
            profileName = null,
            dateTime = birthDt,
            dateDisplayText = "11/09/2002",
            timeDisplayText = "06:30:00",
            ageBadgeEn = "24 yrs",
            ageBadgeTa = "24 வயது",
            cityName = chennai.name,
            latitude = chennai.latitude,
            longitude = chennai.longitude,
            ianaTimezone = chennai.ianaTimezone,
            utcOffsetMinutes = 330,
            utcOffsetDisplayText = "UTC+05:30",
            chart = chart,
            d1BodiesByRasi = d1BodiesByRasi,
            lagnaRasiIndex = chart.lagna.rasi.index
        )

        val groomPerson = PoruthamPersonState(
            profileName = null,
            dateTime = groomDt,
            dateDisplayText = "21/03/1999",
            timeDisplayText = "14:15:00",
            ageBadgeEn = "27 yrs",
            ageBadgeTa = "27 வயது",
            cityName = chennai.name,
            latitude = chennai.latitude,
            longitude = chennai.longitude,
            ianaTimezone = chennai.ianaTimezone,
            utcOffsetMinutes = 330,
            utcOffsetDisplayText = "UTC+05:30",
            chart = groomChart,
            d1BodiesByRasi = groomD1BodiesByRasi,
            lagnaRasiIndex = groomChart.lagna.rasi.index
        )

        val poruthamState = PoruthamUiState(
            bride = bridePerson,
            groom = groomPerson,
            matchStartYear = 2026,
            showSideBySideCharts = true,
            isComputing = false,
            hasComputed = true,
            analysis = poruthamAnalysis,
            clashChecks = poruthamAnalysis.clashChecks.toImmutableList(),
            timelineSegments = poruthamAnalysis.timelineSegments.toImmutableList(),
            asymmetricClashes = poruthamAnalysis.asymmetricClashes.toImmutableList(),
            doubleChallengingWindows = poruthamAnalysis.doubleChallengingWindows.toImmutableList(),
            dashaSandhiOverlaps = poruthamAnalysis.dashaSandhiOverlaps.toImmutableList()
        )

        val sampleTmMatch = FormattedTimeMachineMatch(
            key = "sample_tm_match_0",
            match = TimeMachineMatch(
                startMillis = birthEpochMs,
                endMillis = birthEpochMs + 86_400_000L * 10L,
                matchedCount = 3,
                totalConstraints = 4,
                isPartial = true
            ),
            windowText = "19 Oct 2002 05:30 — 29 Oct 2002 05:30",
            durationDaysEn = "10.0 days",
            durationDaysTa = "10.0 நாள்"
        )

        val timeMachineState = TimeMachineUiState(
            sandboxPlacements = mapOf(
                Graha.LAGNA to 0,
                Graha.SUN to 4,
                Graha.MOON to 1,
                Graha.JUPITER to 3
            ).toImmutableMap(),
            selectedPoolGraha = Graha.MARS,
            tmStartYearText = "1980",
            tmEndYearText = "2050",
            tmLocation = chennai,
            tmHasSearched = true,
            tmIsPartialFallback = true,
            tmTotalFound = 1,
            formattedMatches = listOf(sampleTmMatch).toImmutableList()
        )

        val studyCards = StudyChartsRepository.computeAllCards(
            AyanamsaType.THIRUKANIDHA,
            NodeType.TRUE
        ).take(2)

        val studyState = StudyChartsUiState(
            isComputing = false,
            hasComputed = true,
            allCards = studyCards.toImmutableList(),
            filteredCards = studyCards.toImmutableList()
        )
    }

    @Test
    fun birthChart_zeroTruncationAcrossDevicesAndLanguages() {
        verifyScreenAcrossMatrix(AppMode.BIRTH_CHART) { lang ->
            BirthInputsCard(
                state = Fixtures.chartState,
                lang = lang,
                onDateSelected = { _, _, _ -> },
                onTimeSelected = { _, _, _ -> },
                onNowClicked = {},
                onOpenCitySheet = {},
                onCoordsEdited = { _, _ -> },
                onSelectManualUtcOffset = {},
                onResetAutoTimezone = {}
            )
            SouthIndianChartCard(
                state = Fixtures.chartState,
                activeDrishtiGraha = Graha.JUPITER,
                dashaSpotlight = DashaSpotlightUiState(
                    isEnabled = true,
                    mdLord = Graha.MERCURY,
                    bdLord = Graha.VENUS,
                    mdOwnedRasis = setOf(2, 5).toImmutableSet(),
                    bdOwnedRasis = setOf(1, 6).toImmutableSet(),
                    relationLabelEn = "Friend (1/9)",
                    relationLabelTa = "நட்பு (1/9)"
                ),
                overlayTransitsOnChart = true,
                overlayByRasi = Fixtures.transitsState.overlayByRasi,
                lang = lang,
                onSelectVarga = {},
                onToggleDrishti = {},
                onClearDrishti = {},
                onClearDashaSpotlight = {},
                onOpenSavedProfiles = {},
                onShareChart = {},
                onRequestExport = {}
            )
            PlanetaryPositionsTableCard(
                formattedPositions = Fixtures.chartState.formattedPositions,
                parivartanaPairs = Fixtures.chartState.parivartanaPairs,
                selectedVarga = VargaType.D1,
                activeDrishtiGraha = Graha.JUPITER,
                lang = lang,
                onTapGrahaRow = {}
            )
            MajorTransitsStrip(
                state = Fixtures.transitsState,
                overlayTransitsOnChart = true,
                lang = lang,
                onToggleOverlay = {},
                onResetToToday = {}
            )
            VimshottariDashaHeaderCard(
                state = Fixtures.dashaState,
                isSpotlightEnabled = true,
                lang = lang,
                onToggleSpotlight = {},
                onJumpToCurrent = {},
                onLookupSubmit = {},
                onClearLookup = {},
                onClearError = {}
            )
            Fixtures.dashaRows.items.forEach { row ->
                DashaFlatRowItem(
                    row = row,
                    lang = lang,
                    onToggleNode = {}
                )
            }
        }
    }

    @Test
    fun panchangam_zeroTruncationAcrossDevicesAndLanguages() {
        verifyScreenAcrossMatrix(AppMode.PANCHANGAM) { lang ->
            PanchangamDateAndCityCard(
                state = Fixtures.panchangamState,
                lang = lang,
                onStepDay = {},
                onToday = {},
                onPickDate = { _, _, _ -> },
                onOpenCityPicker = {}
            )
            PanchangamLiveHoraBannerCard(
                snapshot = Fixtures.panchangamSnapshot,
                isExpanded = false,
                lang = lang,
                onToggleExpanded = {}
            )
            PanchangamFiveLimbsCard(
                snapshot = Fixtures.panchangamSnapshot,
                lang = lang
            )
            PanchangamDailyTimingsCard(
                snapshot = Fixtures.panchangamSnapshot,
                lang = lang
            )
            PanchangamChandrashtamaCard(
                chandrashtama = Fixtures.panchangamSnapshot.chandrashtama,
                lang = lang
            )
        }
    }

    @Test
    fun porutham_zeroTruncationAcrossDevicesAndLanguages() {
        verifyScreenAcrossMatrix(AppMode.PORUTHAM) { lang ->
            PoruthamInputsSection(
                state = Fixtures.poruthamState,
                lang = lang,
                onRequestLoadProfileSheet = {},
                onDateSelected = { _, _, _, _ -> },
                onTimeSelected = { _, _, _, _ -> },
                onOpenCityPicker = {},
                onSwap = {},
                onUpdateStartYear = {},
                onToggleSideBySide = {}
            )
            PoruthamSideBySideChartsCard(
                bride = Fixtures.bridePerson,
                groom = Fixtures.groomPerson,
                lang = lang
            )
            PoruthamSummaryAndSignaturesCard(
                analysis = Fixtures.poruthamAnalysis,
                isComputing = false,
                lang = lang
            )
            PoruthamClashHeaderCard(
                analysis = Fixtures.poruthamAnalysis,
                lang = lang
            )
            Fixtures.poruthamAnalysis.clashChecks.take(2).forEach { check ->
                PoruthamClashCheckRow(check = check, lang = lang)
            }
            PoruthamTimelineAndSandhiCard(
                analysis = Fixtures.poruthamAnalysis,
                segments = Fixtures.poruthamState.timelineSegments,
                asymmetricClashes = Fixtures.poruthamState.asymmetricClashes,
                doubleChallenging = Fixtures.poruthamState.doubleChallengingWindows,
                sandhiOverlaps = Fixtures.poruthamState.dashaSandhiOverlaps,
                lang = lang
            )
        }
    }

    @Test
    fun timeMachine_zeroTruncationAcrossDevicesAndLanguages() {
        verifyScreenAcrossMatrix(AppMode.TIME_MACHINE) { lang ->
            TimeMachineSandboxCard(
                state = Fixtures.timeMachineState,
                lang = lang,
                onSelectPoolGraha = {},
                onPlaceGrahaInRasi = { _, _ -> },
                onRemoveGraha = {},
                onClearSandbox = {}
            )
            TimeMachineControlsCard(
                state = Fixtures.timeMachineState,
                lang = lang,
                onUpdateYears = { _, _ -> },
                onSelectLocation = {},
                onToggleOverridePartial = {},
                onStartSearch = {},
                onCancelSearch = {}
            )
            TimeMachineResultsHeaderCard(
                state = Fixtures.timeMachineState,
                lang = lang
            )
            Fixtures.timeMachineState.formattedMatches.items.forEachIndexed { idx, item ->
                TimeMachineMatchRowItem(
                    item = item,
                    index = idx,
                    lang = lang,
                    onLoadMatch = {}
                )
            }
        }
    }

    @Test
    fun studyCharts_zeroTruncationAcrossDevicesAndLanguages() {
        verifyScreenAcrossMatrix(AppMode.STUDY_CHARTS) { lang ->
            StudyChartsFilterHeaderCard(
                state = Fixtures.studyState,
                lang = lang,
                onSearchQueryChange = {},
                onSelectCategory = {},
                onSelectLagna = {},
                onClearFilters = {}
            )
            Fixtures.studyCards.forEach { card ->
                StudyChartItemCard(
                    card = card,
                    lang = lang,
                    onOpenChart = {}
                )
            }
        }
    }

    private fun verifyScreenAcrossMatrix(
        mode: AppMode,
        screenContent: @Composable (AppLanguage) -> Unit
    ) {
        val baseConfig = ApplicationProvider.getApplicationContext<Context>().resources.configuration
        var activeCombo by mutableStateOf(Pair(AppLanguage.EN, deviceConfigs.first()))

        composeTestRule.setContent {
            val (lang, cfg) = activeCombo
            val overrideConfig = Configuration(baseConfig).apply {
                screenWidthDp = cfg.widthDp
                screenHeightDp = cfg.heightDp
                fontScale = cfg.fontScale
            }
            val hMargin = when {
                cfg.widthDp >= 840 -> 32.dp
                cfg.widthDp >= 600 -> 24.dp
                else -> 14.dp
            }
            val appearance = AppearanceUiState(
                themePreference = ThemePreference.DARK,
                themePalette = ThemePalette.CELESTIAL_GOLD,
                language = lang
            )

            key(lang, cfg.name) {
                CompositionLocalProvider(
                    LocalConfiguration provides overrideConfig,
                    LocalDensity provides Density(density = 1f, fontScale = cfg.fontScale)
                ) {
                    ThirukanidhaTheme(
                        themePreference = appearance.themePreference,
                        themePalette = appearance.themePalette,
                        language = appearance.language
                    ) {
                        val colors = LocalJyotishColors.current
                        Box(
                            modifier = Modifier
                                .wrapContentSize(unbounded = true)
                                .requiredSize(cfg.widthDp.dp, cfg.heightDp.dp)
                                .background(colors.background)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                JyotishTopAppBar(
                                    appMode = mode,
                                    ayanamsa = AyanamsaType.THIRUKANIDHA,
                                    dashaYearType = DashaYearType.SAVANA,
                                    appearance = appearance,
                                    onOpenDrawer = {},
                                    onOpenSettings = {},
                                    onToggleTheme = {}
                                )
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 1080.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = hMargin, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    screenContent(lang)
                                }
                            }
                        }
                    }
                }
            }
        }

        val violations = mutableListOf<String>()
        for (lang in listOf(AppLanguage.EN, AppLanguage.TA)) {
            for (cfg in deviceConfigs) {
                composeTestRule.runOnIdle {
                    activeCombo = Pair(lang, cfg)
                }
                // Allow LiveFitText monotonic step-down callbacks to converge fully.
                repeat(12) {
                    composeTestRule.mainClock.advanceTimeByFrame()
                    composeTestRule.waitForIdle()
                }

                val rootNode = composeTestRule.onRoot(useUnmergedTree = true).fetchSemanticsNode()
                val queue = ArrayDeque<SemanticsNode>()
                queue.add(rootNode)

                while (queue.isNotEmpty()) {
                    val node = queue.removeFirst()
                    val textList = node.config.getOrNull(SemanticsProperties.Text)
                    val getLayoutAction = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)
                    if (!textList.isNullOrEmpty() && getLayoutAction != null) {
                        val renderedText = textList.joinToString("") { it.text }.trim()
                        val isAllowed = renderedText.isEmpty() ||
                            allowedEllipsisSubstrings.any { renderedText.contains(it, ignoreCase = true) }
                        if (!isAllowed) {
                            val results = mutableListOf<TextLayoutResult>()
                            val ok = getLayoutAction.action?.invoke(results) ?: false
                            if (ok && results.isNotEmpty()) {
                                val layout = results.first()
                                val anyEllipsized = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
                                if (renderedText.endsWith("…") || anyEllipsized) {
                                    violations.add(
                                        "[${mode.name}/${lang.name}/${cfg.name}] Ellipsis on: \"$renderedText\" (size=${layout.layoutInput.style.fontSize}, box=${layout.size.width}x${layout.size.height}, maxIntrW=${layout.multiParagraph.maxIntrinsicWidth})"
                                    )
                                }
                                val maxLineWidth = (0 until layout.lineCount)
                                    .maxOfOrNull { layout.getLineRight(it) - layout.getLineLeft(it) } ?: 0f
                                val maxIntrW = layout.multiParagraph.maxIntrinsicWidth
                                val isWidthClipped = maxLineWidth > layout.size.width + 1f ||
                                    (layout.layoutInput.maxLines == 1 && maxIntrW > layout.size.width + 1f) ||
                                    layout.lineCount > layout.layoutInput.maxLines
                                val isHeightClipped = layout.didOverflowHeight
                                if (isWidthClipped || isHeightClipped) {
                                    violations.add(
                                        "[${mode.name}/${lang.name}/${cfg.name}] Overflow (w=$isWidthClipped, h=$isHeightClipped) on: \"$renderedText\" (size=${layout.layoutInput.style.fontSize}, lines=${layout.lineCount}/${layout.layoutInput.maxLines}, box=${layout.size.width}x${layout.size.height}, avail=${layout.layoutInput.constraints.maxWidth}x${layout.layoutInput.constraints.maxHeight}, maxIntrW=$maxIntrW, maxLineW=$maxLineWidth)"
                                    )
                                }
                            }
                        }
                    }
                    queue.addAll(node.children)
                }
            }
        }
        if (violations.isNotEmpty()) {
            fail("Found ${violations.size} truncation/overflow violation(s):\n" + violations.distinct().take(60).joinToString("\n"))
        }
    }
}
