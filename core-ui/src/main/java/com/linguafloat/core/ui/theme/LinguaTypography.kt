package com.linguafloat.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.linguafloat.core.common.model.AppLanguage
import com.linguafloat.core.ui.R

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val NotoSansArabicFamily = FontFamily(
  Font(R.font.noto_sans_arabic, FontWeight.Normal),
  Font(R.font.noto_sans_arabic, FontWeight.Medium),
  Font(R.font.noto_sans_arabic, FontWeight.SemiBold),
  Font(R.font.noto_sans_arabic, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
)

fun linguaTypography(language: AppLanguage): Typography {
  val primaryFamily =
    if (language == AppLanguage.AR) NotoSansArabicFamily else PlusJakartaSansFamily
  return Typography(
    displaySmall = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 20.sp,
      lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 18.sp,
      lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 16.sp,
      lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 21.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = primaryFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 16.sp,
    ),
  )
}
