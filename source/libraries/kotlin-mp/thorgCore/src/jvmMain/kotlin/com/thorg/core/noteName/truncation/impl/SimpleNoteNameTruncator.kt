package com.thorg.core.noteName.truncation.impl

import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.core.noteName.truncation.TruncationConfig
import com.thorg.core.noteName.truncation.impl.util.TruncationBudgetUtil

/**
 * A simple truncator that splits text based on percentages without considering word boundaries.
 * This serves as a fallback when word-aware truncation is not needed or when performance
 * is prioritized over readability.
 *
 * The algorithm:
 * 1. Calculates character budget (maxSize - ellipses)
 * 2. Splits the budget based on configured percentages
 * 3. Takes characters from beginning and end according to the split
 * 4. Joins with ellipses
 */
internal class SimpleNoteNameTruncator(
  private val config: TruncationConfig,
) : NoteNameTruncator {
  override fun truncate(
    input: String,
    maxSize: Int,
  ): String {
    require(maxSize >= NoteNameTruncator.MIN_ALLOWS_MAX_SIZE) {
      "maxSize must be at least ${NoteNameTruncator.MIN_ALLOWS_MAX_SIZE} to allow for truncation."
    }
    require(input.isNotEmpty()) { "input must not be empty." }

    if (input.length <= maxSize) return input

    val budget = maxSize - NoteNameTruncator.ELLIPSES_COUNT

    // Calculate character counts for beginning and end
    val budgetResult = TruncationBudgetUtil.calculateBudgets(budget, config)

    // Extract beginning and end portions
    val beginning = input.take(budgetResult.leftBudget)
    val end = input.takeLast(budgetResult.rightBudget)

    // Join with ellipses
    return "$beginning...$end"
  }
}
