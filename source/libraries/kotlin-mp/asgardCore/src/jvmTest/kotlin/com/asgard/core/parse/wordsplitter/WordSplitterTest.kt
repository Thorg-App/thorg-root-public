package com.asgard.core.parse.wordsplitter

import com.asgard.core.text.parse.wordsplitter.Token
import com.asgard.core.text.parse.wordsplitter.WordSplitter
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.international.ForeignWordDataProvider
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class WordSplitterTest :
  AsgardDescribeSpec({

    describe("GIVEN a standard WordSplitter") {
      val splitter = WordSplitter.standard()

      // Helper functions for cleaner test assertions
      fun word(
        value: String,
        index: Int,
      ) = Token(value, Token.TokenType.WORD, index)

      fun delimiter(
        value: String,
        index: Int,
      ) = Token(value, Token.TokenType.DELIMITER, index)

      describe("WHEN splitting strings with basic delimiters") {
        it("THEN it should separate words and dots") {
          splitter.split("a.b.c") shouldBe listOf(word("a", 0), delimiter(".", 1), word("b", 2), delimiter(".", 3), word("c", 4))
        }

        it("Sanity check international") {
          splitter.split("你好-здравствуйте.سلام,こんにちは") shouldBe
            listOf(
              word("你好", 0),
              delimiter("-", 1),
              word("здравствуйте", 2),
              delimiter(".", 3),
              word("سلام", 4),
              delimiter(",", 5),
              word("こんにちは", 6),
            )
        }

        it("THEN it should handle various delimiters") {
          splitter.split("word-another_word>end[tag]") shouldBe
            listOf(
              word("word", 0),
              delimiter("-", 1),
              word("another", 2),
              delimiter("_", 3),
              word("word", 4),
              delimiter(">", 5),
              word("end", 6),
              delimiter("[", 7),
              word("tag", 8),
              delimiter("]", 9),
            )
        }

        it("THEN it should not produce empty strings for consecutive delimiters") {
          splitter.split("a..b--c") shouldBe
            listOf(
              word("a", 0),
              delimiter(".", 1),
              delimiter(".", 2),
              word("b", 3),
              delimiter("-", 4),
              delimiter("-", 5),
              word("c", 6),
            )
        }

        it("THEN it should handle spaces as delimiters") {
          splitter.split("word another word") shouldBe
            listOf(
              word("word", 0),
              delimiter(" ", 1),
              word("another", 2),
              delimiter(" ", 3),
              word("word", 4),
            )
        }

        it("THEN it should handle all delimiters from the specification") {
          splitter.split("a,b!c?d.e-f_g>h<i[j]k") shouldBe
            listOf(
              word("a", 0),
              delimiter(",", 1),
              word("b", 2),
              delimiter("!", 3),
              word("c", 4),
              delimiter("?", 5),
              word("d", 6),
              delimiter(".", 7),
              word("e", 8),
              delimiter("-", 9),
              word("f", 10),
              delimiter("_", 11),
              word("g", 12),
              delimiter(">", 13),
              word("h", 14),
              delimiter("<", 15),
              word("i", 16),
              delimiter("[", 17),
              word("j", 18),
              delimiter("]", 19),
              word("k", 20),
            )
        }
      }

      describe("WHEN splitting strings based on case changes") {
        it("THEN it should split camelCase strings") {
          splitter.split("camelCaseString") shouldBe listOf(word("camel", 0), word("Case", 1), word("String", 2))
        }

        it("THEN it should split PascalCase strings") {
          splitter.split("PascalCaseString") shouldBe listOf(word("Pascal", 0), word("Case", 1), word("String", 2))
        }

        it("THEN it should correctly identify acronyms") {
          splitter.split("XMLParser") shouldBe listOf(word("XML", 0), word("Parser", 1))
          splitter.split("handleURLAndJSON") shouldBe listOf(word("handle", 0), word("URL", 1), word("And", 2), word("JSON", 3))
        }

        it("THEN it should handle single lowercase words") {
          splitter.split("word") shouldBe listOf(word("word", 0))
        }

        it("THEN it should handle single uppercase words") {
          splitter.split("WORD") shouldBe listOf(word("WORD", 0))
        }

        it("THEN it should handle mixed case with acronyms correctly") {
          splitter.split("parseHTMLDocument") shouldBe listOf(word("parse", 0), word("HTML", 1), word("Document", 2))
        }
      }

      describe("WHEN splitting strings with number boundaries") {
        it("THEN it should separate numbers from text") {
          splitter.split("user123data") shouldBe listOf(word("user", 0), word("123", 1), word("data", 2))
        }

        it("THEN it should handle numbers at the end of a word") {
          splitter.split("version2") shouldBe listOf(word("version", 0), word("2", 1))
        }

        it("THEN it should handle numbers at the beginning") {
          splitter.split("2words") shouldBe listOf(word("2", 0), word("words", 1))
        }

        it("THEN it should handle multiple numbers") {
          splitter.split("file123version456") shouldBe listOf(word("file", 0), word("123", 1), word("version", 2), word("456", 3))
        }

        it("THEN it should handle only numbers") {
          splitter.split("123456") shouldBe listOf(word("123456", 0))
        }
      }

      describe("WHEN splitting complex, realistic strings from examples") {
        it("THEN it should correctly split the first example") {
          val input = "t.person.Tom.some-long.note-name-with.leaf-note"
          val expected =
            listOf(
              word("t", 0),
              delimiter(".", 1),
              word("person", 2),
              delimiter(".", 3),
              word("Tom", 4),
              delimiter(".", 5),
              word("some", 6),
              delimiter("-", 7),
              word("long", 8),
              delimiter(".", 9),
              word("note", 10),
              delimiter("-", 11),
              word("name", 12),
              delimiter("-", 13),
              word("with", 14),
              delimiter(".", 15),
              word("leaf", 16),
              delimiter("-", 17),
              word("note", 18),
            )
          splitter.split(input) shouldBe expected
        }

        it("THEN it should correctly split the fourth example") {
          val input = "company.department.TeamAlpha.project-2024.quarterly-report"
          val expected =
            listOf(
              word("company", 0),
              delimiter(".", 1),
              word("department", 2),
              delimiter(".", 3),
              word("Team", 4),
              word("Alpha", 5),
              delimiter(".", 6),
              word("project", 7),
              delimiter("-", 8),
              word("2024", 9),
              delimiter(".", 10),
              word("quarterly", 11),
              delimiter("-", 12),
              word("report", 13),
            )
          splitter.split(input) shouldBe expected
        }

        it("THEN it should handle complex camelCase with delimiters") {
          val input = "handleXMLParserError.logException"
          val expected =
            listOf(
              word("handle", 0),
              word("XML", 1),
              word("Parser", 2),
              word("Error", 3),
              delimiter(".", 4),
              word("log", 5),
              word("Exception", 6),
            )
          splitter.split(input) shouldBe expected
        }
      }

      describe("WHEN handling edge cases") {
        it("THEN it should return an empty list for an empty string") {
          splitter.split("").shouldBeEmpty()
        }

        it("THEN it should correctly split a string of only delimiters") {
          splitter.split("..-.--.") shouldBe
            listOf(
              delimiter(".", 0),
              delimiter(".", 1),
              delimiter("-", 2),
              delimiter(".", 3),
              delimiter("-", 4),
              delimiter("-", 5),
              delimiter(".", 6),
            )
        }

        it("THEN it should handle strings starting or ending with a delimiter") {
          splitter.split(".start") shouldBe listOf(delimiter(".", 0), word("start", 1))
          splitter.split("end.") shouldBe listOf(word("end", 0), delimiter(".", 1))
        }

        it("THEN it should handle single characters") {
          splitter.split("a") shouldBe listOf(word("a", 0))
          splitter.split("A") shouldBe listOf(word("A", 0))
          splitter.split("1") shouldBe listOf(word("1", 0))
          splitter.split(".") shouldBe listOf(delimiter(".", 0))
        }

        it("THEN it should handle consecutive uppercase letters at the end") {
          splitter.split("wordHTML") shouldBe listOf(word("word", 0), word("HTML", 1))
        }

        it("THEN it should handle mixed delimiters and case changes") {
          splitter.split("firstName.lastName-userId123") shouldBe
            listOf(
              word("first", 0),
              word("Name", 1),
              delimiter(".", 2),
              word("last", 3),
              word("Name", 4),
              delimiter("-", 5),
              word("user", 6),
              word("Id", 7),
              word("123", 8),
            )
        }
      }

      describe("WHEN testing token type classification") {
        it("THEN it should correctly classify words and delimiters") {
          val result = splitter.split("hello-world.test123")
          result shouldBe
            listOf(
              word("hello", 0),
              delimiter("-", 1),
              word("world", 2),
              delimiter(".", 3),
              word("test", 4),
              word("123", 5),
            )

          // Verify token types explicitly
          result[0].type shouldBe Token.TokenType.WORD
          result[1].type shouldBe Token.TokenType.DELIMITER
          result[2].type shouldBe Token.TokenType.WORD
          result[3].type shouldBe Token.TokenType.DELIMITER
          result[4].type shouldBe Token.TokenType.WORD
          result[5].type shouldBe Token.TokenType.WORD
        }

        it("THEN it should classify all specified delimiters correctly") {
          val result = splitter.split(",!?.-_><[]")
          result.forEach { token ->
            token.type shouldBe Token.TokenType.DELIMITER
          }
        }
      }

      describe("WHEN splitting strings with Unicode (foreign language) words") {
        val foreignWordExamples = ForeignWordDataProvider.getExamplesList()

        // Test each foreign word individually
        foreignWordExamples.forEach { example ->
          it("THEN it should treat the ${example.languageCode} word '${example.word}' as a single token") {
            splitter.split(example.word) shouldBe listOf(word(example.word, 0))
          }
        }

        // Test foreign words in combination with various delimiters
        describe("AND combined with various delimiters") {
          val delimitersToTest = listOf(".", "-", "_", " ", ">", "<", "[", "]")
          // Use a sample of words for these tests to keep them concise yet effective
          val sampleWords =
            listOf(
              foreignWordExamples.first().word, // "hello"
              foreignWordExamples[1].word, // "你好"
              foreignWordExamples[7].word, // "здравствуйте"
            )

          delimitersToTest.forEach { delim ->
            it("THEN it should correctly tokenize words separated by the '$delim' delimiter") {
              // Create an input string like "hello.你好.здравствуйте"
              val inputString = sampleWords.joinToString(delim)

              // Create the expected list of tokens
              val expectedTokens =
                listOf(
                  word(sampleWords[0], 0),
                  delimiter(delim, 1),
                  word(sampleWords[1], 2),
                  delimiter(delim, 3),
                  word(sampleWords[2], 4),
                )

              splitter.split(inputString) shouldBe expectedTokens
            }
          }
        }
      }
    }
  })
