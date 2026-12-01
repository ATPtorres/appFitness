package com.tapelog.app.core

import com.tapelog.app.domain.model.WeightUnit

const val LB_PER_KG = 2.2046226218

fun Double.toKg(from: WeightUnit): Double = if (from == WeightUnit.KG) this else this / LB_PER_KG
fun Double.fromKg(to: WeightUnit): Double = if (to == WeightUnit.KG) this else this * LB_PER_KG
