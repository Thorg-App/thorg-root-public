package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.out.LogLevel
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import java.io.File

/**
 * Parses doc note IDs from ThorgDocNoteId.kt and DocNoteId.ts files,
 * and scans source files for doc note URL references.
 *
 * Extracts all note IDs that are referenced in the codebase for documentation purposes.
 * These IDs should all exist in the exported notes to ensure documentation links work.
 */
object DocNoteIdParser {
  private val EXCLUDED_DIRS =
    setOf(
      "build",
      ".git",
      "node_modules",
      ".gradle",
      ".idea",
      "test",
      "jvmTest",
      "commonTest",
    )

  /**
   * Gets all note IDs from ThorgDocNoteId enum.
   *
   * Uses direct enum access instead of file parsing for robustness.
   *
   * @return Set of note IDs from the ThorgDocNoteId enum
   */
  fun getThorgDocNoteIds(): Set<String> = ThorgDocNoteId.entries.map { it.noteId }.toSet()

  /**
   * Parses DocNoteId.ts file to extract note IDs.
   *
   * Extracts IDs from:
   * 1. DocNoteIds object - noteId fields like: `noteId: 'xxx',`
   * 2. DocNoteId enum - string values like: `FindingJava = 'xxx',`
   *
   * @param file The DocNoteId.ts file
   * @return Set of note IDs found in the file
   */
  fun parseDocNoteIdTypeScript(file: File): Set<String> {
    if (!file.exists()) {
      throw DocNoteIdParserException("DocNoteId.ts file not found at: ${file.absolutePath}")
    }

    val content = file.readText()

    // Match DocNoteIds object entries like: noteId: 'xxx',
    val noteIdFieldRegex = """noteId:\s*'([a-z0-9]+)'""".toRegex()

    // Match DocNoteId enum entries like: EnumName = 'xxx',
    val enumValueRegex = """\w+\s*=\s*'([a-z0-9]+)'""".toRegex()

    val noteIdFieldMatches =
      noteIdFieldRegex
        .findAll(content)
        .map { it.groupValues[1] }

    val enumValueMatches =
      enumValueRegex
        .findAll(content)
        .map { it.groupValues[1] }

    return (noteIdFieldMatches + enumValueMatches).toSet()
  }

  /**
   * Scans source files for doc note URL references.
   *
   * Searches for URLs matching the pattern: https://notes.thorg.app/notes/XXX/
   * where XXX is a note ID.
   *
   * Scans directories:
   * - source/libraries/kotlin-mp
   * - source/app/thorg-vscode
   *
   * @param thorgRoot Path to THORG_ROOT directory
   * @param fileExtensions File extensions to scan (e.g., ["kt", "ts", "json"])
   * @return Set of note IDs found in URL references
   */
  fun parseDocNoteIdsFromUrls(
    thorgRoot: String,
    fileExtensions: List<String>,
  ): Set<String> {
    val kotlinMpDir = File(thorgRoot, "source/libraries/kotlin-mp")
    val vscodeDir = File(thorgRoot, "source/app/thorg-vscode")

    val kotlinMpIds =
      if (kotlinMpDir.exists()) {
        scanDirectoryForNoteUrls(kotlinMpDir, fileExtensions)
      } else {
        emptySet()
      }

    val vscodeIds =
      if (vscodeDir.exists()) {
        scanDirectoryForNoteUrls(vscodeDir, fileExtensions)
      } else {
        emptySet()
      }

    return kotlinMpIds + vscodeIds
  }

  /**
   * Scans a directory tree for doc note URL references.
   *
   * Excludes directories: build, .git, node_modules, .gradle, .idea
   *
   * @param baseDir Directory to scan
   * @param fileExtensions File extensions to include
   * @return Set of note IDs found in URLs
   */
  private fun scanDirectoryForNoteUrls(
    baseDir: File,
    fileExtensions: List<String>,
  ): Set<String> {
    // Regex pattern: https://notes.thorg.app/notes/[note_id]/
    // Captures note ID in group 1, handles optional trailing slash
    val urlPattern = """https://notes\.thorg\.app/notes/([a-z0-9]+)/?""".toRegex()

    return baseDir
      .walk()
      .onEnter { dir ->
        // Skip excluded directories
        dir.name !in EXCLUDED_DIRS
      }.filter { file ->
        // Only process files with specified extensions
        file.isFile && fileExtensions.any { ext -> file.name.endsWith(".$ext") }
      }.flatMap { file ->
        try {
          // Find all URL matches in file content
          val content = file.readText()
          urlPattern
            .findAll(content)
            .map { it.groupValues[1] }
            .asIterable()
        } catch (e: Exception) {
          // Skip files that can't be read
          emptyList()
        }
      }.toSet()
  }

  /**
   * Parses all sources and returns all unique note IDs.
   *
   * Sources:
   * 1. ThorgDocNoteId enum entries (direct access)
   * 2. DocNoteId.ts object and enum entries (file parsing)
   * 3. URL references in source files (https://notes.thorg.app/notes/XXX/)
   *
   * @param thorgRoot Path to THORG_ROOT directory
   * @param urlScanFileExtensions File extensions to scan for URLs (default: ["kt", "ts", "json"])
   * @return Set of all doc note IDs from all sources
   * @throws DocNoteIdParserException if files are not found or parsing fails
   */
  fun parseAllDocNoteIds(
    thorgRoot: String,
    urlScanFileExtensions: List<String> = listOf("kt", "ts", "json"),
  ): Set<String> {
    val tsFile =
      File(
        thorgRoot,
        "source/app/thorg-vscode/libs/core-shared/thorg-core-shared-ts/src/core/userIO/outputToUser/data/DocNoteId.ts",
      )

    val kotlinIds = getThorgDocNoteIds()
    val tsIds = parseDocNoteIdTypeScript(tsFile)
    val urlIds = parseDocNoteIdsFromUrls(thorgRoot, urlScanFileExtensions)

    return kotlinIds + tsIds + urlIds
  }
}

/**
 * Exception thrown when doc note ID parsing fails.
 *
 * This is a data error (file not found or malformed), not a system error,
 * so stack traces are omitted from logging for cleaner output.
 */
class DocNoteIdParserException(
  message: String,
) : AsgardBaseException(message) {
  override val shouldOmitStackTraceFromLogging = true
  override val logLevel: LogLevel = LogLevel.DATA_ERROR
}
