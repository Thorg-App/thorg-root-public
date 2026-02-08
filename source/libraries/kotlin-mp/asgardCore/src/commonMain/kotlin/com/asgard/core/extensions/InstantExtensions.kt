@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.core.extensions

import kotlin.time.Instant

/** Checks whether OUR instant IS older than the other Instant. */
fun Instant.isOlderThan(other: Instant): Boolean = this < other
