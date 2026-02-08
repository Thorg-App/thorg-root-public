package com.asgard.core.text.parse.wordsplitter

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel

/**
 * Represents a token extracted from text, which can be either a word or a delimiter.
 */
data class Token(
  val value: String,
  val type: TokenType,
  val index: Int,
) {
  enum class TokenType {
    WORD,
    DELIMITER,
  }
}

/**
 * [WordSplitter](thorg://notes/hbvtjjb4jepgso2hy6vb1qg)
 *
 * Splits a string into a list of tokens (words and delimiters) based on a defined set of rules.
 * This is a foundational utility for text processing tasks like intelligent truncation.
 */
@AnchorPoint("anchor_point.dk1FfhEdoWP5xni3aWwd8BBV")
interface WordSplitter {
  /**
   * Splits the input string into a list of tokens (words and delimiters).
   *
   * @param input The string to split.
   * @return A list of tokens, where each element is either a word or a delimiter.
   *         Returns an empty list if the input is empty.
   */
  fun split(input: String): List<Token>

  companion object {
    /**
     * Provides a standard, default implementation of the WordSplitter.
     * This is the ONLY instance that should be used in production code.
     */
    fun standard(): WordSplitter = DefaultWordSplitter
  }
}

/**
 * The default, internal implementation of [WordSplitter].
 * It uses a regular expression to efficiently identify and extract all segments.
 * Implemented as an `object` because it is stateless and can be reused as a singleton.
 */
@VibedIn(LLMModel.Gemini_2_5)
internal object DefaultWordSplitter : WordSplitter {
  /**
   * [Word Split Regex](thorg://notes/twmgnbzgbgog6qlj2so9mjg)
   *
   * This regex is the core of the splitting logic. With unicode support.
   *
   * [Internationalization](thorg://notes/twdlqvh7vf7xuz1ir7g8gdx)
   *
   * We could also consider refactor away from this regex, a potential refactor would look like
   * [potential-refactor](thorg://notes/um60vz5mgu3b3bfmecm8oec)
   */
  @AnchorPoint("anchor_point.0u58zz7J3lRT0hjd2hVO721k")
  private val WORD_SPLIT_REGEX =
    Regex("\\p{Lu}+(?=\\p{Lu}\\p{Ll})|\\p{Lu}?\\p{Ll}+|\\p{Lu}+|[\\p{Lo}\\p{M}]+|\\p{N}+|[,!?._><\\[\\] -]")

  /**
   * Set of delimiter characters as defined in the specification.
   */
  private val DELIMITERS = setOf(',', '!', '?', '.', '-', '_', '>', '<', '[', ']', ' ')

  override fun split(input: String): List<Token> {
    if (input.isEmpty()) {
      return emptyList()
    }
    return WORD_SPLIT_REGEX
      .findAll(input)
      .mapIndexed { index, matchResult ->
        val value = matchResult.value
        val type =
          if (value.length == 1 && value[0] in DELIMITERS) {
            Token.TokenType.DELIMITER
          } else {
            Token.TokenType.WORD
          }
        Token(value, type, index)
      }.toList()
  }
}

fun List<Token>.toSpaceSeparatedSentence(): String = this.joinToString(separator = " ") { it.value }

fun String.splitWord(): List<Token> = WordSplitter.standard().split(this)
