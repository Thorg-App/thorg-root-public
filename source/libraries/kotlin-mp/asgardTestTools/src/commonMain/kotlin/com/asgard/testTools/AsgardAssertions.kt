package com.asgard.testTools

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.testTools.tmpNewDirInKotlinOutDir

class AsgardAssertions {
  companion object {
    fun assertEqualProvideDiffIfNot(
      expected: String,
      actual: String,
      expectedDescription: String = "",
      actualDescription: String = "",
    ) {
      if (expected != actual) {
        val newTmpDir = tmpNewDirInKotlinOutDir("equals_assert_strings")

        val expectedFile = newTmpDir.resolve("expected").writeText(expected)
        val actualFile = newTmpDir.resolve("actual").writeText(actual)

        var expectedHeading = "Expected"
        if (expectedDescription.isNotEmpty()) {
          expectedHeading += " ($expectedDescription)"
        }
        var actualHeading = "Actual"
        if (actualDescription.isNotEmpty()) {
          actualHeading += " ($actualDescription)"
        }
        throw AssertionError(
          "Expected the objects to be equal. But they weren't.\n " +
            "---------------------------------------------------------------------------------\n" +
            "## Diff:\n\n" +
            "> diff ${expectedFile.path} ${actualFile.path}\n\n" +
            "> diffm ${expectedFile.path} ${actualFile.path}\n\n" +
            "---------------------------------------------------------------------------------\n" +
            "## Inline object values:\n\n" +
            "### $expectedHeading\n" +
            "$expected\n" +
            "--------------\n" +
            "### $actualHeading\n" +
            "$actual\n" +
            "--------------\n" +
            "---------------------------------------------------------------------------------\n",
        )
      }
    }

    fun assertFilesMatch(
      dir1: Directory,
      dir2: Directory,
      shouldTrimFileContent: Boolean = false,
    ) {
      val pathsInDir1 = filePathsWithoutParentDir(dir1)
      val pathsInDir2 = filePathsWithoutParentDir(dir2)

      if (pathsInDir1.toSet() != pathsInDir2.toSet()) {
        val pathsOnlyInDir1 = pathsInDir1 - pathsInDir2.toSet()
        val pathsOnlyInDir2 = pathsInDir2 - pathsInDir1.toSet()

        val sb = StringBuilder()
        sb.appendLine(
          "Expected the files in the directories to match. " +
            "But found ${pathsInDir1.size} in ${dir1.path} and ${pathsInDir2.size} in ${dir2.path}.",
        )

        if (pathsOnlyInDir1.isNotEmpty()) {
          sb.appendLine()
          sb.appendLine("Files that are only in dir='${dir1.name}': $pathsOnlyInDir1.")
        }

        if (pathsOnlyInDir2.isNotEmpty()) {
          sb.appendLine()
          sb.appendLine("Files that are only in dir='${dir2.name}': $pathsOnlyInDir2.")
        }

        throw AssertionError(sb.toString())
      }

      pathsInDir1.zip(pathsInDir2).forEach { (path1, path2) ->
        assertEqual(path1, path2, dir1, dir2, shouldTrimFileContent)
      }
    }

    private fun assertEqual(
      path1: FilePath,
      path2: FilePath,
      dir1: Directory,
      dir2: Directory,
      shouldTrimFileContent: Boolean,
    ) {
      if (path1 != path2) {
        throw AssertionError(
          "Expected the paths to match. But they didn't. Path1: $path1. Path2: $path2",
        )
      }

      val file1 = dir1.resolve(path1)
      val file2 = dir2.resolve(path2)

      if (file1.isDirectory() && file2.isDirectory()) {
        // We verified that both paths point to a directory.
        return
      }

      val content1 = getText(file1, shouldTrimFileContent)
      val content2 = getText(file2, shouldTrimFileContent)

      if (content1 != content2) {
        throw AssertionError(
          "Expected the contents of ${path1.name} and ${path2.name} to match. " +
            "But they didn't. ${dir1.name}/${path1.name} had:\n$content1\nand " +
            "${dir2.name}/${path2.name} had:\n$content2",
        )
      }
    }

    private fun getText(
      file1: File,
      shouldTrimFileContent: Boolean,
    ): String {
      val text = file1.readText()
      if (shouldTrimFileContent) {
        return text.trim()
      }
      return text
    }

    private fun filePathsWithoutParentDir(dir: Directory): List<FilePath> =
      dir
        .listFilesRecursively(false)
        .sortedBy { it.name }
        .map { it.relativeTo(dir) }
  }
}

fun main(args: Array<String>) {
  AsgardAssertions.assertEqualProvideDiffIfNot("1", "2")
}
