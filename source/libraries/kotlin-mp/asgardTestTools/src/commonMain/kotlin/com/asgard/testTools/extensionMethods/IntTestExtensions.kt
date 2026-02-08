@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.extensionMethods

import kotlin.time.Instant

fun Long.toEpochMillisInstant(): Instant = Instant.fromEpochMilliseconds(this)
