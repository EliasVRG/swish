package com.elias.swish.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.elias.swish.R

// Barlow Condensed vai embutida no app (só os dois pesos usados, ~220 KB).
// O texto corrido usa a fonte do sistema (Roboto), que já está no celular.
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
)

private val Display = TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold)

val SwishTypography = Typography(
    // Números grandes: porcentagem do resumo e contadores da gravação.
    displayLarge = Display.copy(fontSize = 96.sp, lineHeight = 88.sp),
    displayMedium = Display.copy(fontSize = 72.sp, lineHeight = 66.sp),
    displaySmall = Display.copy(fontSize = 64.sp, lineHeight = 64.sp),
    // Títulos das telas ("Histórico", "Resumo").
    headlineLarge = Display.copy(fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = Display.copy(fontSize = 28.sp, lineHeight = 32.sp),
    // Números dos cartões pequenos.
    headlineSmall = Display.copy(fontSize = 30.sp, lineHeight = 32.sp),
    // Porcentagem de cada linha do histórico.
    titleLarge = Display.copy(fontSize = 22.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    // Texto secundário pequeno (datas, "38/60 · 24 min").
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    // Rótulos em caixa alta ("ÚLTIMO TREINO", "ARREMESSOS").
    labelMedium = TextStyle(fontSize = 13.sp, letterSpacing = 1.sp),
    labelSmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
)
