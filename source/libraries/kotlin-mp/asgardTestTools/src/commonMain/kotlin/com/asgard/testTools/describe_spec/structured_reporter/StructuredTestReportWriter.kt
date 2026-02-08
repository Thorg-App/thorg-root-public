@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.asgard.testTools.describe_spec.structured_reporter

import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.asgard.testTools.describe_spec.structured_reporter.data.SpecTestResults
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultEntry
import com.asgard.testTools.describe_spec.structured_reporter.data.TestResultStatus
import kotlinx.serialization.json.Json

/**
 * Writes structured test results as two files per spec:
 *
 * 1. **Committable markdown** at `test-results/{SpecClassName}.test.result.md`
 *    with YAML frontmatter (stable metadata) and a clean hierarchical body (no volatile data).
 *
 * 2. **Gitignored JSON** at `test-results/.out/{SpecClassName}.test.result.json`
 *    with full machine-readable results including timestamps and durations.
 *
 * The markdown file is designed to produce stable git diffs: identical test behavior
 * produces identical file content, so only actual behavioral changes appear in diffs.
 */
object StructuredTestReportWriter {

  private const val MARKDOWN_OUTPUT_DIR = "test-results"
  private const val METADATA_OUTPUT_DIR = "test-results/.out"
  private const val FILE_NAME_TEMPLATE_SUFFIX = ".test.result"

  private val jsonSerializer = Json { prettyPrint = true }

  /**
   * Writes the test results to both a markdown file and a JSON metadata file.
   *
   * File write failures are caught and logged to stderr independently for each file,
   * so a JSON write failure does not prevent the markdown from being written (and vice versa).
   *
   * @param results The aggregated test results for a spec
   * @param outFactory Optional OutFactory (unused, kept for API compatibility)
   * @return The markdown file that was written, or null if the markdown write failed
   */
  @Suppress("UNUSED_PARAMETER")
  fun write(results: SpecTestResults, outFactory: OutFactory? = null): File? {
    val markdownFile = writeToFile(
      outputDir = MARKDOWN_OUTPUT_DIR,
      specClassName = results.specClassName,
      extension = "md",
      fileLabel = "markdown",
      content = generateMarkdown(results),
    )
    writeToFile(
      outputDir = METADATA_OUTPUT_DIR,
      specClassName = results.specClassName,
      extension = "json",
      fileLabel = "JSON",
      content = generateJson(results),
    )
    return markdownFile
  }

  /**
   * Generates markdown content from test results.
   *
   * Output format: YAML frontmatter with stable metadata, followed by a clean
   * hierarchical body with status markers. No timestamps or durations appear
   * in the output, ensuring stable git diffs.
   */
  fun generateMarkdown(results: SpecTestResults): String {
    val sb = StringBuilder()

    appendFrontmatter(sb, results)
    appendFailedTestsSection(sb, results)
    appendHierarchicalTestsSection(sb, results)

    return sb.toString()
  }

  /**
   * Generates JSON content with full machine-readable test results.
   *
   * Includes all volatile data (timestamps, durations) that is excluded
   * from the committable markdown output.
   */
  fun generateJson(results: SpecTestResults): String {
    val jsonModel = results.toJsonModel()
    return jsonSerializer.encodeToString(SpecTestResultsJson.serializer(), jsonModel)
  }

  private fun appendFrontmatter(sb: StringBuilder, results: SpecTestResults) {
    sb.appendLine("---")
    sb.appendLine("spec: \"${results.specClassName}\"")
    sb.appendLine("status: ${results.overallStatus}")
    sb.appendLine("total: ${results.results.size}")
    sb.appendLine("passed: ${results.passedCount}")
    sb.appendLine("failed: ${results.failedCount}")
    sb.appendLine("skipped: ${results.skippedCount}")
    sb.appendLine("---")
  }

  private fun appendFailedTestsSection(sb: StringBuilder, results: SpecTestResults) {
    if (results.failedTests.isEmpty()) return

    sb.appendLine()
    sb.appendLine("## Failed Tests")
    sb.appendLine()
    for (failed in results.failedTests) {
      sb.appendLine("- ${failed.fullPathAsString()}")
      if (failed.errorMessage != null) {
        sb.appendLine("  - Error: ${failed.errorMessage}")
      }
    }
  }

  /**
   * Appends hierarchical test results to the StringBuilder.
   *
   * Generates markdown directly from sorted results by tracking depth changes.
   * No intermediate tree structure needed.
   */
  private fun appendHierarchicalTestsSection(sb: StringBuilder, results: SpecTestResults) {
    sb.appendLine()

    if (results.results.isEmpty()) {
      sb.appendLine("*No tests were run*")
      return
    }

    appendHierarchicalTests(sb, results.results)
  }

  private fun appendHierarchicalTests(sb: StringBuilder, results: List<TestResultEntry>) {
    // Sort by full path to ensure proper ordering
    val sorted = results.sortedBy { it.fullPath.joinToString("\u0000") }

    // Track the current path prefix to detect when we need new container headings
    var currentPrefix = emptyList<String>()

    for (entry in sorted) {
      val containerPath = entry.containerPath

      // Emit container headings for any new path segments
      val commonPrefixLength = currentPrefix.zip(containerPath).takeWhile { it.first == it.second }.size

      // For each new container level, emit a heading
      for (depth in commonPrefixLength until containerPath.size) {
        val indent = "  ".repeat(depth)
        sb.appendLine("$indent- ${containerPath[depth]}")
      }

      // Emit the test result (no duration -- volatile data goes to JSON only)
      val testIndent = "  ".repeat(containerPath.size)
      val statusIcon = entry.status.toIcon()
      sb.appendLine("$testIndent- $statusIcon ${entry.testName}")

      currentPrefix = containerPath
    }
  }

  /**
   * Writes content to a file within the given output directory, with graceful error handling.
   *
   * @return The written file, or null if the write failed
   */
  private fun writeToFile(
    outputDir: String,
    specClassName: String,
    extension: String,
    fileLabel: String,
    content: String,
  ): File? {
    return try {
      val dir = directory(outputDir)
      if (!dir.exists()) {
        dir.mkdirs()
      }

      val outputFile = file("$outputDir/$specClassName$FILE_NAME_TEMPLATE_SUFFIX.$extension")
      outputFile.writeText(content)
      outputFile
    } catch (e: Exception) {
      System.err.println("WARNING: Failed to write structured test report $fileLabel for $specClassName: ${e.message}")
      null
    }
  }
}

/**
 * Converts status to text-based icon (no emojis per CLAUDE.md guidelines).
 */
private fun TestResultStatus.toIcon(): String = when (this) {
  TestResultStatus.PASSED -> "[PASS]"
  TestResultStatus.FAILED -> "[FAIL]"
  TestResultStatus.SKIPPED -> "[SKIP]"
}
