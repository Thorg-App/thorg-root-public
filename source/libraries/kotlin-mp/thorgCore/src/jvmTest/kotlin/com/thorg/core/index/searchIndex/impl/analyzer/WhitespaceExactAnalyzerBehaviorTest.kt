package com.thorg.core.index.searchIndex.impl.analyzer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import java.io.StringReader

/**
 * Tests for WhitespaceExactAnalyzer behavior.
 *
 * Verifies that WhitespaceExactAnalyzer tokenizes on whitespace and lowercases each token,
 * but does NOT split compound terms like WordDelimiterGraphFilter does.
 *
 * This behavior enables exact searches for compound terms (e.g., "jvminline" finds "JvmInline")
 * while the analyzed fields provide component matching (e.g., "inline" finds "JvmInline").
 */
class WhitespaceExactAnalyzerBehaviorTest :
  AsgardDescribeSpec({
    describe("WhitespaceExactAnalyzer for exact fields") {
      val analyzer = WhitespaceExactAnalyzer()

      fun tokenize(str: String): List<String> {
        val tokenStream = analyzer.tokenStream("fieldName", StringReader(str))
        val termAttr = tokenStream.addAttribute(CharTermAttribute::class.java)
        tokenStream.reset()

        val tokens = mutableListOf<String>()
        while (tokenStream.incrementToken()) {
          tokens.add(termAttr.toString())
        }

        tokenStream.end()
        tokenStream.close()
        return tokens
      }

      it("WHEN given 'JvmInline' THEN should return single lowercased token 'jvminline'") {
        tokenize("JvmInline") shouldBe listOf("jvminline")
      }

      it("WHEN given 'JvmInline annotation' THEN should tokenize on whitespace and lowercase") {
        tokenize("JvmInline annotation") shouldBe listOf("jvminline", "annotation")
      }

      it("WHEN given 'JvmInline Data Class' THEN should tokenize each word separately") {
        tokenize("JvmInline Data Class") shouldBe listOf("jvminline", "data", "class")
      }

      it("WHEN given compound terms with special chars THEN should preserve special chars but lowercase") {
        tokenize("@JvmInline-annotation") shouldBe listOf("@jvminline-annotation")
      }

      it("WHEN given 'Understanding JvmInline annotation' THEN each word is a separate token") {
        tokenize("Understanding JvmInline annotation") shouldBe listOf("understanding", "jvminline", "annotation")
      }

      it("WHEN given mixed case THEN should lowercase all tokens") {
        tokenize("JVMINLINE JvmInline jvminline") shouldBe listOf("jvminline", "jvminline", "jvminline")
      }

      it("WHEN given empty string THEN should return empty list") {
        tokenize("") shouldBe emptyList()
      }

      it("WHEN given single word with numbers THEN should preserve numbers") {
        tokenize("Data123Class") shouldBe listOf("data123class")
      }

      it("WHEN given multiple spaces THEN should tokenize correctly") {
        tokenize("JvmInline  annotation") shouldBe listOf("jvminline", "annotation")
      }
    }
  })
