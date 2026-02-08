package com.thorg.core.noteName.truncation.impl

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.text.parse.wordsplitter.Token
import com.asgard.core.text.parse.wordsplitter.WordSplitter
import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.core.noteName.truncation.TruncationConfig
import com.thorg.core.noteName.truncation.impl.util.TruncationBudgetUtil

/**
 * WordAwareNoteNameTruncator implementation of NoteNameTruncator.
 *
 * This implementation follows the intelligent truncation algorithm that:
 * 1. Preserves full words when possible
 * 2. Allocates budget between beginning and end portions
 * 3. Reallocates leftover budget alternately between sides
 * 4. Falls back to character truncation when words don't fit
 *
 * ## Fall-back Behavior:
 * This class is [[VibedIn]] if it throws an error [[DefaultNoteNameTruncator]], will
 * use a simpler version [[SimpleNoteNameTruncator]] that truncates by characters only
 * as fallback.
 */
@VibedIn(
  LLMModel.ClaudeOpus4_0,
  specUsed = "[Note name Truncation for QuickPick](thorg://notes/aqawipst55hskjtvbe1qmvy)",
  additionalInfo = "If this implementation throws an exception, we will have a simpler version that truncates by characters only.",
)
internal class WordAwareNoteNameTruncator(
  private val config: TruncationConfig,
  private val wordSplitter: WordSplitter,
) : NoteNameTruncator {
  override fun truncate(
    noteName: String,
    maxSize: Int,
  ): String {
    require(maxSize >= NoteNameTruncator.MIN_ALLOWS_MAX_SIZE) {
      "maxSize must be at least ${NoteNameTruncator.MIN_ALLOWS_MAX_SIZE} to allow for truncation."
    }
    require(noteName.isNotEmpty()) { "noteName must not be empty." }

    if (noteName.length <= maxSize) return noteName

    val budget = maxSize - NoteNameTruncator.ELLIPSES_COUNT
    val tokens = wordSplitter.split(noteName)

    // Calculate initial budgets
    val budgetResult = TruncationBudgetUtil.calculateBudgets(budget, config)
    val leftBudget = budgetResult.leftBudget
    val rightBudget = budgetResult.rightBudget

    // Build parts with their budgets
    val (leftPart, leftEnd) = buildPart(tokens, 0, leftBudget, forward = true)
    val (rightPart, rightStart) = buildPart(tokens, tokens.lastIndex, rightBudget, forward = false)

    // Handle empty parts by truncating first/last token
    val finalLeft =
      if (leftPart.isEmpty() && tokens.isNotEmpty()) {
        StringBuilder(tokens.first().value.take(leftBudget))
      } else {
        leftPart
      }

    val finalRight =
      if (rightPart.isEmpty() && tokens.isNotEmpty() && rightStart >= leftEnd) {
        StringBuilder(tokens.last().value.takeLast(rightBudget))
      } else {
        rightPart
      }

    // Reallocate leftover budget
    val leftover = budget - (finalLeft.length + finalRight.length)
    val (finalLeftPart, finalRightPart) =
      reallocateLeftover(
        tokens,
        finalLeft,
        finalRight,
        leftEnd,
        rightStart,
        leftover,
      )

    return assemble(finalLeftPart, finalRightPart)
  }

  private fun buildPart(
    tokens: List<Token>,
    startIdx: Int,
    budget: Int,
    forward: Boolean,
  ): Pair<StringBuilder, Int> {
    val part = StringBuilder()
    var idx = startIdx

    while (idx in tokens.indices) {
      val token = tokens[idx]
      if (part.length + token.value.length <= budget) {
        if (forward) {
          part.append(token.value)
          idx++
        } else {
          part.insert(0, token.value)
          idx--
        }
      } else {
        break
      }
    }

    return part to idx
  }

  private fun reallocateLeftover(
    tokens: List<Token>,
    leftPart: StringBuilder,
    rightPart: StringBuilder,
    leftIdx: Int,
    rightIdx: Int,
    leftoverBudget: Int,
  ): Pair<StringBuilder, StringBuilder> {
    var leftPointer = leftIdx
    var rightPointer = rightIdx
    var remaining = leftoverBudget
    var tryLeft = true

    while (remaining > 0 && leftPointer <= rightPointer) {
      val added =
        if (tryLeft) {
          tryAddToken(tokens, leftPart, leftPointer, remaining, toLeft = true)?.also {
            leftPointer++
            remaining -= it
          }
        } else {
          tryAddToken(tokens, rightPart, rightPointer, remaining, toLeft = false)?.also {
            rightPointer--
            remaining -= it
          }
        }

      // If current side failed, try other side
      if (added == null && leftPointer <= rightPointer) {
        val altAdded =
          if (tryLeft) {
            tryAddToken(tokens, rightPart, rightPointer, remaining, toLeft = false)?.also {
              rightPointer--
              remaining -= it
            }
          } else {
            tryAddToken(tokens, leftPart, leftPointer, remaining, toLeft = true)?.also {
              leftPointer++
              remaining -= it
            }
          }

        // If neither side can add, we're done
        if (altAdded == null) break
      }

      tryLeft = !tryLeft
    }

    return leftPart to rightPart
  }

  private fun tryAddToken(
    tokens: List<Token>,
    part: StringBuilder,
    idx: Int,
    budget: Int,
    toLeft: Boolean,
  ): Int? {
    if (idx !in tokens.indices) return null

    val token = tokens[idx]
    return if (token.value.length <= budget) {
      if (toLeft) part.append(token.value) else part.insert(0, token.value)
      token.value.length
    } else {
      null
    }
  }

  private fun assemble(
    leftPart: StringBuilder,
    rightPart: StringBuilder,
  ): String {
    val leftDots = leftPart.reversed().takeWhile { it == '.' }.count()
    val rightDots = rightPart.takeWhile { it == '.' }.count()
    val existingDots = leftDots + rightDots

    val dotsToAdd = (NoteNameTruncator.ELLIPSES_COUNT - existingDots).coerceAtLeast(0)
    val ellipsis = ".".repeat(dotsToAdd)

    return "$leftPart$ellipsis$rightPart"
  }
}
