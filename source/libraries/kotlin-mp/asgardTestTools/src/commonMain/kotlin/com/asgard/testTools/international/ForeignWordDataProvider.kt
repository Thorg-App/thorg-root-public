package com.asgard.testTools.international

import com.asgard.core.annotation.AnchorPoint

/**
 * [ForeignWordDataProvider](thorg://notes/z8zqly7g0quafzbiktpiqvg)
 *
 * Provides examples of words in different languages using Unicode characters.
 * Designed as a singleton object for easy access, potentially for parameterized tests.
 */
@AnchorPoint("anchor_point.60L379PE09rOKcwarmiKhC6Y")
object ForeignWordDataProvider {
  private val examples: List<ForeignWordExample> =
    listOf(
      ForeignWordExample(LanguageCode.EN, "hello"),
      ForeignWordExample(LanguageCode.ZH, "你好"), // nǐ hǎo
      ForeignWordExample(LanguageCode.HI, "नमस्ते"), // namaste
      ForeignWordExample(LanguageCode.ES, "hola"),
      ForeignWordExample(LanguageCode.FR, "bonjour"),
      ForeignWordExample(LanguageCode.AR, "مرحبا"), // marḥaban
      ForeignWordExample(LanguageCode.BN, "নমস্কার"), // nômoshkar
      ForeignWordExample(LanguageCode.RU, "здравствуйте"), // zdravstvuyte
      ForeignWordExample(LanguageCode.PT, "olá"),
      ForeignWordExample(LanguageCode.ID, "halo"),
      ForeignWordExample(LanguageCode.UR, "سلام"), // salām
      ForeignWordExample(LanguageCode.DE, "hallo"),
      ForeignWordExample(LanguageCode.JA, "こんにちは"), // konnichiwa
      ForeignWordExample(LanguageCode.SW, "jambo"),
      ForeignWordExample(LanguageCode.TR, "merhaba"),
    )

  /**
   * Alternative provider function returning the list directly.
   */
  fun getExamplesList(): List<ForeignWordExample> = examples
}
