package com.thorg.core.orchestration.events.data

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * Strongly typed sequence number for events.
 *
 * Serializes as a simple Long primitive (not as an object wrapper). */
@Serializable
@JvmInline
value class EventSequenceNum(
  val value: Long,
) : Comparable<EventSequenceNum> {
  override fun compareTo(other: EventSequenceNum): Int = value.compareTo(other.value)
}
