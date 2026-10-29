package com.elias.swish.ui.format

/** 125 → "02:05" */
fun formatElapsed(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)

/** 90 → "1:30" (cronômetros da musculação) */
fun formatClock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)
