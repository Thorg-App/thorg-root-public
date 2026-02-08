package com.thorg.core.index.searchIndex.impl.analyzer

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import java.io.StringReader

class FileNameAnalyzerTest :
  AsgardDescribeSpec({
    describe("CustomPatternAnalyzer") {

      val analyzer = FileNameAnalyzer()

      fun tokenize(str: String): MutableList<String> {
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

      describe("Test separation") {
        describe("GIVEN a text with words separated by '.', '_', '-' and space") {

          it("WHEN tokenizing the text THEN it should be split into [word1, word2, word3, word4, word5]") {
            tokenize("word1.word2_word3-word4 word5") shouldBe listOf("word1", "word2", "word3", "word4", "word5")
          }
        }

        it("WHEN space THEN split") {
          tokenize("word1 word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN dot THEN split") {
          tokenize("word1.word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN underscore THEN split") {
          tokenize("word1_word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN dash THEN split") {
          tokenize("word1-word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN multiple spaces THEN split") {
          tokenize("word1  word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN multiple dots THEN split") {
          tokenize("word1..word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN comma than split") {
          tokenize("word1,word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN comma AND space than split") {
          tokenize("word1, word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN ; AND space than split") {
          tokenize("word1; word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN ! AND space than split") {
          tokenize("word1! word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN ; than split") {
          tokenize("word1;word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN ? than split") {
          tokenize("word1?word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN : than split") {
          tokenize("word1:word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN : AND space than split") {
          tokenize("word1: word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN multiple underscores THEN split") {
          tokenize("word1__word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN multiple dashes THEN split") {
          tokenize("word1--word2") shouldBe listOf("word1", "word2")
        }

        it("WHEN multiple mixed separators THEN split") {
          tokenize("word1._- word2") shouldBe listOf("word1", "word2")
        }
      }
    }
  })
