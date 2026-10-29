package com.elias.swish.ui.format

import java.util.Locale

private val ptBR = Locale.forLanguageTag("pt-BR")

/** 40.0 → "40"; 22.5 → "22,5" */
fun formatKg(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.1f".format(ptBR, value)

/** 4320.0 → "4.320" (volume em kg, sem casas decimais) */
fun formatVolume(value: Double): String = "%,d".format(ptBR, Math.round(value))
