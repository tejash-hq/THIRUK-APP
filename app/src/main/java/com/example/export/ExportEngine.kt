package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.astro.ActiveDashaPath
import com.example.astro.AppLanguage
import com.example.astro.AstroConstants
import com.example.astro.ChartCalculation
import com.example.astro.DashaNode
import com.example.astro.DashaYearType
import com.example.astro.Dignity
import com.example.astro.Graha
import com.example.astro.PlanetaryPosition
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VargaType
import com.example.astro.VimshottariDashaEngine
import com.example.astro.VimshottariTree
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class ExportFormat { PNG, PDF }

data class ExportPayload(
    val profileName: String?,
    val dateTime: LocalDateTimeParts,
    val utcOffsetMinutes: Int,
    val ianaTimezone: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val chart: ChartCalculation,
    val dashaTree: VimshottariTree,
    val nowEpochMillis: Long,
    val isDarkTheme: Boolean,
    val language: AppLanguage,
    val dashaYearType: DashaYearType = DashaYearType.SAVANA,
    val selectedVarga: VargaType = VargaType.D1,
    val activeDashaPath: ActiveDashaPath? = null
)

@Immutable
data class GeneratedExportFile(
    val file: File,
    val fileName: String,
    val mimeType: String,
    val format: ExportFormat
)

/**
 * 100% offline native Canvas exporter delivering:
 * - Warm Ivory & Antique Gold **2-Page A4 PDF** (Observatory Monograph / Heritage Almanac)
 * - High-DPI **1440px Warm Ivory PNG Monograph Card** with dynamic exact-fit height
 * using bundled Arrakis Display, Plus Jakarta Sans, and Noto Sans Tamil fonts.
 */
object ExportEngine {

    // True A4 Portrait PDF dimensions in PostScript points (210mm x 297mm @ 72pt/in)
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    // High-resolution 150 DPI A4 virtual coordinate grid used for PDF drawing
    private const val PDF_GRID_W = 1240f
    private const val PDF_GRID_H = 1754f
    private const val PDF_MARGIN_X = 64f
    private const val PDF_MARGIN_Y = 56f
    private const val PDF_CHART_SIZE = 536f
    private const val PDF_CHART_GAP = 40f

    // Retina-crisp PNG Monograph Card width (height computed dynamically to exact content fit)
    private const val PNG_WIDTH_PX = 1440
    private const val PNG_FRAME_OUTER_INSET = 24f
    private const val PNG_FRAME_INNER_INSET = 30.5f // 1.5px outer rule + 5px gap
    private const val PNG_MARGIN_X = 80f
    private const val PNG_MARGIN_Y = 64f
    private const val PNG_CHART_SIZE = 616f
    private const val PNG_CHART_GAP = 48f

    /**
     * Style B: Deep Obsidian Crown & Archival Alabaster Monograph palette shared across PDF & PNG editions.
     */
    private object PdfPalette {
        val obsidianCrown: Int = Color.parseColor("#0B0F19")
        val crownGold: Int = Color.parseColor("#F59E0B")
        val crownTextPrimary: Int = Color.parseColor("#F8FAFC")
        val crownTextSecondary: Int = Color.parseColor("#CBD5E1")

        val paper: Int = Color.parseColor("#FCFBF7")
        val stoneBand: Int = Color.parseColor("#EDE8DC")
        val zebraTint: Int = Color.parseColor("#F6F3EC")
        val inkPrimary: Int = Color.parseColor("#0B0F19")
        val inkSecondary: Int = Color.parseColor("#475569")
        val antiqueGold: Int = Color.parseColor("#8C5808")
        val ruleGold: Int = Color.parseColor("#B8862D")
        val hairline: Int = Color.parseColor("#C8BCA6")
        val upcomingInk: Int = Color.parseColor("#4338CA")

        fun planetJewelColor(graha: Graha): Int = when (graha) {
            Graha.SUN -> Color.parseColor("#B45309")
            Graha.MOON -> Color.parseColor("#4338CA")
            Graha.MARS -> Color.parseColor("#B91C1C")
            Graha.MERCURY -> Color.parseColor("#047857")
            Graha.JUPITER -> Color.parseColor("#C2410C")
            Graha.VENUS -> Color.parseColor("#BE185D")
            Graha.SATURN -> Color.parseColor("#1D4ED8")
            Graha.RAHU -> Color.parseColor("#6D28D9")
            Graha.KETU -> Color.parseColor("#0F766E")
            Graha.LAGNA -> Color.parseColor("#0E7490")
        }

        fun dignityDotColor(dignity: Dignity): Int = when (dignity) {
            Dignity.EXALTED -> Color.parseColor("#047857")
            Dignity.MOOLATRIKONA -> Color.parseColor("#0E7490")
            Dignity.OWN_SIGN -> Color.parseColor("#1D4ED8")
            Dignity.FRIENDLY -> Color.parseColor("#15803D")
            Dignity.NEUTRAL -> Color.parseColor("#64748B")
            Dignity.ENEMY -> Color.parseColor("#C2410C")
            Dignity.DEBILITATED -> Color.parseColor("#B91C1C")
            Dignity.NONE -> Color.parseColor("#64748B")
        }
    }

