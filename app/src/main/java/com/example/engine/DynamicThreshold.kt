package com.example.engine

import kotlin.math.min
import kotlin.math.round

fun dynamicThreshold(
    nSignals: Int,
    scores: List<Double>,
    target: Int = 20,
    floor: Double = 40.0,
    ceiling: Double = 92.0,
    step: Double = 2.5
): Double {
    if (scores.isEmpty()) return floor
    val maturity = min(1.0, nSignals / 30.0)
    var thr = 55.0 + 27.0 * maturity
    val ordered = scores.sortedDescending()
    val keepMax = 3 * target
    if (ordered.size > keepMax && ordered[keepMax - 1] > thr) {
        thr = ordered[keepMax - 1]
    }
    thr = min(thr, ceiling)
    while (thr > floor && scores.count { it >= thr } < target) {
        thr -= step
    }
    return round(maxOf(floor, thr) * 10.0) / 10.0
}
