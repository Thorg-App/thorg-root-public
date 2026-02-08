package com.thorg.core.noteName.truncation.impl.util

import com.thorg.core.noteName.truncation.TruncationConfig

/**
 * Data class representing the result of budget calculation.
 *
 * @property leftBudget The budget allocated to the left/beginning portion
 * @property rightBudget The budget allocated to the right/end portion
 */
data class BudgetCalculationResult(
  val leftBudget: Int,
  val rightBudget: Int,
)

/**
 * Utility object for calculating truncation budgets based on configuration.
 */
object TruncationBudgetUtil {
  /**
   * Calculates the budget split between beginning and end portions based on configuration.
   *
   * @param totalBudget The total available budget (maxSize - ellipses)
   * @param config The truncation configuration with percentage split
   * @return BudgetCalculationResult containing the left and right budgets
   */
  fun calculateBudgets(
    totalBudget: Int,
    config: TruncationConfig,
  ): BudgetCalculationResult {
    val leftBudget = (totalBudget * config.beginningPercentage / 100.0).toInt()
    val rightBudget = totalBudget - leftBudget

    return BudgetCalculationResult(leftBudget, rightBudget)
  }
}
