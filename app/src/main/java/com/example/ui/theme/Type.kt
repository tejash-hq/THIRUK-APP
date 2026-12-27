package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.AppLanguage

// Static TTF font families: Dune Tamil provides native Regular, Medium, and Bold weights
// for Tamil display/headings; Arrakis Display provides Medium and Bold for English headings;
// Plus Jakarta Sans and Noto Sans Tamil are single-weight 400 TTFs for dense body/table copy.
val DuneTamilFontFamily: FontFamily = FontFamily(
    Font(R.font.dune_tamil_regular, FontWeight.Normal),
    Font(R.font.dune_tamil_medium, FontWeight.Medium),
    Font(R.font.dune_tamil_bold, FontWeight.Bold)
)
val ArrakisDisplayFontFamily: FontFamily = FontFamily(
    Font(R.font.arrakis_display_medium, FontWeight.Medium),
    Font(R.font.arrakis_display_bold, FontWeight.Bold)
)
val PlusJakartaSansFontFamily: FontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val NotoSansTamilFontFamily: FontFamily = FontFamily(Font(R.font.noto_sans_tamil, FontWeight.Normal))

fun buildJyotishTypography(language: AppLanguage): Typography {
    val isTa = language == AppLanguage.TA
    val headingFamily = if (isTa) DuneTamilFontFamily else ArrakisDisplayFontFamily
    val bodyFamily = if (isTa) NotoSansTamilFontFamily else PlusJakartaSansFontFamily

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 22.sp else 24.sp,
            lineHeight = 30.sp,
            letterSpacing = if (isTa) 0.sp else (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 18.sp else 19.sp,
            lineHeight = if (isTa) 26.sp else 25.sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 16.sp else 17.sp,
            lineHeight = if (isTa) 23.sp else 22.sp,
            letterSpacing = if (isTa) 0.sp else 0.15.sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 14.sp else 15.sp,
            lineHeight = 20.sp,
            letterSpacing = if (isTa) 0.sp else 0.45.sp
        ),
        titleSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = if (isTa) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = if (isTa) 12.5.sp else 13.sp,
            lineHeight = if (isTa) 19.sp else 18.sp,
            letterSpacing = if (isTa) 0.sp else 0.3.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isTa) 14.5.sp else 15.sp,
            lineHeight = if (isTa) 23.sp else 22.sp,
            letterSpacing = if (isTa) 0.sp else 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isTa) 13.sp else 13.5.sp,
            lineHeight = if (isTa) 20.sp else 19.sp,
            letterSpacing = if (isTa) 0.sp else 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isTa) 11.5.sp else 12.sp,
            lineHeight = if (isTa) 18.sp else 17.sp,
            letterSpacing = if (isTa) 0.sp else 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = if (isTa) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = if (isTa) 12.5.sp else 13.sp,
            lineHeight = if (isTa) 19.sp else 18.sp,
            letterSpacing = if (isTa) 0.sp else 0.4.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = if (isTa) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = if (isTa) 11.sp else 11.5.sp,
            lineHeight = if (isTa) 16.sp else 15.sp,
            letterSpacing = if (isTa) 0.sp else 0.35.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 10.sp else 10.5.sp,
            lineHeight = if (isTa) 15.sp else 14.sp,
            letterSpacing = if (isTa) 0.sp else 0.6.sp
        )
    )
}
