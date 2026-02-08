package com.thorg.core.index.searchIndex.impl.analyzer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.collections.shouldContainAll
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import java.io.StringReader

/**
 * Tests for NoteContentTextAnalyzer behavior.
 *
 * Validates that NoteContentTextAnalyzer correctly splits compound terms via WordDelimiterGraphFilter.
 * This confirms why we need exact fields - the analyzed fields split "JvmInline" making exact searches fail.
 *
 * This test demonstrates the problem that exact fields solve:
 * - Analyzed field: "JvmInline" → ["jvm", "inline"] (component matching)
 * - Exact field: "JvmInline" → ["jvminline"] (exact matching)
 */
class NoteContentTextAnalyzerBehaviorTest :
  AsgardDescribeSpec({
    describe("NoteContentTextAnalyzer word delimiter behavior") {
      val analyzer = NoteContentTextAnalyzer()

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

      it("WHEN given 'JvmInline' THEN should split into 'jvm' and 'inline'") {
        val tokens = tokenize("JvmInline")
        tokens shouldContainAll listOf("jvm", "inline")
      }

      it("WHEN given 'DataClass' THEN should split into 'data' and 'class'") {
        val tokens = tokenize("DataClass")
        tokens shouldContainAll listOf("data", "class")
      }

      it("WHEN given 'ArrayList' THEN should split into 'array' and 'list'") {
        val tokens = tokenize("ArrayList")
        tokens shouldContainAll listOf("array", "list")
      }

      it("WHEN given 'JvmInline annotation' THEN should split compound and keep separate words") {
        val tokens = tokenize("JvmInline annotation")
        tokens shouldContainAll listOf("jvm", "inline", "annotation")
      }

      it("WHEN given 'Understanding JvmInline annotation' THEN should split compound terms") {
        val tokens = tokenize("Understanding JvmInline annotation")
        // WordDelimiterGraphFilter splits "JvmInline" into "jvm" and "inline"
        tokens shouldContainAll listOf("understanding", "jvm", "inline", "annotation")
      }

      it("WHEN given 'Data123Class' THEN should split on case and numbers") {
        val tokens = tokenize("Data123Class")
        // May split into "data", "123", "class" depending on filter config
        tokens shouldContainAll listOf("data", "class")
      }
    }
  })
