package com.asgard.sandbox

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.file.File
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.util.system
import com.asgard.core.util.verify
import com.asgard.gitDrivenTest.GitDrivenTester
import com.asgard.gitDrivenTest.gitDrivenTester
import com.thorg.core.markdown.shallowParse.NoteShallowParserL1
import com.thorg.core.markdown.shallowParse.standard
import com.thorg.core.testutil.TF.Companion.yamlMapper
import kotlinx.coroutines.CancellationException

val COMMIT_WITH_PUBLIC_GLASSTHOUGHT_FILES = "7a92381"
val COMMIT_WITHOUT_GLASSTHOUGHT_FILES = "364ecdd"

/** Sandbox file.  */
class BenchmarkAttemptOfFileParsingToUncacheFiles {
  companion object {
    suspend fun go() {
      val tester =
        gitDrivenTester(
          additionalTestFolderPrefix = "BenchmarkAttemptOfFileParsingToUncacheFiles",
        )

      tester.setStateToCommit(COMMIT_WITH_PUBLIC_GLASSTHOUGHT_FILES)

      val howManyToRunInEachCase = 5

      println("--------------------------------------------------------------------------------")
      println("Without touch (before timing)")
      for (i in 1..howManyToRunInEachCase) {
        timeParsing(
          tester,
          false,
          false,
          false,
        )
      }
      println("--------------------------------------------------------------------------------")
      println("With touch (before timing)")
      for (i in 1..howManyToRunInEachCase) {
        timeParsing(
          tester,
          true,
          false,
          false,
        )
      }
      println("--------------------------------------------------------------------------------")
      println("With write of empty line before timing")
      for (i in 1..howManyToRunInEachCase) {
        timeParsing(
          tester,
          true,
          true,
          false,
        )
      }
      println("--------------------------------------------------------------------------------")
      println("With hard reset before timing")
      for (i in 1..howManyToRunInEachCase) {
        timeParsing(
          tester,
          false,
          false,
          true,
        )
      }
    }

    private fun getParser(): NoteShallowParserL1 {
      val parser = NoteShallowParserL1.standard(yamlMapper)
      return parser
    }

    private suspend fun timeParsing(
      tester: GitDrivenTester,
      shouldTouchFilesBeforeParsing: Boolean,
      shouldWriteEmptyLineBeforeParsing: Boolean,
      shouldHardResetBeforeTiming: Boolean,
    ) {
      val parser = getParser()
      val markdownFiles = getGlassthoughtMarkdownFiles(tester)

      if (shouldTouchFilesBeforeParsing) {
        for (file in markdownFiles) {
          file.touch()
        }
      }

      if (shouldWriteEmptyLineBeforeParsing) {
        for (file in markdownFiles) {
          file.appendText("", true)
        }
      }

      if (shouldHardResetBeforeTiming) {
        // Commit before glass thought is added
        tester.setStateToCommit(COMMIT_WITHOUT_GLASSTHOUGHT_FILES)
        tester.setStateToCommit(COMMIT_WITH_PUBLIC_GLASSTHOUGHT_FILES)
      }

      val preStampMillis = system().currentTimeMillis()
      for (file in markdownFiles) {
        try {
          parser.shallowParse(file)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          println("Failed to parse ${file.absoluteNormalizedPathStr}")
          throw e
        }
      }

      println("Took ${system().currentTimeMillis() - preStampMillis}ms to parse ${markdownFiles.size} files")
    }

    private fun getGlassthoughtMarkdownFiles(tester: GitDrivenTester): List<File> {
      val publicVault = tester.repoDirectory()

      val allFiles = publicVault.listFilesRecursively()
      val markdownFiles = allFiles.filter { it.name.endsWith(".md") }

      verify(markdownFiles.size > 9000) {
        MessageWithValues(
          "Expected public vault to have more than 900 files",
        )
      }
      return markdownFiles
    }
  }
}
