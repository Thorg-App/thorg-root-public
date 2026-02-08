package com.thorg.core.index.searchIndex.impl

import com.asgard.test.mock.Mocker
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.request.LookupRequestUI
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.testsetup.UnitTestFactory
import io.kotest.matchers.shouldBe

class ConvertedDataExpectations(
  val description: String = "",
  /** Each individual input in this list should result in outputBundle. */
  val inputs: List<String>,
  val outputBundle: List<String>,
)

class SearchRequestConverterImplTest :
  AsgardDescribeSpec({

    describe("SearchRequestConverter") {
      val searchRequestConverter =
        SearchRequestProcessorImpl(
          Mocker.mock<SearchIndex>(true),
          UnitTestFactory.outFactory(),
        ).searchRequestConverter

      describe("convertLookupRequest") {

        val lookupTestCases =
          listOf(
            ConvertedDataExpectations(
              inputs = listOf("test", "test*", "*test"),
              outputBundle = listOf("*test*"),
            ),
            ConvertedDataExpectations(
              inputs = listOf("test*test", "test*test*", "*test*test", "*test*test*"),
              outputBundle = listOf("*test*test*"),
            ),
            ConvertedDataExpectations(
              inputs = listOf("^test*"),
              outputBundle = listOf("test*"),
            ),
            ConvertedDataExpectations(
              inputs = listOf("test$"),
              outputBundle = listOf("*test"),
            ),
            ConvertedDataExpectations(
              inputs = listOf("test.*"),
              outputBundle = listOf("*test.*"),
            ),
            ConvertedDataExpectations(
              inputs = listOf("test*test*test"),
              outputBundle = listOf("*test*test*test*"),
            ),
            ConvertedDataExpectations(
              description = "Multi string, with multi spaces.",
              inputs = listOf("ab*cd  ^ef*gh ij*kl$"),
              outputBundle =
                listOf(
                  "*ab*cd*",
                  "ef*gh*",
                  "*ij*kl",
                ),
            ),
            ConvertedDataExpectations(
              description = "Multi-string with some upper-case letters",
              inputs = listOf("Ab*Cd  ^eF*gh iJ*kL$"),
              outputBundle =
                listOf(
                  "*ab*cd*",
                  "ef*gh*",
                  "*ij*kl",
                ),
            ),
            ConvertedDataExpectations(
              description = "Multi-string with all upper-case letters",
              inputs = listOf("AAA  BBB CCC"),
              outputBundle =
                listOf(
                  "*aaa*",
                  "*bbb*",
                  "*ccc*",
                ),
            ),
          )

        lookupTestCases.forEach { testCase ->
          testCase.inputs.forEach { input ->
            it("should convert $input to ${testCase.outputBundle} (${testCase.description}))") {
              val actual =
                searchRequestConverter.convertLookupRequestIgnoreCase(
                  LookupRequestUI(input),
                )

              actual.wildLookupStrings shouldBe testCase.outputBundle
            }
          }
        }
      }

      describe("convertToSimpleSearchRequest") {
        describe("simple search request string conversion") {
          val simpleSearchConversionTestCases =
            listOf(
              ConvertedDataExpectations(
                inputs = listOf("test", " test", "  test", "test ", "test  "),
                outputBundle = listOf("test"),
              ),
              ConvertedDataExpectations(
                inputs = listOf("ab bc", "ab  bc", " ab bc "),
                outputBundle = listOf("ab", "bc"),
              ),
              ConvertedDataExpectations(
                inputs = listOf("\"a b\" bc"),
                outputBundle = listOf("a b", "bc"),
              ),
              ConvertedDataExpectations(
                inputs = listOf("\"a b\" \"b c\""),
                outputBundle = listOf("a b", "b c"),
              ),
              ConvertedDataExpectations(
                inputs = listOf("\"a b\" \"b c"),
                outputBundle = listOf("a b", "b c"),
                description = "Missing end quote, two strings",
              ),
              ConvertedDataExpectations(
                inputs = listOf("\"a b c"),
                outputBundle = listOf("a b c"),
                description = "Missing end quote, one string",
              ),
            )

          simpleSearchConversionTestCases.forEach { testCase ->
            testCase.inputs.forEach { input ->
              it("Should convert $input to ${testCase.outputBundle} (${testCase.description}))") {
                val actual =
                  searchRequestConverter.convertToSimpleSearchRequest(
                    SimpleSearchRequestUI(searchString = input),
                  )

                actual.valuesToMatch shouldBe testCase.outputBundle
              }
            }
          }
        }

        it("fuzziness pass through") {
          val actual =
            searchRequestConverter.convertToSimpleSearchRequest(
              SimpleSearchRequestUI(
                searchString = "test",
                fuzzinessLevel = 2,
              ),
            )

          actual.fuzzinessLevel shouldBe 2
        }
      }
    }
  })
