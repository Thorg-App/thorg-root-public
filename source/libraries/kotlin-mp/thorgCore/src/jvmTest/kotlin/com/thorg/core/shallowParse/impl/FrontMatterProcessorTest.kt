package com.thorg.core.shallowParse.impl

import com.asgard.core.file.impl.listDirectories
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.extensionMethods.normalizeLineEndings
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor
import com.thorg.testsetup.ThorgCoreTestFileReader
import com.thorg.testsetup.UnitTestFactory
import io.kotest.matchers.shouldBe

class FrontMatterProcessorTest :
  AsgardDescribeSpec({
    val separatorRejoiner = FrontMatterProcessor(UnitTestFactory.Companion.yamlMapper())
    val topTestDataDir =
      ThorgCoreTestFileReader.Companion
        .getTestDir("MarkdownFrontMatterSeparatorRejoinerTest")

    describe("separate and rejoin testing") {
      topTestDataDir
        .resolveDirectory("separate_rejoin")
        .listFiles()
        .forEach { file ->
          it("${file.path.name}: When separated and rejoined should equal") {
            val separated = separatorRejoiner.splitParseFrontMatter(file)
            val rejoined =
              separatorRejoiner.rejoin(separated.frontMatterMap, separated.markdownRawWithoutFrontMatter)

            rejoined.normalizeLineEndings() shouldBe file.readText().normalizeLineEndings()
          }
        }
    }

    describe("separate as expected") {
      topTestDataDir
        .resolveDirectory("separate_as_expected")
        .listDirectories()
        .forEach { directory ->
          run {
            val file = directory.resolve("input.md")
            val expectedFrontMatter = directory.resolve("expected_front_matter.yaml").readText()
            val expectedMarkdown = directory.resolve("expected_markdown.md").readText()

            it("${file.path.name}: When separated should equal expected") {
              val separated = separatorRejoiner.splitParseFrontMatter(file)

              separated.frontMatterRaw.normalizeLineEndings() shouldBe expectedFrontMatter.normalizeLineEndings()
              separated.markdownRawWithoutFrontMatter.normalizeLineEndings() shouldBe expectedMarkdown.normalizeLineEndings()
            }
          }
        }
    }
  })
