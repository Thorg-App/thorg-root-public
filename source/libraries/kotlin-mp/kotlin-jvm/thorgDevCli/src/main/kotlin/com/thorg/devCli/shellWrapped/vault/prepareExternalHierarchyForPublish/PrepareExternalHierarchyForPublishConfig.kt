package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.util.envDirectory

/**
 * Configuration for PrepareExternalHierarchyForPublish tool.
 *
 * @property force If true, return exit code 0 even if validation errors exist
 * @property sourceVaultDir Source vault directory containing notes to filter
 * @property destWorkspaceDir Destination workspace directory
 * @property destVaultDir Destination vault directory (where filtered notes are copied)
 * @property forbiddenWords List of forbidden words to check for (case-insensitive)
 * @property allowedExactMatches Exact note name matches (lowercase) to copy
 * @property allowedHierarchyPrefixes Hierarchy prefixes (note itself and all children) to copy.
 *   Linked relationship/tag notes are discovered automatically, so only specify primary hierarchies.
 * @property exemptDocNoteIds Note IDs that are allowed to be in ThorgDocNoteId.kt/DocNoteId.ts
 *   without requiring a published (externalized) note.
 * @property urlScanFileExtensions File extensions to scan for doc note URL references.
 *   Used to discover note IDs from URLs like https://notes.thorg.app/notes/XXX/
 */
data class PrepareExternalHierarchyForPublishConfig(
  val force: Boolean,
  val sourceVaultDir: Directory,
  val destWorkspaceDir: Directory,
  val destVaultDir: Directory,
  val forbiddenWords: List<String>,
  val allowedExactMatches: Set<String>,
  val allowedHierarchyPrefixes: List<String>,
  val additionalFilesToAddFullFileNames: List<String>,
  val exemptDocNoteIds: Set<String>,
  val urlScanFileExtensions: List<String>,
) {
  companion object {
    /**
     * Parses CLI arguments and creates configuration.
     *
     * Supported arguments:
     * - --by-pass-validation: Return exit code 0 even if validation errors exist
     *
     * Requires THORG_ROOT environment variable to be set.
     * Requires THORG_VAULT environment variable to be set.
     *
     * @throws IllegalArgumentException if THORG_ROOT is not set or doesn't exist
     */
    fun parse(args: Array<String>): PrepareExternalHierarchyForPublishConfig {
      val force = args.contains("--by-pass-validation")

      // Validate THORG_ROOT exists
      val thorgRoot =
        System.getenv("THORG_ROOT")
          ?: throw IllegalArgumentException("THORG_ROOT environment variable not set")

      val thorgRootDir = directory(thorgRoot)
      if (!thorgRootDir.exists()) {
        throw IllegalArgumentException("THORG_ROOT directory does not exist: $thorgRoot")
      }

      return PrepareExternalHierarchyForPublishConfig(
        force = force,
        sourceVaultDir = envDirectory("THORG_VAULT"),
        destWorkspaceDir = directory("$thorgRoot/dendron_notes_external"),
        destVaultDir = directory("$thorgRoot/dendron_notes_external/thorg-vault-external"),
        forbiddenWords = listOf("TODO", "FIXME", "HACK", "#internal", "TNI"),
        allowedExactMatches = setOf("t", "root"),
        allowedHierarchyPrefixes = listOf("t.ext"), // Simplified - discovery handles rel/tags
        additionalFilesToAddFullFileNames = listOf("root.schema.yml"),
        exemptDocNoteIds = emptySet(), // No exempt doc notes by default
        urlScanFileExtensions = listOf("kt", "ts", "json"), // Default file extensions for URL scanning
      )
    }
  }
}
