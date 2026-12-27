package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.AppLanguage

// Static TTF font families: Arrakis Display provides dedicated Medium and Bold weights,
// while Plus Jakarta Sans and Noto Sans Tamil are single-weight 400 TTFs.
val ArrakisDisplayFontFamily: FontFamily = FontFamily(
    Font(R.font.arrakis_display_medium, FontWeight.Medium),
    Font(R.font.arrakis_display_bold, FontWeight.Bold)
)
val PlusJakartaSansFontFamily: FontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val NotoSansTamilFontFamily: FontFamily = FontFamily(Font(R.font.noto_sans_tamil, FontWeight.Normal))

fun buildJyotishTypography(language: AppLanguage): Typography {
    val headingFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else ArrakisDisplayFontFamily
    val bodyFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else PlusJakartaSansFontFamily
    val isTa = language == AppLanguage.TA

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = if (isTa) 0.sp else (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 25.sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = if (isTa) 0.sp else 0.15.sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = if (isTa) 0.sp else 0.45.sp
        ),
        titleSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = if (isTa) 0.sp else 0.3.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 19.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = if (isTa) 0.sp else 0.4.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            letterSpacing = if (isTa) 0.sp else 0.35.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = if (isTa) 0.sp else 0.6.sp
        )
    )
}
