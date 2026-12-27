package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.AppLanguage

// Static TTF font families with true native weights (zero Android algorithmic faux-bold).
val DuneTamilFontFamily: FontFamily = FontFamily(
    Font(R.font.dune_tamil_regular, FontWeight.Normal),
    Font(R.font.dune_tamil_medium, FontWeight.Medium),
    Font(R.font.dune_tamil_bold, FontWeight.Bold)
)
val ArrakisDisplayFontFamily: FontFamily = FontFamily(
    Font(R.font.arrakis_display_medium, FontWeight.Medium),
    Font(R.font.arrakis_display_bold, FontWeight.Bold)
)
val PlusJakartaSansFontFamily: FontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)
val NotoSansTamilFontFamily: FontFamily = FontFamily(
    Font(R.font.noto_sans_tamil, FontWeight.Normal),
    Font(R.font.noto_sans_tamil_medium, FontWeight.Medium),
    Font(R.font.noto_sans_tamil_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_tamil_bold, FontWeight.Bold)
)

fun buildJyotishTypography(language: AppLanguage): Typography {
    val isTa = language == AppLanguage.TA
    // Display families restricted strictly to 15.sp and above (headlineMedium..titleMedium)
    val headingFamily = if (isTa) DuneTamilFontFamily else ArrakisDisplayFontFamily
    val bodyFamily = if (isTa) NotoSansTamilFontFamily else PlusJakartaSansFontFamily

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 24.sp else 26.sp,
            lineHeight = if (isTa) 34.sp else 32.sp,
            letterSpacing = if (isTa) 0.sp else (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 19.sp else 20.sp,
            lineHeight = if (isTa) 28.sp else 26.sp,
            letterSpacing = if (isTa) 0.sp else 0.2.sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 17.sp else 18.sp,
            lineHeight = if (isTa) 25.sp else 23.sp,
            letterSpacing = if (isTa) 0.sp else 0.4.sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 15.sp else 16.sp,
            lineHeight = if (isTa) 23.sp else 22.sp,
            letterSpacing = if (isTa) 0.sp else 0.8.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = if (isTa) FontWeight.Medium else FontWeight.SemiBold,
            fontSize = if (isTa) 13.sp else 13.5.sp,
            lineHeight = if (isTa) 20.sp else 19.sp,
            letterSpacing = if (isTa) 0.sp else 0.15.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isTa) 15.sp else 15.5.sp,
            lineHeight = if (isTa) 24.sp else 22.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isTa) 13.5.sp else 14.sp,
            lineHeight = if (isTa) 22.sp else 21.sp,
            letterSpacing = if (isTa) 0.sp else 0.1.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isTa) 12.sp else 12.5.sp,
            lineHeight = if (isTa) 20.sp else 19.sp,
            letterSpacing = if (isTa) 0.sp else 0.15.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isTa) 12.5.sp else 13.sp,
            lineHeight = if (isTa) 19.sp else 18.sp,
            letterSpacing = if (isTa) 0.sp else 0.6.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isTa) 11.sp else 11.5.sp,
            lineHeight = if (isTa) 17.sp else 16.sp,
            letterSpacing = if (isTa) 0.sp else 0.4.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (isTa) 10.sp else 10.5.sp,
            lineHeight = if (isTa) 16.sp else 14.sp,
            letterSpacing = if (isTa) 0.sp else 1.0.sp
        )
    )
}
