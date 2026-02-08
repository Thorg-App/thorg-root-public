package com.asgard.core.extensions

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import kotlin.time.Duration

fun Duration.asMetricMillisVal(description: String? = null): Val = Val(this.inWholeMilliseconds, ValType.METRIC_MILLIS, description)

fun Duration.isGreaterThanZero(): Boolean = this > Duration.ZERO

fun Duration.toVal(description: String?): Val = Val(this, ValType.DURATION, description)
