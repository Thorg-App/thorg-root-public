package com.thorg.core.search.autocomplete

import com.asgard.core.annotation.AnchorPoint
import kotlinx.serialization.Serializable

/**
 * Result of an auto-completion search.
 */
@AnchorPoint("anchor_point.kV8mWqXpN3sRhYzLcTbE7JdH")
@Serializable
data class AutoCompletionResult(
  val items: List<AutoCompletionItem>,
) {
  val size: Int get() = items.size

  fun isEmpty(): Boolean = items.isEmpty()

  fun isNotEmpty(): Boolean = items.isNotEmpty()
}

/**
 * A single auto-completion suggestion item.
 */
@Serializable
data class AutoCompletionItem(
  val noteName: String,
  val noteId: String,
  val noteTitle: String,
  val vaultName: String,
  val vaultPath: String,
)
