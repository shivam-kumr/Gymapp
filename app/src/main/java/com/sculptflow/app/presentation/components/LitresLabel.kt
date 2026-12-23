package com.sculptflow.app.presentation.components

import java.util.Locale

/** Water in litres without rounding a glass away: "0.0 L", "0.25 L", "0.5 L", "1.75 L". */
fun formatLitres(ml: Int): String {
    val twoDecimals = "%.2f".format(Locale.US, ml / 1000.0)
    return "${twoDecimals.removeSuffix("0")} L"
}