    /**
     * Reusable pre-allocated Paint & Path container to eliminate allocations during Canvas drawing.
     */
    private class DrawContext(
        val fill: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL },
        val stroke: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE },
        val text: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            fontFeatureSettings = "tnum"
        },
        val rect: RectF = RectF(),
        val diamondPath: Path = Path(),
        val dateFmt: SimpleDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    ) {
        fun fmtDate(epochMs: Long, utcOffsetMinutes: Int): String =
            dateFmt.format(Date(epochMs + utcOffsetMinutes * 60_000L))
    }

    private class Fonts(context: Context, language: AppLanguage) {
        private val arrakisBold = ResourcesCompat.getFont(context, R.font.arrakis_display_bold) ?: Typeface.SANS_SERIF
        private val arrakisMedium = ResourcesCompat.getFont(context, R.font.arrakis_display_medium) ?: Typeface.SANS_SERIF
        private val duneBold = ResourcesCompat.getFont(context, R.font.dune_tamil_bold) ?: Typeface.SANS_SERIF
        private val duneMedium = ResourcesCompat.getFont(context, R.font.dune_tamil_medium) ?: Typeface.SANS_SERIF
        private val jakarta = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        private val jakartaBold = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) ?: jakarta
        private val tamil = ResourcesCompat.getFont(context, R.font.noto_sans_tamil) ?: Typeface.SANS_SERIF
        private val tamilBold = ResourcesCompat.getFont(context, R.font.noto_sans_tamil_bold) ?: tamil

        val isTamil: Boolean = language == AppLanguage.TA

        val displayBold: Typeface = Typeface.create(if (isTamil) duneBold else arrakisBold, Typeface.NORMAL)
        val displayMedium: Typeface = Typeface.create(if (isTamil) duneMedium else arrakisMedium, Typeface.NORMAL)
        val bodyNormal: Typeface = Typeface.create(if (isTamil) tamil else jakarta, Typeface.NORMAL)
        val bodyBold: Typeface = Typeface.create(if (isTamil) tamilBold else jakartaBold, Typeface.NORMAL)
        val numericNormal: Typeface = Typeface.create(jakarta, Typeface.NORMAL)
        val numericBold: Typeface = Typeface.create(jakartaBold, Typeface.NORMAL)

        fun displaySize(enSizePx: Float): Float = if (isTamil) (enSizePx - 1.5f).coerceAtLeast(10f) else enSizePx
    }

    private data class LedgerRowData(
        val pos: PlanetaryPosition,
        val houseNumber: Int,
        val dmsText: String,
        val tagsText: String
    )

    private fun buildFileBaseName(payload: ExportPayload): String {
        val raw = payload.profileName?.trim().takeIf { !it.isNullOrBlank() }
            ?: "%04d%02d%02d_%02d%02d".format(
                Locale.US,
                payload.dateTime.year, payload.dateTime.month, payload.dateTime.day,
                payload.dateTime.hour, payload.dateTime.minute
            )
        val safe = raw.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "Chart" }
        return "Thirukanidham_Chart_$safe"
    }

    suspend fun generateExport(
        context: Context,
        payload: ExportPayload,
        format: ExportFormat
    ): GeneratedExportFile = withContext(Dispatchers.Default) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val base = buildFileBaseName(payload)
        val fonts = Fonts(context, payload.language)
        val dc = DrawContext()

        if (format == ExportFormat.PNG) {
            val fileName = "$base.png"
            val outFile = File(dir, fileName)
            val bmp = renderHoroscopePng(payload, fonts, dc)
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()
            GeneratedExportFile(outFile, fileName, "image/png", ExportFormat.PNG)
        } else {
            val fileName = "$base.pdf"
            val outFile = File(dir, fileName)
            val pdf = PdfDocument()

            // Page 1: Editorial Masthead, Twin D1 + D9 Charts, Summary Strip & 7-Col Planetary Ledger
            val p1Info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
            val p1 = pdf.startPage(p1Info)
            p1.canvas.save()
            val pdfScale = A4_WIDTH_PT.toFloat() / PDF_GRID_W
            p1.canvas.scale(pdfScale, pdfScale)
            drawPdfPage1(p1.canvas, payload, fonts, dc)
            p1.canvas.restore()
            pdf.finishPage(p1)

            // Page 2: Complete 9 Mahadasha Master Ledger + Active Mahadasha 9 Bhukti Breakdown
            val p2Info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 2).create()
            val p2 = pdf.startPage(p2Info)
            p2.canvas.save()
            p2.canvas.scale(pdfScale, pdfScale)
            drawPdfPage2(p2.canvas, payload, fonts, dc)
            p2.canvas.restore()
            pdf.finishPage(p2)

            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
            pdf.close()
            GeneratedExportFile(outFile, fileName, "application/pdf", ExportFormat.PDF)
        }
    }

    /**
     * Zero-permission Save to Device (Downloads via MediaStore on API 29+, app downloads on API 24-28).
     */
    suspend fun saveToDeviceDownloads(
        context: Context,
        exported: GeneratedExportFile
    ): String = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, exported.fileName)
                put(MediaStore.Downloads.MIME_TYPE, exported.mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ThirukanidhaJyotish")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create MediaStore record")
            resolver.openOutputStream(uri)?.use { out ->
                exported.file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/ThirukanidhaJyotish/${exported.fileName}"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val dest = File(dir, exported.fileName)
            exported.file.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun launchShareIntent(context: Context, exported: GeneratedExportFile) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            exported.file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = exported.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, exported.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_export_chooser_title))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    // =========================================================================
    //  WARM IVORY PNG MONOGRAPH CARD (1440px wide, dynamic exact-fit height)
    // =========================================================================

    private fun renderHoroscopePng(
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext
    ): Bitmap {
        val mastheadH = 148f
        val summaryH = 108f
        val ledgerHeadingH = 38f
        val ledgerHeaderH = 52f
        val ledgerRowH = 60f
        val ledgerTotalH = ledgerHeaderH + ledgerRowH * payload.chart.positions.size
        val colophonH = 74f

        val totalHeight = (
            PNG_MARGIN_Y +
                mastheadH +
                36f +
                PNG_CHART_SIZE +
                36f +
                summaryH +
                36f +
                ledgerHeadingH +
                ledgerTotalH +
                28f +
                colophonH +
                PNG_MARGIN_Y
            ).toInt()

        val bmp = Bitmap.createBitmap(PNG_WIDTH_PX, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPngMonograph(canvas, PNG_WIDTH_PX.toFloat(), totalHeight.toFloat(), payload, fonts, dc)
        return bmp
    }

    private fun drawPngMonograph(
        canvas: Canvas,
        width: Float,
        height: Float,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext
    ) {
        val lang = payload.language
        val contentW = width - PNG_MARGIN_X * 2f

        // Edge-to-edge warm archival ivory paper
        canvas.drawColor(PdfPalette.paper)

        // Inset double archival-gold border (outer 1.5px ruleGold + 5px gap + inner 0.75px hairline)
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1.5f
        dc.rect.set(
            PNG_FRAME_OUTER_INSET,
            PNG_FRAME_OUTER_INSET,
            width - PNG_FRAME_OUTER_INSET,
            height - PNG_FRAME_OUTER_INSET
        )
        canvas.drawRect(dc.rect, dc.stroke)

        dc.stroke.color = PdfPalette.hairline
        dc.stroke.strokeWidth = 0.75f
        dc.rect.set(
            PNG_FRAME_INNER_INSET,
            PNG_FRAME_INNER_INSET,
            width - PNG_FRAME_INNER_INSET,
            height - PNG_FRAME_INNER_INSET
        )
        canvas.drawRect(dc.rect, dc.stroke)

        var y = PNG_MARGIN_Y

        // 1. Editorial Masthead (with centered antique-gold diamond rule)
        y = drawEditorialMasthead(
            canvas = canvas,
            centerX = width / 2f,
            left = PNG_MARGIN_X,
            right = width - PNG_MARGIN_X,
            top = y,
            payload = payload,
            fonts = fonts,
            dc = dc,
            isPng = true
        )
        y += 36f

        // 2. Twin Side-by-Side South Indian Charts (616x616, 48px gap)
        val rightVarga = if (payload.selectedVarga == VargaType.D1) VargaType.D9 else payload.selectedVarga
        drawVargaSquareChart(
            canvas = canvas,
            left = PNG_MARGIN_X,
            top = y,
            size = PNG_CHART_SIZE,
            varga = VargaType.D1,
            payload = payload,
            fonts = fonts,
            dc = dc,
            rasiLabelPx = 13f,
            houseLabelPx = 13f,
            courtyardTitlePx = 21f,
            courtyardMetaPx = 13.5f,
            planetFontScale = 1.15f
        )
        drawVargaSquareChart(
            canvas = canvas,
            left = PNG_MARGIN_X + PNG_CHART_SIZE + PNG_CHART_GAP,
            top = y,
            size = PNG_CHART_SIZE,
            varga = rightVarga,
            payload = payload,
            fonts = fonts,
            dc = dc,
            rasiLabelPx = 13f,
            houseLabelPx = 13f,
            courtyardTitlePx = 21f,
            courtyardMetaPx = 13.5f,
            planetFontScale = 1.15f
        )
        y += PNG_CHART_SIZE + 36f

        // 3. 4-Column Natal Key Strip
        val activePath = payload.activeDashaPath
            ?: VimshottariDashaEngine.findActiveAntaramPath(payload.dashaTree, payload.nowEpochMillis)
        y = drawNatalSummaryStrip(
            canvas = canvas,
            left = PNG_MARGIN_X,
            top = y,
            width = contentW,
            height = 108f,
            payload = payload,
            fonts = fonts,
            dc = dc,
            preferActiveDashaInFourthCol = true,
            activePath = activePath,
            labelSizePx = 12f,
            valueSizePx = 17.5f,
            subValueSizePx = 13f
        )
        y += 36f

        // 4. Section Title + 7-Column Editorial Planetary Positions Ledger
        drawSectionHeading(
            canvas = canvas,
            left = PNG_MARGIN_X,
            baselineY = y + 20f,
            text = if (lang == AppLanguage.TA) "கிரக நிலைகள்" else "PLANETARY POSITIONS",
            fonts = fonts,
            dc = dc,
            fontSizePx = 15f
        )
        y += 38f

        val rows = buildLedgerRows(payload.chart, lang)
        y = drawPlanetaryLedger(
            canvas = canvas,
            left = PNG_MARGIN_X,
            top = y,
            width = contentW,
            headerH = 52f,
            rowH = 60f,
            rows = rows,
            lang = lang,
            fonts = fonts,
            dc = dc,
            headerFontPx = 12.5f,
            bodyFontPx = 15.5f,
            tagFontPx = 11.5f,
            dotRadiusPx = 4.5f
        )
        y += 28f

        // 5. Colophon Signature & Legend
        drawLegendAndColophon(
            canvas = canvas,
            centerX = width / 2f,
            left = PNG_MARGIN_X,
            right = width - PNG_MARGIN_X,
            top = y,
            legendText = if (lang == AppLanguage.TA) {
                "(அ) அஸ்தமனம்  •  (வ.உ) வர்க்கோத்தமம்  •  (ப) பரிவர்த்தனை  •  (வ) வக்கிரம்"
            } else {
                "(C) Combust  •  (V) Vargottama  •  (P) Parivartana  •  (R) Retrograde"
            },
            colophonText = if (lang == AppLanguage.TA) {
                "திருக்கணிதம்  •  துல்லிய VSOP87D / ELP-2000B வானியல் கணக்கீடு"
            } else {
                "THIRUKANIDHAM  •  PRECISION VSOP87D / ELP-2000B EPHEMERIS"
            },
            fonts = fonts,
            dc = dc,
            legendSizePx = 12.5f,
            colophonSizePx = 13f
        )
    }

    // =========================================================================
    //  2-PAGE A4 PDF — PAGE 1: MASTHEAD, TWIN D1+D9 CHARTS & PLANETARY LEDGER
    // =========================================================================

    private fun drawPdfPage1(
        canvas: Canvas,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext
    ) {
        val lang = payload.language
        val contentW = PDF_GRID_W - PDF_MARGIN_X * 2f

        canvas.drawColor(PdfPalette.paper)

        var y = PDF_MARGIN_Y

        // 1. Editorial Masthead (double antique-gold top rule + hairline bottom rule)
        y = drawEditorialMasthead(
            canvas = canvas,
            centerX = PDF_GRID_W / 2f,
            left = PDF_MARGIN_X,
            right = PDF_GRID_W - PDF_MARGIN_X,
            top = y,
            payload = payload,
            fonts = fonts,
            dc = dc,
            isPng = false
        )
        y += 34f

        // 2. Twin Side-by-Side South Indian Charts: D1 Rasi (Left) & D9 Navamsa (Right)
        drawVargaSquareChart(
            canvas = canvas,
            left = PDF_MARGIN_X,
            top = y,
            size = PDF_CHART_SIZE,
            varga = VargaType.D1,
            payload = payload,
            fonts = fonts,
            dc = dc,
            rasiLabelPx = 11f,
            houseLabelPx = 11f,
            courtyardTitlePx = 18f,
            courtyardMetaPx = 12f,
            planetFontScale = 1.0f
        )
        drawVargaSquareChart(
            canvas = canvas,
            left = PDF_MARGIN_X + PDF_CHART_SIZE + PDF_CHART_GAP,
            top = y,
            size = PDF_CHART_SIZE,
            varga = VargaType.D9,
            payload = payload,
            fonts = fonts,
            dc = dc,
            rasiLabelPx = 11f,
            houseLabelPx = 11f,
            courtyardTitlePx = 18f,
            courtyardMetaPx = 12f,
            planetFontScale = 1.0f
        )
        y += PDF_CHART_SIZE + 34f

        // 3. 4-Column Summary Strip (Lagna, Janma Rasi, Birth Nakshatra & Pada, Balance at Birth)
        y = drawNatalSummaryStrip(
            canvas = canvas,
            left = PDF_MARGIN_X,
            top = y,
            width = contentW,
            height = 98f,
            payload = payload,
            fonts = fonts,
            dc = dc,
            preferActiveDashaInFourthCol = false,
            activePath = null,
            labelSizePx = 10.5f,
            valueSizePx = 15.5f,
            subValueSizePx = 12f
        )
        y += 36f

        // 4. Refined 7-Column Planetary Positions Ledger
        drawSectionHeading(
            canvas = canvas,
            left = PDF_MARGIN_X,
            baselineY = y + 18f,
            text = if (lang == AppLanguage.TA) "கிரக நிலைகள் — D1 ராசி" else "PLANETARY POSITIONS — D1 RASI",
            fonts = fonts,
            dc = dc,
            fontSizePx = 13.5f
        )
        y += 34f

        val rows = buildLedgerRows(payload.chart, lang)
        drawPlanetaryLedger(
            canvas = canvas,
            left = PDF_MARGIN_X,
            top = y,
            width = contentW,
            headerH = 46f,
            rowH = 56f,
            rows = rows,
            lang = lang,
            fonts = fonts,
            dc = dc,
            headerFontPx = 11f,
            bodyFontPx = 14f,
            tagFontPx = 10.5f,
            dotRadiusPx = 4f
        )

        // 5. Footnote & Page Colophon pinned crisply inside bottom margin
        drawLegendAndColophon(
            canvas = canvas,
            centerX = PDF_GRID_W / 2f,
            left = PDF_MARGIN_X,
            right = PDF_GRID_W - PDF_MARGIN_X,
            top = PDF_GRID_H - PDF_MARGIN_Y - 62f,
            legendText = if (lang == AppLanguage.TA) {
                "(அ) அஸ்தமனம்  •  (வ.உ) வர்க்கோத்தமம்  •  (ப) பரிவர்த்தனை  •  (வ) வக்கிரம்"
            } else {
                "(C) Combust  •  (V) Vargottama  •  (P) Parivartana  •  (R) Retrograde"
            },
            colophonText = if (lang == AppLanguage.TA) {
                "திருக்கணிதம்  •  ஆஃப்லைன் VSOP87D / ELP-2000B வானியல் கணக்கீடு  •  பக்கம் 1 / 2"
            } else {
                "Thirukanidham  •  Offline VSOP87D / ELP-2000B Ephemeris  •  Page 1 of 2"
            },
            fonts = fonts,
            dc = dc,
            legendSizePx = 11f,
            colophonSizePx = 11.5f
        )
    }

    // =========================================================================
    //  2-PAGE A4 PDF — PAGE 2: COMPLETE VIMSHOTTARI DASHA & BHUKTI DOSSIER
    // =========================================================================

    private fun drawPdfPage2(
        canvas: Canvas,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext
    ) {
        val lang = payload.language
        val contentW = PDF_GRID_W - PDF_MARGIN_X * 2f
        val left = PDF_MARGIN_X
        val right = PDF_GRID_W - PDF_MARGIN_X

        canvas.drawColor(PdfPalette.paper)

        var y = PDF_MARGIN_Y

        // 1. Compact Deep Obsidian Crown Plate (112f)
        val p2PlateH = 112f
        val p2PadX = 22f
        val p2InnerW = contentW - p2PadX * 2f
        val p2LeftMaxW = p2InnerW * 0.58f
        val p2RightMaxW = p2InnerW * 0.38f

        drawObsidianCrownPlate(canvas, left, y, right, y + p2PlateH, 10f, 3f, dc)

        val profileSuffix = payload.profileName?.trim()?.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.crownGold
        dc.text.textSize = fonts.displaySize(11.5f)
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.18f
        canvas.drawText(
            ellipsize(
                if (lang == AppLanguage.TA) "திருக்கணிதம்  •  விம்ஷோத்தரி தசா ஆவணம்" else "THIRUKANIDHAM  •  DASHA DOSSIER",
                dc.text,
                p2LeftMaxW
            ),
            left + p2PadX,
            y + 30f,
            dc.text
        )
        dc.text.letterSpacing = 0f

        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.crownTextPrimary
        dc.text.textSize = fonts.displaySize(22f)
        val p2Heading = if (lang == AppLanguage.TA) {
            "விம்ஷோத்தரி தசை$profileSuffix"
        } else {
            "Vimshottari Dasha$profileSuffix"
        }
        canvas.drawText(ellipsize(p2Heading, dc.text, p2LeftMaxW), left + p2PadX, y + 63f, dc.text)

        val bal = payload.dashaTree.balanceAtBirth
        val dtCompact = formatHumanDateTime(payload.dateTime)
        val basisLabel = if (lang == AppLanguage.TA) payload.dashaYearType.taName else payload.dashaYearType.enName
        val starStr = "${payload.dashaTree.birthNakshatra.name(lang)} (${if (lang == AppLanguage.TA) "பாதம்" else "Pada"} ${payload.dashaTree.birthPada})"
        val balStr = formatBalanceText(bal.lord, bal.years, bal.months, bal.days, lang)

        dc.text.typeface = fonts.bodyNormal
        dc.text.color = PdfPalette.crownTextSecondary
        dc.text.textSize = 12f
        canvas.drawText(
            ellipsize("$dtCompact  •  ${payload.cityName}", dc.text, p2LeftMaxW),
            left + p2PadX,
            y + 90f,
            dc.text
        )

        // Right Column (metadata aligned right)
        dc.text.textAlign = Paint.Align.RIGHT
        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.crownTextPrimary
        dc.text.textSize = 12.5f
        canvas.drawText(ellipsize(starStr, dc.text, p2RightMaxW), right - p2PadX, y + 40f, dc.text)

        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.crownGold
        dc.text.textSize = 12f
        val balLine = "${if (lang == AppLanguage.TA) "இருப்பு" else "Balance"}: $balStr"
        canvas.drawText(ellipsize(balLine, dc.text, p2RightMaxW), right - p2PadX, y + 65f, dc.text)

        dc.text.typeface = fonts.bodyNormal
        dc.text.color = PdfPalette.crownTextSecondary
        dc.text.textSize = 11f
        canvas.drawText(ellipsize(basisLabel, dc.text, p2RightMaxW), right - p2PadX, y + 90f, dc.text)

        y += p2PlateH + 34f

        // 2. Section A: 9 Mahadasha Master Ledger
        val mahadashas = payload.dashaTree.mahadashas
        drawSectionHeading(
            canvas = canvas,
            left = left,
            baselineY = y + 18f,
            text = if (lang == AppLanguage.TA) {
                "I. 120 ஆண்டு மகா தசை அட்டவணை"
            } else {
                "I. 9 MAHADASHA MASTER LEDGER (120 YEARS)"
            },
            fonts = fonts,
            dc = dc,
            fontSizePx = 13.5f
        )
        y += 34f

        y = drawDashaLedger(
            canvas = canvas,
            left = left,
            top = y,
            width = contentW,
            lordHeader = if (lang == AppLanguage.TA) "மகா தசை அதிபதி" else "MAHADASHA LORD",
            nodes = mahadashas,
            payload = payload,
            fonts = fonts,
            dc = dc,
            headerH = 44f,
            rowH = 54f
        )
        y += 42f

        // 3. Section B: Active Mahadasha — Complete Bhukti Breakdown
        val activeMaha = mahadashas.firstOrNull { it.contains(payload.nowEpochMillis) }
            ?: mahadashas.firstOrNull()
        val bhuktis = if (activeMaha != null) {
            VimshottariDashaEngine.computeChildren(activeMaha, payload.dashaTree.birthEpochMillis)
        } else {
            emptyList()
        }

        if (activeMaha != null) {
            val sectionBTitle = if (lang == AppLanguage.TA) {
                "II. ${activeMaha.lord.taName} மகா தசை — புக்தி பிரிவுகள்"
            } else {
                "II. ${activeMaha.lord.enName.uppercase(Locale.US)} MAHADASHA — COMPLETE BHUKTI BREAKDOWN"
            }
            drawSectionHeading(
                canvas = canvas,
                left = left,
                baselineY = y + 18f,
                text = sectionBTitle,
                fonts = fonts,
                dc = dc,
                fontSizePx = 13.5f
            )
            y += 34f

            y = drawDashaLedger(
                canvas = canvas,
                left = left,
                top = y,
                width = contentW,
                lordHeader = if (lang == AppLanguage.TA) "புக்தி அதிபதி" else "BHUKTI LORD",
                nodes = bhuktis,
                payload = payload,
                fonts = fonts,
                dc = dc,
                headerH = 44f,
                rowH = 54f
            )
            y += 36f
        }

        // 4. Current Running Period Deep Obsidian Callout
        val activePath = payload.activeDashaPath
            ?: VimshottariDashaEngine.findActiveAntaramPath(payload.dashaTree, payload.nowEpochMillis)
        val calloutH = 92f
        val calloutTop = y.coerceAtMost(PDF_GRID_H - PDF_MARGIN_Y - 58f - calloutH)
        dc.rect.set(left, calloutTop, right, calloutTop + calloutH)
        dc.fill.color = PdfPalette.obsidianCrown
        canvas.drawRoundRect(dc.rect, 8f, 8f, dc.fill)

        // Clipped 5px left crownGold accent bar inside rounded card
        canvas.save()
        dc.diamondPath.reset()
        dc.diamondPath.addRoundRect(dc.rect, 8f, 8f, Path.Direction.CW)
        canvas.clipPath(dc.diamondPath)
        dc.fill.color = PdfPalette.crownGold
        canvas.drawRect(left, calloutTop, left + 5f, calloutTop + calloutH, dc.fill)
        canvas.restore()

        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1f
        canvas.drawRoundRect(dc.rect, 8f, 8f, dc.stroke)

        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.crownGold
        dc.text.textSize = 11f
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.14f
        canvas.drawText(
            if (lang == AppLanguage.TA) "தற்போதைய நடப்பு காலம்" else "CURRENT RUNNING PERIOD",
            left + 22f,
            calloutTop + 28f,
            dc.text
        )
        dc.text.letterSpacing = 0f

        if (activePath != null) {
            val chain = "${activePath.maha.lord.displayName(lang)}  →  ${activePath.bhukti.lord.displayName(lang)}  →  ${activePath.antaram.lord.displayName(lang)}"
            dc.text.typeface = fonts.displayBold
            dc.text.color = PdfPalette.crownTextPrimary
            dc.text.textSize = fonts.displaySize(18.5f)
            canvas.drawText(ellipsize(chain, dc.text, (right - left) - 44f), left + 22f, calloutTop + 56f, dc.text)

            val rangeText = "${dc.fmtDate(activePath.antaram.startMillis, payload.utcOffsetMinutes)}  –  ${dc.fmtDate(activePath.antaram.endMillis, payload.utcOffsetMinutes)}"
            val spanStr = formatSpanYmd(activePath.antaram.durationMillis, payload.dashaYearType, lang)
            val detail = if (lang == AppLanguage.TA) {
                "அந்தரம்: $rangeText  •  கால அளவு: $spanStr"
            } else {
                "Active Antaram: $rangeText  •  Span: $spanStr"
            }
            dc.text.typeface = if (fonts.isTamil) fonts.bodyNormal else fonts.numericNormal
            dc.text.color = PdfPalette.crownTextSecondary
            dc.text.textSize = 12f
            canvas.drawText(ellipsize(detail, dc.text, (right - left) - 44f), left + 22f, calloutTop + 77f, dc.text)
        } else {
            dc.text.typeface = fonts.bodyBold
            dc.text.color = PdfPalette.crownTextPrimary
            dc.text.textSize = 15f
            canvas.drawText(
                ellipsize(
                    if (lang == AppLanguage.TA) {
                        "இந்த ஜாதகத்திற்குத் தற்போதைய தேதி 120 ஆண்டு தசை வரம்பிற்கு வெளியே உள்ளது."
                    } else {
                        "Current date falls outside the 120-year Vimshottari span for this chart."
                    },
                    dc.text,
                    (right - left) - 44f
                ),
                left + 22f,
                calloutTop + 58f,
                dc.text
            )
        }

        // 5. Page 2 Colophon
        drawLegendAndColophon(
            canvas = canvas,
            centerX = PDF_GRID_W / 2f,
            left = left,
            right = right,
            top = PDF_GRID_H - PDF_MARGIN_Y - 38f,
            legendText = null,
            colophonText = if (lang == AppLanguage.TA) {
                "திருக்கணிதம்  •  ஆஃப்லைன் VSOP87D / ELP-2000B வானியல் கணக்கீடு  •  பக்கம் 2 / 2"
            } else {
                "Thirukanidham  •  Offline VSOP87D / ELP-2000B Ephemeris  •  Page 2 of 2"
            },
            fonts = fonts,
            dc = dc,
            legendSizePx = 0f,
            colophonSizePx = 11.5f
        )
    }

    // =========================================================================
    //  SHARED ZERO-ALLOCATION EDITORIAL DRAWING HELPERS
    // =========================================================================

    private fun drawObsidianCrownPlate(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float,
        bottomAccentH: Float,
        dc: DrawContext
    ) {
        dc.rect.set(left, top, right, bottom)
        dc.fill.color = PdfPalette.obsidianCrown
        canvas.drawRoundRect(dc.rect, radius, radius, dc.fill)

        // Clip rounded shape so the bottom crownGold strip conforms flush with corner radii
        canvas.save()
        dc.diamondPath.reset()
        dc.diamondPath.addRoundRect(dc.rect, radius, radius, Path.Direction.CW)
        canvas.clipPath(dc.diamondPath)
        dc.fill.color = PdfPalette.crownGold
        canvas.drawRect(left, bottom - bottomAccentH, right, bottom, dc.fill)
        canvas.restore()

        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1f
        canvas.drawRoundRect(dc.rect, radius, radius, dc.stroke)
    }

    @Suppress("UNUSED_PARAMETER")
    private fun drawEditorialMasthead(
        canvas: Canvas,
        centerX: Float,
        left: Float,
        right: Float,
        top: Float,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext,
        isPng: Boolean
    ): Float {
        val lang = payload.language
        val plateH = if (isPng) 148f else 130f
        val padX = if (isPng) 26f else 22f
        val innerW = (right - left) - padX * 2f
        val leftMaxW = innerW * 0.58f
        val rightMaxW = innerW * 0.38f

        drawObsidianCrownPlate(canvas, left, top, right, top + plateH, 10f, 3f, dc)

        // Left Column (58% width)
        val kickerText = if (isPng) {
            if (lang == AppLanguage.TA) "திருக்கணிதம்" else "THIRUKANIDHAM"
        } else {
            if (lang == AppLanguage.TA) "திருக்கணிதம்  •  வேத ஜாதக ஆவணம்" else "THIRUKANIDHAM  •  VEDIC HOROSCOPE"
        }
        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.crownGold
        dc.text.textSize = fonts.displaySize(if (isPng) 13.5f else 12f)
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.20f
        canvas.drawText(ellipsize(kickerText, dc.text, leftMaxW), left + padX, top + (if (isPng) 38f else 34f), dc.text)
        dc.text.letterSpacing = 0f

        val heroName = payload.profileName?.trim()?.takeIf { it.isNotBlank() }
            ?: if (lang == AppLanguage.TA) "ஜாதகக் குறிப்பு" else "Birth Horoscope"
        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.crownTextPrimary
        dc.text.textSize = fonts.displaySize(if (isPng) 34f else 27f)
        canvas.drawText(ellipsize(heroName, dc.text, leftMaxW), left + padX, top + (if (isPng) 86f else 74f), dc.text)

        val birthLine = "${formatHumanDateTime(payload.dateTime)}  •  ${payload.cityName}"
        dc.text.typeface = fonts.bodyNormal
        dc.text.color = PdfPalette.crownTextSecondary
        dc.text.textSize = if (isPng) 16f else 13f
        canvas.drawText(ellipsize(birthLine, dc.text, leftMaxW), left + padX, top + (if (isPng) 118f else 104f), dc.text)

        // Right Column (38% width, aligned right)
        val latDir = if (payload.latitude >= 0) "N" else "S"
        val lonDir = if (payload.longitude >= 0) "E" else "W"
        val coordStr = "${"%.4f".format(Locale.US, abs(payload.latitude))}°$latDir, ${"%.4f".format(Locale.US, abs(payload.longitude))}°$lonDir"
        val specLine1 = "$coordStr  •  ${LocationAndTimezoneService.formatUtcOffset(payload.utcOffsetMinutes)}"

        val ayanShort = if (lang == AppLanguage.TA) payload.chart.ayanamsaType.taShort else payload.chart.ayanamsaType.enShort
        val nodeStr = if (lang == AppLanguage.TA) payload.chart.nodeType.taName else payload.chart.nodeType.enName
        val basisStr = if (lang == AppLanguage.TA) payload.dashaYearType.taShort else payload.dashaYearType.enShort
        val specLine2 = "$ayanShort  •  $nodeStr  •  ${if (lang == AppLanguage.TA) "தசை" else "Dasha"}: $basisStr"

        dc.text.textAlign = Paint.Align.RIGHT
        dc.text.typeface = fonts.numericBold
        dc.text.color = PdfPalette.crownTextPrimary
        dc.text.textSize = if (isPng) 14.5f else 12f
        canvas.drawText(ellipsize(specLine1, dc.text, rightMaxW), right - padX, top + (if (isPng) 86f else 74f), dc.text)

        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.crownGold
        dc.text.textSize = if (isPng) 13.5f else 11.5f
        canvas.drawText(ellipsize(specLine2, dc.text, rightMaxW), right - padX, top + (if (isPng) 116f else 102f), dc.text)

        return top + plateH
    }

    private fun drawSectionHeading(
        canvas: Canvas,
        left: Float,
        baselineY: Float,
        text: String,
        fonts: Fonts,
        dc: DrawContext,
        fontSizePx: Float
    ) {
        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.antiqueGold
        dc.text.textSize = fonts.displaySize(fontSizePx)
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.14f
        canvas.drawText(text, left, baselineY, dc.text)
        dc.text.letterSpacing = 0f
    }

    /**
     * Renders any South Indian 4x4 fixed-clockwise chart (D1, D9, or D2–D60) in archival ivory
     * with top-right Rasi codes, bottom-left Lagna house numbers, double diagonal antique-gold
     * Lagna strokes, and soft 10% tonal-wash planet tokens.
     */
    private fun drawVargaSquareChart(
        canvas: Canvas,
        left: Float,
        top: Float,
        size: Float,
        varga: VargaType,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext,
        rasiLabelPx: Float,
        houseLabelPx: Float,
        courtyardTitlePx: Float,
        courtyardMetaPx: Float,
        planetFontScale: Float
    ) {
        val lang = payload.language
        val cell = size / 4f
        val byRasi = HashMap<Int, MutableList<PlanetaryPosition>>(12)
        var lagnaRasi = payload.chart.lagna.rasiIndex
        for (pos in payload.chart.positions) {
            val targetRasi = VargaAndDignityEngine.computeVargaRasi(pos.siderealLongitude, varga)
            if (pos.graha == Graha.LAGNA) {
                lagnaRasi = targetRasi
                continue
            }
            byRasi.getOrPut(targetRasi) { ArrayList(4) }.add(pos)
        }

        // Paper background
        dc.fill.color = PdfPalette.paper
        canvas.drawRect(left, top, left + size, top + size, dc.fill)

        // Draw 12 perimeter Rasi cells
        for (r in 0..3) {
            for (c in 0..3) {
                val rasiIdx = AstroConstants.SOUTH_INDIAN_GRID[r][c]
                if (rasiIdx == -1) continue

                val x0 = left + c * cell
                val y0 = top + r * cell
                val x1 = x0 + cell
                val y1 = y0 + cell

                // Engraved hairline cell border
                dc.stroke.color = PdfPalette.hairline
                dc.stroke.strokeWidth = 1.1f
                canvas.drawRect(x0, y0, x1, y1, dc.stroke)

                // Top-left crisp double diagonal antique-gold Lagna strokes
                if (rasiIdx == lagnaRasi) {
                    dc.stroke.color = PdfPalette.antiqueGold
                    dc.stroke.strokeWidth = 1.8f
                    val d1 = cell * 0.21f
                    val d2 = cell * 0.30f
                    canvas.drawLine(x0, y0 + d1, x0 + d1, y0, dc.stroke)
                    canvas.drawLine(x0, y0 + d2, x0 + d2, y0, dc.stroke)
                }

                // Top-right 3-letter Rasi code
                val rasiCode = AstroConstants.RASIS[rasiIdx].shortName(lang).let {
                    if (lang == AppLanguage.EN) it.uppercase(Locale.US) else it
                }
                dc.text.typeface = fonts.numericBold
                if (fonts.isTamil) dc.text.typeface = fonts.bodyNormal
                dc.text.color = PdfPalette.inkSecondary
                dc.text.textSize = rasiLabelPx
                dc.text.textAlign = Paint.Align.RIGHT
                dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.08f
                canvas.drawText(rasiCode, x1 - 7f, y0 + rasiLabelPx + 5f, dc.text)
                dc.text.letterSpacing = 0f

                // Bottom-left Lagna house number (1..12)
                val houseNum = ((rasiIdx - lagnaRasi + 12) % 12) + 1
                dc.text.typeface = fonts.numericBold
                dc.text.color = PdfPalette.antiqueGold
                dc.text.textSize = houseLabelPx
                dc.text.textAlign = Paint.Align.LEFT
                canvas.drawText(houseNum.toString(), x0 + 7f, y1 - 6f, dc.text)

                // Centered borderless tonal-wash planet tokens
                val bodies = byRasi[rasiIdx].orEmpty()
                if (bodies.isNotEmpty()) {
                    val cols = if (bodies.size <= 2) 1 else 2
                    val rowsCount = (bodies.size + cols - 1) / cols
                    val pillH = when {
                        bodies.size == 1 -> 28f * planetFontScale
                        bodies.size == 2 -> 24f * planetFontScale
                        bodies.size <= 4 -> 20f * planetFontScale
                        else -> 18f * planetFontScale
                    }
                    val fontSize = when {
                        bodies.size == 1 -> 15.5f * planetFontScale
                        bodies.size == 2 -> 13.5f * planetFontScale
                        bodies.size <= 4 -> 11.5f * planetFontScale
                        else -> 10.2f * planetFontScale
                    }
                    val gapY = 4f
                    val totalH = rowsCount * pillH + (rowsCount - 1) * gapY
                    val safeTop = y0 + rasiLabelPx + 9f
                    val safeBottom = y1 - houseLabelPx - 9f
                    val startY = safeTop + ((safeBottom - safeTop) - totalH) / 2f

                    val innerPadX = 6f
                    val slotW = (cell - innerPadX * 2f) / cols
                    val hPad = if (bodies.size <= 2) 9f * planetFontScale else 6f * planetFontScale
                    val maxPillW = (slotW - 4f).coerceAtLeast(16f)

                    bodies.forEachIndexed { idx, pos ->
                        val br = idx / cols
                        val bc = idx % cols
                        val slotCenterX = x0 + innerPadX + bc * slotW + slotW / 2f
                        val py0 = startY + br * (pillH + gapY)
                        val py1 = py0 + pillH

                        val retroTag = if (pos.isRetrograde) {
                            if (lang == AppLanguage.TA) "(வ)" else "(R)"
                        } else ""
                        val token = pos.graha.shortLabel(lang) + retroTag

                        dc.text.typeface = fonts.bodyBold
                        dc.text.color = PdfPalette.inkPrimary
                        dc.text.textSize = fontSize
                        dc.text.textAlign = Paint.Align.CENTER

                        val textW = dc.text.measureText(token)
                        val pillW = (textW + hPad * 2f).coerceAtMost(maxPillW)
                        val px0 = slotCenterX - pillW / 2f
                        val px1 = slotCenterX + pillW / 2f

                        val jewel = PdfPalette.planetJewelColor(pos.graha)
                        dc.rect.set(px0, py0, px1, py1)
                        dc.fill.color = applyAlpha(jewel, 36) // 14% jewel tonal fill
                        canvas.drawRoundRect(dc.rect, 6f, 6f, dc.fill)
                        dc.stroke.color = applyAlpha(jewel, 165) // crisp jewel border
                        dc.stroke.strokeWidth = 1.15f
                        canvas.drawRoundRect(dc.rect, 6f, 6f, dc.stroke)

                        val fm = dc.text.fontMetrics
                        val textY = (py0 + py1) / 2f - (fm.ascent + fm.descent) / 2f
                        val drawnToken = ellipsize(token, dc.text, (pillW - 6f).coerceAtLeast(8f))
                        canvas.drawText(drawnToken, slotCenterX, textY, dc.text)
                    }
                }
            }
        }

        // Center 2x2 Courtyard (clean 3-line de-cluttered monograph plate)
        val cx0 = left + cell
        val cy0 = top + cell
        val cx1 = cx0 + cell * 2f
        val cy1 = cy0 + cell * 2f
        dc.fill.color = PdfPalette.stoneBand
        canvas.drawRect(cx0, cy0, cx1, cy1, dc.fill)
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1.2f
        canvas.drawRect(cx0, cy0, cx1, cy1, dc.stroke)

        val midX = (cx0 + cx1) / 2f
        val midY = (cy0 + cy1) / 2f
        val courtyardMaxW = (cell * 2f) - 24f

        dc.text.textAlign = Paint.Align.CENTER
        dc.text.typeface = fonts.displayBold
        dc.text.color = PdfPalette.antiqueGold
        dc.text.textSize = fonts.displaySize(courtyardTitlePx)
        canvas.drawText(ellipsize(varga.title(lang), dc.text, courtyardMaxW), midX, midY - courtyardMetaPx * 1.45f, dc.text)

        val lagnaLine = "${AstroConstants.RASIS[lagnaRasi].name(lang)} ${if (lang == AppLanguage.TA) "லக்னம்" else "Lagna"}"
        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.inkPrimary
        dc.text.textSize = courtyardMetaPx * 1.05f
        canvas.drawText(ellipsize(lagnaLine, dc.text, courtyardMaxW), midX, midY + courtyardMetaPx * 0.45f, dc.text)

        val courtyardSub = if (varga == VargaType.D1) {
            "${payload.chart.lagna.nakshatra.name(lang)} (${payload.chart.lagna.pada})  •  ${payload.chart.lagna.formatCompactDeg()}"
        } else {
            val ayanShort = if (lang == AppLanguage.TA) payload.chart.ayanamsaType.taShort else payload.chart.ayanamsaType.enShort
            "${varga.code}  •  $ayanShort"
        }
        dc.text.typeface = if (fonts.isTamil || varga != VargaType.D1) fonts.bodyNormal else fonts.numericNormal
        dc.text.color = PdfPalette.inkSecondary
        dc.text.textSize = courtyardMetaPx * 0.90f
        canvas.drawText(ellipsize(courtyardSub, dc.text, courtyardMaxW), midX, midY + courtyardMetaPx * 2.05f, dc.text)

        // Engraved outer chart frame: 2.0px obsidianCrown + inset 0.8px ruleGold accent rule
        dc.stroke.color = PdfPalette.obsidianCrown
        dc.stroke.strokeWidth = 2.0f
        canvas.drawRect(left, top, left + size, top + size, dc.stroke)

        val inset = 2.4f
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 0.8f
        canvas.drawRect(left + inset, top + inset, left + size - inset, top + size - inset, dc.stroke)
    }

    private fun drawNatalSummaryStrip(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext,
        preferActiveDashaInFourthCol: Boolean,
        activePath: ActiveDashaPath?,
        labelSizePx: Float,
        valueSizePx: Float,
        subValueSizePx: Float
    ): Float {
        val lang = payload.language
        dc.rect.set(left, top, left + width, top + height)
        dc.fill.color = PdfPalette.stoneBand
        canvas.drawRect(dc.rect, dc.fill)

        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1.2f
        canvas.drawLine(left, top, left + width, top, dc.stroke)
        canvas.drawLine(left, top + height, left + width, top + height, dc.stroke)

        val colW = width / 4f
        dc.stroke.color = PdfPalette.hairline
        dc.stroke.strokeWidth = 1f
        for (i in 1..3) {
            val dx = left + colW * i
            canvas.drawLine(dx, top + 16f, dx, top + height - 16f, dc.stroke)
        }

        val bal = payload.dashaTree.balanceAtBirth
        val lagnaPos = payload.chart.lagna
        val moonPos = payload.chart.moon

        val labels = if (preferActiveDashaInFourthCol && activePath != null) {
            if (lang == AppLanguage.TA) {
                arrayOf("லக்னம்", "ஜென்ம ராசி", "நட்சத்திரம் (பாதம்)", "நடப்பு தசை")
            } else {
                arrayOf("LAGNA", "JANMA RASI", "NAKSHATRA (PADA)", "ACTIVE DASHA")
            }
        } else {
            if (lang == AppLanguage.TA) {
                arrayOf("லக்னம்", "ஜென்ம ராசி", "நட்சத்திரம் (பாதம்)", "ஜென்ம தசை இருப்பு")
            } else {
                arrayOf("LAGNA (ASCENDANT)", "JANMA RASI (MOON)", "BIRTH NAKSHATRA", "BALANCE AT BIRTH")
            }
        }

        val values = arrayOf(
            lagnaPos.rasi.name(lang),
            moonPos.rasi.name(lang),
            "${payload.dashaTree.birthNakshatra.name(lang)} (${payload.dashaTree.birthPada})",
            if (preferActiveDashaInFourthCol && activePath != null) {
                "${activePath.maha.lord.shortLabel(lang)} → ${activePath.bhukti.lord.shortLabel(lang)} → ${activePath.antaram.lord.shortLabel(lang)}"
            } else {
                formatBalanceText(bal.lord, bal.years, bal.months, bal.days, lang)
            }
        )

        val subValues = arrayOf(
            lagnaPos.formatDms(),
            moonPos.formatDms(),
            if (lang == AppLanguage.TA) {
                "அதிபதி: ${payload.dashaTree.birthNakshatra.lord.taName}"
            } else {
                "Lord: ${payload.dashaTree.birthNakshatra.lord.enName}"
            },
            if (preferActiveDashaInFourthCol && activePath != null) {
                formatBalanceText(bal.lord, bal.years, bal.months, bal.days, lang)
            } else {
                if (lang == AppLanguage.TA) payload.dashaYearType.taShort else payload.dashaYearType.enShort + " Year Basis"
            }
        )

        for (i in 0..3) {
            val cx = left + colW * i + colW / 2f
            val maxTextW = colW - 22f

            dc.text.textAlign = Paint.Align.CENTER
            dc.text.typeface = fonts.bodyBold
            dc.text.color = PdfPalette.inkSecondary
            dc.text.textSize = labelSizePx
            dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.1f
            canvas.drawText(ellipsize(labels[i], dc.text, maxTextW), cx, top + height * 0.30f, dc.text)
            dc.text.letterSpacing = 0f

            dc.text.typeface = fonts.bodyBold
            dc.text.color = if (i == 3) PdfPalette.antiqueGold else PdfPalette.inkPrimary
            dc.text.textSize = valueSizePx
            canvas.drawText(ellipsize(values[i], dc.text, maxTextW), cx, top + height * 0.58f, dc.text)

            dc.text.typeface = fonts.numericNormal
            if (fonts.isTamil && i == 2) dc.text.typeface = fonts.bodyNormal
            dc.text.color = PdfPalette.inkSecondary
            dc.text.textSize = subValueSizePx
            canvas.drawText(ellipsize(subValues[i], dc.text, maxTextW), cx, top + height * 0.80f, dc.text)
        }

        return top + height
    }

    private fun buildLedgerRows(chart: ChartCalculation, lang: AppLanguage): List<LedgerRowData> {
        val lagnaRasi = chart.lagna.rasiIndex
        val sunLon = chart.byGraha[Graha.SUN]?.siderealLongitude ?: 0.0
        val parivartanaSet = HashSet<Graha>(4).apply {
            for ((a, b) in VargaAndDignityEngine.computeParivartanaPairs(chart)) {
                add(a); add(b)
            }
        }
        return chart.positions.map { pos ->
            val house = ((pos.rasiIndex - lagnaRasi + 12) % 12) + 1
            val tags = buildList(3) {
                if (VargaAndDignityEngine.isCombust(pos, sunLon)) add(if (lang == AppLanguage.TA) "(அ)" else "(C)")
                if (VargaAndDignityEngine.isVargottama(pos)) add(if (lang == AppLanguage.TA) "(வ.உ)" else "(V)")
                if (pos.graha in parivartanaSet) add(if (lang == AppLanguage.TA) "(ப)" else "(P)")
            }.joinToString(" ")
            LedgerRowData(
                pos = pos,
                houseNumber = house,
                dmsText = pos.formatDms(),
                tagsText = tags
            )
        }
    }

    private fun drawPlanetaryLedger(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        headerH: Float,
        rowH: Float,
        rows: List<LedgerRowData>,
        lang: AppLanguage,
        fonts: Fonts,
        dc: DrawContext,
        headerFontPx: Float,
        bodyFontPx: Float,
        tagFontPx: Float,
        dotRadiusPx: Float
    ): Float {
        val right = left + width
        val padL = 14f

        // Header stone band (crisp obsidianCrown top rule + ruleGold bottom rule)
        dc.fill.color = PdfPalette.stoneBand
        canvas.drawRect(left, top, right, top + headerH, dc.fill)
        dc.stroke.color = PdfPalette.obsidianCrown
        dc.stroke.strokeWidth = 1.5f
        canvas.drawLine(left, top, right, top, dc.stroke)
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1f
        canvas.drawLine(left, top + headerH, right, top + headerH, dc.stroke)

        val colX = floatArrayOf(
            left + padL,                // 0: Planet
            left + width * 0.165f,      // 1: Rasi
            left + width * 0.305f,      // 2: Degree
            left + width * 0.440f,      // 3: House
            left + width * 0.515f,      // 4: Nakshatra (Pada)
            left + width * 0.725f,      // 5: Lord
            left + width * 0.835f       // 6: Dignity
        )

        val headers = if (lang == AppLanguage.TA) {
            arrayOf("கிரகம்", "ராசி", "பாகை", "வீடு", "நட்சத்திரம் (பாதம்)", "அதிபதி", "நிலை")
        } else {
            arrayOf("PLANET", "RASI", "DEGREE", "HOUSE", "NAKSHATRA (PADA)", "LORD", "DIGNITY")
        }

        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.inkSecondary
        dc.text.textSize = headerFontPx
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.08f
        val hdrFm = dc.text.fontMetrics
        val hdrBaseline = top + headerH / 2f - (hdrFm.ascent + hdrFm.descent) / 2f
        for (i in headers.indices) {
            canvas.drawText(headers[i], colX[i], hdrBaseline, dc.text)
        }
        dc.text.letterSpacing = 0f

        var ry = top + headerH
        rows.forEachIndexed { idx, row ->
            val pos = row.pos
            val rowMidY = ry + rowH / 2f
            dc.text.textSize = bodyFontPx
            val fm = dc.text.fontMetrics
            val baseline = rowMidY - (fm.ascent + fm.descent) / 2f

            // Subtle alternating zebra tint for horizontal tracking
            if (idx % 2 == 1) {
                dc.fill.color = PdfPalette.zebraTint
                canvas.drawRect(left, ry, right, ry + rowH, dc.fill)
            }

            // Subtle hairline row divider
            if (idx > 0) {
                dc.stroke.color = PdfPalette.hairline
                dc.stroke.strokeWidth = 0.75f
                canvas.drawLine(left, ry, right, ry, dc.stroke)
            }

            // 1. Jewel dot + Bold Planet name
            dc.fill.color = PdfPalette.planetJewelColor(pos.graha)
            canvas.drawCircle(colX[0] + dotRadiusPx, rowMidY, dotRadiusPx, dc.fill)

            val retroSuffix = if (pos.isRetrograde) (if (lang == AppLanguage.TA) " (வ)" else " (R)") else ""
            dc.text.typeface = fonts.bodyBold
            dc.text.color = PdfPalette.inkPrimary
            dc.text.textSize = bodyFontPx
            canvas.drawText(
                ellipsize(pos.graha.displayName(lang) + retroSuffix, dc.text, colX[1] - colX[0] - dotRadiusPx * 2f - 14f),
                colX[0] + dotRadiusPx * 2f + 9f,
                baseline,
                dc.text
            )

            // 2. Rasi (Normal)
            dc.text.typeface = fonts.bodyNormal
            dc.text.color = PdfPalette.inkPrimary
            canvas.drawText(
                ellipsize(pos.rasi.name(lang), dc.text, colX[2] - colX[1] - 10f),
                colX[1],
                baseline,
                dc.text
            )

            // 3. Degree (Bold tabular)
            dc.text.typeface = fonts.numericBold
            dc.text.color = PdfPalette.inkPrimary
            canvas.drawText(row.dmsText, colX[2], baseline, dc.text)

            // 4. House (Bold H1–H12)
            dc.text.typeface = fonts.numericBold
            dc.text.color = PdfPalette.antiqueGold
            canvas.drawText("H${row.houseNumber}", colX[3], baseline, dc.text)

            // 5. Nakshatra (Pada) (Normal)
            dc.text.typeface = fonts.bodyNormal
            dc.text.color = PdfPalette.inkPrimary
            canvas.drawText(
                ellipsize("${pos.nakshatra.name(lang)} (${pos.pada})", dc.text, colX[5] - colX[4] - 10f),
                colX[4],
                baseline,
                dc.text
            )

            // 6. Nakshatra Lord (Normal)
            dc.text.typeface = fonts.bodyNormal
            dc.text.color = PdfPalette.inkSecondary
            canvas.drawText(
                ellipsize(pos.nakshatraLord.displayName(lang), dc.text, colX[6] - colX[5] - 10f),
                colX[5],
                baseline,
                dc.text
            )

            // 7. Dignity (compact semantic pill for key dignities; dot + text otherwise; reserves space for tags)
            if (pos.graha == Graha.LAGNA) {
                dc.text.typeface = fonts.bodyNormal
                dc.text.color = PdfPalette.inkSecondary
                canvas.drawText("—", colX[6], baseline, dc.text)
            } else {
                val digColor = PdfPalette.dignityDotColor(pos.dignity)
                val digDotR = dotRadiusPx * 0.78f
                val isPillDignity = pos.dignity == Dignity.EXALTED ||
                    pos.dignity == Dignity.MOOLATRIKONA ||
                    pos.dignity == Dignity.OWN_SIGN ||
                    pos.dignity == Dignity.DEBILITATED
                val digLabel = pos.dignity.label(lang)
                val tagPaintW = if (row.tagsText.isNotEmpty()) {
                    dc.text.typeface = fonts.bodyBold
                    dc.text.textSize = tagFontPx
                    dc.text.measureText(row.tagsText) + 6f
                } else 0f

                dc.text.typeface = if (isPillDignity) fonts.bodyBold else fonts.bodyNormal
                dc.text.textSize = bodyFontPx * 0.90f
                val pillPadL = if (isPillDignity) 7f else 0f
                val pillPadR = if (isPillDignity) 8f else 0f
                val innerPrefixW = digDotR * 2f + 6f
                val maxLabelW = (right - colX[6] - 6f - tagPaintW - pillPadL - pillPadR - innerPrefixW).coerceAtLeast(16f)
                val shownDig = ellipsize(digLabel, dc.text, maxLabelW)
                val labelW = dc.text.measureText(shownDig)

                val endAfterDigX: Float
                if (isPillDignity) {
                    val pillH = bodyFontPx * 1.55f
                    val pillW = pillPadL + innerPrefixW + labelW + pillPadR
                    val py0 = rowMidY - pillH / 2f
                    val py1 = rowMidY + pillH / 2f
                    dc.rect.set(colX[6], py0, colX[6] + pillW, py1)
                    dc.fill.color = applyAlpha(digColor, 31) // 12% wash
                    canvas.drawRoundRect(dc.rect, 5f, 5f, dc.fill)
                    dc.stroke.color = applyAlpha(digColor, 89) // 35% border
                    dc.stroke.strokeWidth = 0.9f
                    canvas.drawRoundRect(dc.rect, 5f, 5f, dc.stroke)

                    val dotCx = colX[6] + pillPadL + digDotR
                    dc.fill.color = digColor
                    canvas.drawCircle(dotCx, rowMidY, digDotR, dc.fill)

                    dc.text.color = digColor
                    val dFm = dc.text.fontMetrics
                    val dBase = rowMidY - (dFm.ascent + dFm.descent) / 2f
                    canvas.drawText(shownDig, dotCx + digDotR + 6f, dBase, dc.text)
                    endAfterDigX = colX[6] + pillW
                } else {
                    val dotCx = colX[6] + digDotR
                    dc.fill.color = digColor
                    canvas.drawCircle(dotCx, rowMidY, digDotR, dc.fill)

                    val digStartX = dotCx + digDotR + 6f
                    dc.text.color = PdfPalette.inkPrimary
                    canvas.drawText(shownDig, digStartX, baseline, dc.text)
                    endAfterDigX = digStartX + labelW
                }

                if (row.tagsText.isNotEmpty()) {
                    dc.text.typeface = fonts.bodyBold
                    dc.text.color = PdfPalette.antiqueGold
                    dc.text.textSize = tagFontPx
                    canvas.drawText(row.tagsText, endAfterDigX + 5f, baseline - 1.5f, dc.text)
                }
            }

            ry += rowH
        }

        // Bottom closing rule
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1.2f
        canvas.drawLine(left, ry, right, ry, dc.stroke)
        return ry
    }

    private fun drawDashaLedger(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        lordHeader: String,
        nodes: List<DashaNode>,
        payload: ExportPayload,
        fonts: Fonts,
        dc: DrawContext,
        headerH: Float,
        rowH: Float
    ): Float {
        val right = left + width
        val lang = payload.language

        // Header stone band (crisp obsidianCrown top rule + ruleGold bottom rule)
        dc.fill.color = PdfPalette.stoneBand
        canvas.drawRect(left, top, right, top + headerH, dc.fill)
        dc.stroke.color = PdfPalette.obsidianCrown
        dc.stroke.strokeWidth = 1.5f
        canvas.drawLine(left, top, right, top, dc.stroke)
        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1f
        canvas.drawLine(left, top + headerH, right, top + headerH, dc.stroke)

        val colX = floatArrayOf(
            left + 16f,             // 0: #
            left + width * 0.065f,  // 1: Lord
            left + width * 0.305f,  // 2: Start Date
            left + width * 0.475f,  // 3: End Date
            left + width * 0.640f,  // 4: Span
            left + width * 0.785f   // 5: Status
        )
        val headers = if (lang == AppLanguage.TA) {
            arrayOf("#", lordHeader, "தொடக்கம்", "முடிவு", "காலம்", "நிலை")
        } else {
            arrayOf("#", lordHeader, "START DATE", "END DATE", "SPAN", "STATUS")
        }

        dc.text.textAlign = Paint.Align.LEFT
        dc.text.typeface = fonts.bodyBold
        dc.text.color = PdfPalette.inkSecondary
        dc.text.textSize = 11f
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.08f
        val hdrFm = dc.text.fontMetrics
        val hdrBase = top + headerH / 2f - (hdrFm.ascent + hdrFm.descent) / 2f
        for (i in headers.indices) {
            canvas.drawText(headers[i], colX[i], hdrBase, dc.text)
        }
        dc.text.letterSpacing = 0f

        var ry = top + headerH
        nodes.forEachIndexed { idx, node ->
            val isActive = node.contains(payload.nowEpochMillis)
            val isCompleted = payload.nowEpochMillis >= node.endMillis
            val rowMidY = ry + rowH / 2f

            if (isActive) {
                dc.fill.color = PdfPalette.stoneBand
                canvas.drawRect(left, ry, right, ry + rowH, dc.fill)
                dc.fill.color = PdfPalette.antiqueGold
                canvas.drawRect(left, ry, left + 4f, ry + rowH, dc.fill)
            } else if (idx % 2 == 1) {
                dc.fill.color = PdfPalette.zebraTint
                canvas.drawRect(left, ry, right, ry + rowH, dc.fill)
            }
            if (idx > 0) {
                dc.stroke.color = PdfPalette.hairline
                dc.stroke.strokeWidth = 0.75f
                canvas.drawLine(left, ry, right, ry, dc.stroke)
            }

            dc.text.textSize = 13.5f
            val fm = dc.text.fontMetrics
            val baseline = rowMidY - (fm.ascent + fm.descent) / 2f

            // #
            dc.text.typeface = fonts.numericBold
            dc.text.color = if (isActive) PdfPalette.antiqueGold else PdfPalette.inkSecondary
            canvas.drawText("${idx + 1}", colX[0], baseline, dc.text)

            // Jewel dot + Lord name
            dc.fill.color = PdfPalette.planetJewelColor(node.lord)
            canvas.drawCircle(colX[1] + 4f, rowMidY, 4f, dc.fill)

            dc.text.typeface = if (isActive) fonts.bodyBold else fonts.bodyNormal
            dc.text.color = PdfPalette.inkPrimary
            dc.text.textSize = 14f
            canvas.drawText(
                ellipsize(node.lord.displayName(lang), dc.text, colX[2] - colX[1] - 24f),
                colX[1] + 17f,
                baseline,
                dc.text
            )

            // Start & End dates
            dc.text.typeface = if (isActive) fonts.numericBold else fonts.numericNormal
            dc.text.color = PdfPalette.inkPrimary
            dc.text.textSize = 13f
            canvas.drawText(dc.fmtDate(node.startMillis, payload.utcOffsetMinutes), colX[2], baseline, dc.text)
            canvas.drawText(dc.fmtDate(node.endMillis, payload.utcOffsetMinutes), colX[3], baseline, dc.text)

            // Exact Y/M/D Span respecting DashaYearType
            dc.text.typeface = fonts.numericNormal
            dc.text.color = PdfPalette.inkSecondary
            canvas.drawText(formatSpanYmd(node.durationMillis, payload.dashaYearType, lang), colX[4], baseline, dc.text)

            // Status
            val statusX = colX[5]
            when {
                isActive -> {
                    val frac = node.progressFraction(payload.nowEpochMillis)
                    val pct = (frac * 100f).toInt()
                    dc.text.typeface = fonts.bodyBold
                    dc.text.color = PdfPalette.antiqueGold
                    dc.text.textSize = 11.5f
                    val lbl = if (lang == AppLanguage.TA) "நடப்பு • $pct%" else "Active Now • $pct%"
                    canvas.drawText(lbl, statusX, ry + rowH * 0.42f, dc.text)

                    val barRight = right - 14f
                    val barY = ry + rowH * 0.62f
                    dc.rect.set(statusX, barY, barRight, barY + 5f)
                    dc.fill.color = PdfPalette.hairline
                    canvas.drawRoundRect(dc.rect, 2.5f, 2.5f, dc.fill)

                    dc.rect.set(statusX, barY, statusX + (barRight - statusX) * frac, barY + 5f)
                    dc.fill.color = PdfPalette.antiqueGold
                    canvas.drawRoundRect(dc.rect, 2.5f, 2.5f, dc.fill)
                }
                isCompleted -> {
                    dc.text.typeface = fonts.bodyNormal
                    dc.text.color = PdfPalette.inkSecondary
                    dc.text.textSize = 12.5f
                    canvas.drawText(if (lang == AppLanguage.TA) "முடிந்தது" else "Completed", statusX, baseline, dc.text)
                }
                else -> {
                    dc.text.typeface = fonts.bodyNormal
                    dc.text.color = PdfPalette.upcomingInk
                    dc.text.textSize = 12.5f
                    canvas.drawText(if (lang == AppLanguage.TA) "வரவிருப்பது" else "Upcoming", statusX, baseline, dc.text)
                }
            }

            ry += rowH
        }

        dc.stroke.color = PdfPalette.ruleGold
        dc.stroke.strokeWidth = 1.2f
        canvas.drawLine(left, ry, right, ry, dc.stroke)
        return ry
    }

    private fun drawLegendAndColophon(
        canvas: Canvas,
        centerX: Float,
        left: Float,
        right: Float,
        top: Float,
        legendText: String?,
        colophonText: String,
        fonts: Fonts,
        dc: DrawContext,
        legendSizePx: Float,
        colophonSizePx: Float
    ) {
        var y = top
        dc.text.textAlign = Paint.Align.CENTER
        if (!legendText.isNullOrBlank()) {
            dc.text.typeface = fonts.bodyNormal
            dc.text.color = PdfPalette.inkSecondary
            dc.text.textSize = legendSizePx
            canvas.drawText(legendText, centerX, y + legendSizePx, dc.text)
            y += legendSizePx + 14f
        }
        dc.stroke.color = PdfPalette.hairline
        dc.stroke.strokeWidth = 0.75f
        canvas.drawLine(left, y, right, y, dc.stroke)
        y += 22f

        dc.text.typeface = fonts.displayMedium
        dc.text.color = PdfPalette.inkSecondary
        dc.text.textSize = fonts.displaySize(colophonSizePx)
        dc.text.letterSpacing = if (fonts.isTamil) 0f else 0.08f
        canvas.drawText(ellipsize(colophonText, dc.text, right - left), centerX, y, dc.text)
        dc.text.letterSpacing = 0f
    }

    private val ENGLISH_MONTHS = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private fun formatHumanDateTime(dt: LocalDateTimeParts): String {
        val monthName = ENGLISH_MONTHS[(dt.month - 1).coerceIn(0, 11)]
        return "%02d %s %04d  •  %02d:%02d:%02d".format(
            Locale.US,
            dt.day, monthName, dt.year,
            dt.hour, dt.minute, dt.second
        )
    }

    private fun formatBalanceText(
        lord: Graha,
        years: Int,
        months: Int,
        days: Int,
        lang: AppLanguage
    ): String = if (lang == AppLanguage.TA) {
        "${lord.taName}: ${years}ஆ ${months}மா ${days}நா"
    } else {
        "${lord.enName}: ${years}y ${months}m ${days}d"
    }

    private fun formatSpanYmd(durationMillis: Long, dashaYearType: DashaYearType, lang: AppLanguage): String {
        val yearsDouble = (durationMillis.toDouble() / VimshottariDashaEngine.MS_PER_YEAR).coerceAtLeast(0.0)
        val bal = VimshottariDashaEngine.decomposeYearsToYMD(Graha.SUN, yearsDouble, dashaYearType)
        if (bal.years == 0 && bal.months == 0 && bal.days == 0) {
            return if (lang == AppLanguage.TA) "<1நா" else "<1d"
        }
        return buildString(16) {
            if (bal.years > 0) append(bal.years).append(if (lang == AppLanguage.TA) "ஆ" else "y")
            if (bal.months > 0) {
                if (isNotEmpty()) append(' ')
                append(bal.months).append(if (lang == AppLanguage.TA) "மா" else "m")
            }
            if (bal.days > 0) {
                if (isNotEmpty()) append(' ')
                append(bal.days).append(if (lang == AppLanguage.TA) "நா" else "d")
            }
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val ellW = paint.measureText(ellipsis)
        if (ellW >= maxWidth) return ellipsis
        var end = text.length
        while (end > 0 && paint.measureText(text, 0, end) + ellW > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }

    private fun applyAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
