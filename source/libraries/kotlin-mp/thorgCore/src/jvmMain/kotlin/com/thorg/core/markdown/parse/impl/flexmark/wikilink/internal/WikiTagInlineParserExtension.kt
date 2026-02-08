package com.thorg.core.markdown.parse.impl.flexmark.wikilink.internal

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.thorg.core.markdown.parse.impl.flexmark.wikilink.data.WikiTag
import com.vladsch.flexmark.parser.InlineParser
import com.vladsch.flexmark.parser.InlineParserExtension
import com.vladsch.flexmark.parser.InlineParserExtensionFactory
import com.vladsch.flexmark.parser.LightInlineParser
import java.util.regex.Pattern

@VibedIn(LLMModel.Gemini_2_5)
@LLMAssisted([LLMModel.Gemini_2_5])
class WikiTagInlineParserExtension : InlineParserExtension {
  companion object {
    /**
     * Regex to match Unicode-aware wiki-style tags (e.g., "#tag", "#你好", "#नमस्ते").
     * Pattern: `^#([\p{L}\p{N}\p{M}._-]*)`
     *
     * - `^#`: Matches '#' at the start of the input subsequence.
     * - `(...)`: Capturing group 1 gets the tag name (content after '#').
     * - `[...]`*: Matches zero or more characters within the class:
     * - `\\p{L}`: Any Unicode letter.
     * - `\\p{N}`: Any Unicode number.
     * - `\\p{M}`: Any Unicode combining mark (vital for scripts with diacritics/vowel signs like Hindi, Arabic, etc.).
     * - `._-`: Literal dot, underscore, or hyphen separators.
     * (Note: `\\` is needed to escape `\` in Kotlin String literals).
     */
    @AnchorPoint("anchor_point.dyNehonKMP4XjJR3i276nnQ4.E")
    private val TAG_PATTERN = Pattern.compile("^#([\\p{L}\\p{N}\\p{M}._-]*)")
  }

  override fun finalizeDocument(inlineParser: InlineParser) {}

  override fun finalizeBlock(inlineParser: InlineParser) {}

  override fun parse(inlineParser: LightInlineParser): Boolean {
    val sequence = inlineParser.input
    val startIndex = inlineParser.index

    if (startIndex >= sequence.length || sequence[startIndex] != '#') {
      return false
    }

    if (startIndex > 0 && !Character.isWhitespace(sequence[startIndex - 1])) {
      return false
    }

    val matcher = TAG_PATTERN.matcher(sequence.subSequence(startIndex))

    if (matcher.find() && matcher.start() == 0) {
      val regexFullMatch = matcher.group(0)
      val regexTagName = matcher.group(1)

      // Rule: "#" alone (empty tag name) is not a valid tag.
      if (regexTagName.isEmpty()) {
        return false
      }

      // New Rule: "#." (tag name is just a dot) is not a valid tag.
      if (regexTagName == ".") {
        return false
      }

      val actualNodeTagText: String
      val actualNodeTagName: String

      // Decide if a trailing dot in `regexTagName` should be treated as punctuation.
      // This applies if `regexTagName` ends with "." AND is longer than just "." (e.g., "a.").
      // The `regexTagName.length > 1` condition is important because if `regexTagName` was just ".",
      // it would have been caught by the `if (regexTagName == ".")` check above.
      // This logic handles cases like "#tag." becoming tag "#tag" and "." as punctuation.
      if (regexTagName.endsWith(".") && regexTagName.length > 1) {
        actualNodeTagName = regexTagName.substring(0, regexTagName.length - 1) // Strip trailing dot
        actualNodeTagText = "#" + actualNodeTagName
      } else {
        // No trailing dot to strip as punctuation (e.g. "#tag", "#tag.foo"),
        // or `regexTagName` was "." (which is now disallowed as a tag anyway).
        actualNodeTagName = regexTagName
        actualNodeTagText = regexFullMatch // Equivalent to "#" + regexTagName
      }

      // This check is a safeguard. Given the preceding checks, actualNodeTagName should not be empty here.
      // For example, if regexTagName was "a.", actualNodeTagName becomes "a".
      // If regexTagName was "a", actualNodeTagName remains "a".
      if (actualNodeTagName.isEmpty()) {
        return false
      }

      // Rule: Pure number tags (e.g., "#1", "#123456789") are not valid tags.
      // Tags must contain at least one letter, underscore, or hyphen.
      if (actualNodeTagName.all { it.isDigit() }) {
        return false
      }

      val actualNodeTagLength = actualNodeTagText.length

      val tagChars = sequence.subSequence(startIndex, startIndex + actualNodeTagLength)
      val tagNameChars = sequence.subSequence(startIndex + 1, startIndex + 1 + actualNodeTagName.length)

      val wikiTagNode =
        WikiTag(
          tagNameOnlySequence = tagNameChars,
          fullTagSequence = tagChars,
          displayTagSequence = tagChars,
        )

      inlineParser.flushTextNode()
      inlineParser.block.appendChild(wikiTagNode)
      inlineParser.index = startIndex + actualNodeTagLength

      return true
    }
    return false
  } // This version of InlineParserExtension doesn't have a recheck method - remove it
  // or implement it according to the correct interface if needed

  // Factory for the extension
  class Factory : InlineParserExtensionFactory {
    override fun apply(lightInlineParser: LightInlineParser): InlineParserExtension = WikiTagInlineParserExtension()

    override fun getAfterDependents(): MutableSet<Class<*>>? = null

    override fun getBeforeDependents(): MutableSet<Class<*>>? {
      // Important: Ensure this runs *before* standard processors might interpret '#' differently, if any.
      // Usually not an issue unless '#' has other core markdown meanings being processed.
      return null
    }

    override fun affectsGlobalScope(): Boolean = false

    override fun getCharacters(): String {
      return "#" // Trigger character
    }
  }
}
