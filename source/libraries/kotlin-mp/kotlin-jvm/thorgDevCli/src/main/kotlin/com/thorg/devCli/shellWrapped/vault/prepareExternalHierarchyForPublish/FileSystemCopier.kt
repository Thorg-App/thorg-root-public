package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.out.OutFactory

/**
 * Determines if a note should be copied to external hierarchy.
 *
 * @param noteNameLowercase Note name without extension, in lowercase
 * @param allowedExactMatches Exact note name matches to copy
 * @param allowedHierarchyPrefixes Hierarchy prefixes (note itself and all children) to copy
 * @return true if note should be copied
 */
fun shouldCopyNote(
  noteNameLowercase: String,
  allowedExactMatches: Set<String>,
  allowedHierarchyPrefixes: List<String>,
): Boolean {
  // Exact matches
  if (noteNameLowercase in allowedExactMatches) return true

  // Hierarchy matches (note itself or children with dot separator)
  return allowedHierarchyPrefixes.any { prefix ->
    noteNameLowercase == prefix || noteNameLowercase.startsWith("$prefix.")
  }
}

/**
 * Gets filename without extension.
 *
 * Example: "foo.md" -> "foo"
 */
private fun File.nameWithoutExtension(): String =
  if (extension.isEmpty()) {
    name
  } else {
    name.removeSuffix(".$extension")
  }

/**
 * [FileSystemCopier] for [com.thorg.devCli.shellWrapped.vault.PrepareExternalHierarchyForPublishMain]
 *
 * Handles filesystem-level copying of filtered notes.
 *
 * Uses simple filesystem operations without requiring a kernel.
 */
class FileSystemCopier(
  private val outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(FileSystemCopier::class)

  /**
   * Prepares destination directory by clearing and recreating it.
   *
   * @param destVaultDir Destination vault directory
   */
  suspend fun prepareDestination(destVaultDir: Directory) {
    if (destVaultDir.exists()) {
      out.info("clearing_destination") { listOf(Val(destVaultDir.path, ValType.FILE_PATH_TYPED)) }
      destVaultDir.deleteRecursively()
    }
    destVaultDir.mkdirs()
    out.info("destination_prepared") { listOf(Val(destVaultDir.path, ValType.FILE_PATH_TYPED)) }
  }

  /**
   * Copies filtered notes from source to destination vault.
   *
   * Uses functional approach without mutable state accumulation.
   *
   * @param sourceVaultDir Source vault directory
   * @param destVaultDir Destination vault directory
   * @param allowedExactMatches Exact note name matches to copy
   * @param allowedHierarchyPrefixes Hierarchy prefixes (note itself and all children) to copy
   * @return Number of notes copied
   * @throws IllegalArgumentException if source vault doesn't exist
   */
  suspend fun copyFilteredNotes(
    sourceVaultDir: Directory,
    destVaultDir: Directory,
    allowedExactMatches: Set<String>,
    allowedHierarchyPrefixes: List<String>,
  ): Int {
    if (!sourceVaultDir.exists()) {
      throw IllegalArgumentException("Source vault does not exist: ${sourceVaultDir.path}")
    }

    // Get all .md files in source vault
    val noteFiles =
      sourceVaultDir
        .listFiles()
        .filter { it.extension == "md" }

    // Filter and copy using functional approach (no mutable state)
    return noteFiles
      .filter { file ->
        val noteNameLowercase = file.nameWithoutExtension().lowercase()
        shouldCopyNote(noteNameLowercase, allowedExactMatches, allowedHierarchyPrefixes)
      }.onEach { file ->
        val destFilePath = destVaultDir.resolve(file.name).path
        file.copyTo(destFilePath, shouldOverwrite = true)

        out.debug("copied_note") {
          listOf(
            Val(file.nameWithoutExtension(), ValType.NOTE_NAME),
            Val(destFilePath, ValType.FILE_PATH_TYPED),
          )
        }
      }.count()
      .also { count ->
        out.info("copy_complete", Val(count, ValType.COUNT))
      }
  }

  /**
   * Copies additional files (non-note files) from source to destination vault.
   *
   * Files that don't exist in source are skipped with a warning but don't cause failure.
   * This allows for flexible configuration where not all vaults may have all additional files.
   *
   * @param sourceVaultDir Source vault directory
   * @param destVaultDir Destination vault directory
   * @param fileNames List of file names to copy (e.g., ["root.schema.yml"])
   * @return Number of files successfully copied
   */
  suspend fun copyAdditionalFiles(
    sourceVaultDir: Directory,
    destVaultDir: Directory,
    fileNames: List<String>,
  ): Int =
    fileNames
      .mapNotNull { fileName ->
        val sourceFile = sourceVaultDir.resolve(fileName)

        if (!sourceFile.exists()) {
          out.warn(
            "additional_file_not_found",
            listOf(
              Val(fileName, ValType.FILE_NAME),
              Val(sourceFile.path, ValType.FILE_PATH_TYPED),
            ),
          )
          null
        } else {
          sourceFile
        }
      }.onEach { sourceFile ->
        val destFilePath = destVaultDir.resolve(sourceFile.name).path
        sourceFile.copyTo(destFilePath, shouldOverwrite = true)

        out.info("copied_additional_file") {
          listOf(
            Val(sourceFile.name, ValType.FILE_NAME),
            Val(destFilePath, ValType.FILE_PATH_TYPED),
          )
        }
      }.count()
      .also { count ->
        out.info("additional_files_copy_complete", Val(count, ValType.COUNT))
      }
}
