package com.thorg.server.controller.dev.impl

import com.asgard.core.annotation.VibedIn
import com.fasterxml.jackson.databind.node.ObjectNode
import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import io.micronaut.serde.annotation.Serdeable
import java.nio.file.Files
import java.nio.file.Paths

@Serdeable
data class Concern(
  // Indicates a newly created file which contains the supporting data for the concern.
  // For example, a file containing object nodes that are found in lucene but not in the note map.
  val file: String,
  val description: String,
)

/**
 * Analyzes various aspects of the Thorg state to identify potential data inconsistencies or concerns.
 *
 * Current Checks:
 * - Note IDs in the map missing from Lucene documents.
 * - Note IDs in Lucene documents missing from the map.
 * - Note files on disk that are not represented in the noteIdToNoteMap.
 * - Entries in the noteIdToNoteMap whose corresponding file path is not found on disk.
 */
@VibedIn
class ConcernAnalyzer(
  private val thorgKernel: ThorgKernel, // Now required to access vault files
  private val noteIdToNoteMap: Map<String, Note>,
  private val luceneDocuments: List<ObjectNode>,
  // totalVaultNoteCount is removed, as we compare actual file sets now
) {
  private val noteIdToNoteMapAndLuceneDocsConcernGenerator =
    NoteIdToNoteMapAndLuceneDocsConcernGenerator(noteIdToNoteMap, luceneDocuments)

  // Instantiate the new generator for comparing actual files vs. the map
  private val vaultFilesVsNoteMapConcernGenerator =
    VaultFilesVsNoteMapConcernGenerator(thorgKernel, noteIdToNoteMap)

  /**
   * Gathers all concerns by running various analyzers.
   *
   * @return a list of well-formed concerns indicating data mismatches or issues.
   */
  suspend fun analyzeAndGiveWellFormedConcerns(): List<Concern> {
    // Concerns related to Lucene vs Note Map mismatches
    val concernsMissingInLucene = noteIdToNoteMapAndLuceneDocsConcernGenerator.generateConcernsForMissingInLucene()
    val concernsMissingInMap = noteIdToNoteMapAndLuceneDocsConcernGenerator.generateConcernsForMissingInMap()

    // Concerns related to file system vs note map mismatches
    val fileMapMismatchConcerns = vaultFilesVsNoteMapConcernGenerator.generateConcerns()

    // Combine all generated concerns
    return concernsMissingInLucene + concernsMissingInMap + fileMapMismatchConcerns
  }
}

/**
 * Helper class responsible for generating specific concerns based on data mismatches
 * between the note map and Lucene documents.
 * (Content is the same as the previous version, included for completeness)
 */
internal class NoteIdToNoteMapAndLuceneDocsConcernGenerator(
  private val noteIdToNoteMap: Map<String, Note>,
  private val luceneDocuments: List<ObjectNode>,
) {
  /**
   * Generates concerns for note IDs that exist in the note map but are missing from Lucene documents.
   *
   * @return list of concerns for missing Lucene documents.
   */
  suspend fun generateConcernsForMissingInLucene(): List<Concern> {
    val luceneNoteIds = luceneDocuments.mapNotNull { it.get("note_id")?.asText() }.toSet()

    val missingIds = noteIdToNoteMap.keys.filter { it !in luceneNoteIds }
    return missingIds.map { id ->
        val note = noteIdToNoteMap[id]
        val supportingDataContent =
          if (note != null) {
            """
            Note ID: ${note.id}
            Note Name: ${note.noteNameOriginalCase}
            File Path: ${note.fullFilePathStr}
            Vault: ${note.vault.name}
            Title: ${note.title}
            Updated: ${note.updatedMillis()}
            """.trimIndent()
          } else {
            "Note details not found in map for ID: $id"
          }

        val filename = "concern_note_missing_in_lucene_$id.txt"
        val filePath = writeSupportingDataToFile(filename, supportingDataContent)
        Concern(
          file = filePath,
          description = "Note with id [$id] exists in the note map but is missing from Lucene documents.",
        )
      }
  }

  /**
   * Generates concerns for note IDs that exist in Lucene documents but are missing from the note map.
   *
   * @return list of concerns for missing note map entries.
   */
  fun generateConcernsForMissingInMap(): List<Concern> {
    val luceneNoteIds = luceneDocuments.mapNotNull { it.get("note_id")?.asText() }.toSet()

    return luceneNoteIds
      .filter { it !in noteIdToNoteMap }
      .map { id ->
        val matchingDocs = luceneDocuments.filter { it.get("note_id")?.asText() == id }
        val supportingDataContent = matchingDocs.joinToString(separator = "\n---\n") { it.toPrettyString() }
        val filename = "concern_lucene_missing_in_map_$id.jsonl"
        val filePath = writeSupportingDataToFile(filename, supportingDataContent)
        Concern(
          file = filePath,
          description = "Lucene document with note_id [$id] is not present in the note map.",
        )
      }
  }
}

/**
 * Helper class responsible for generating concerns based on mismatches between
 * note files found directly in vaults and the notes represented in the noteIdToNoteMap.
 */
internal class VaultFilesVsNoteMapConcernGenerator(
  private val thorgKernel: ThorgKernel,
  private val noteIdToNoteMap: Map<String, Note>,
) {
  /**
   * Generates concerns for discrepancies between vault files and the note map.
   *
   * @return A list of concerns detailing files missing from the map and map entries missing files.
   */
  suspend fun generateConcerns(): List<Concern> {
    // Get file paths directly from vault listings (assuming .md files are notes)
    // Adjust the filtering logic if note identification is more complex (e.g., checking frontmatter)
    val vaultFilePathsAndVaults =
      thorgKernel
        .workspace()
        .getVaults()
        .flatMap { vault ->
          vault.noteCandidateFiles().map { file -> file.absoluteNormalizedPathStr to vault.name }
        }.toMap() // Use toMap to handle potential duplicates gracefully (last one wins)
    val vaultFilePaths = vaultFilePathsAndVaults.keys

    // Get file paths associated with notes currently in the map
    // Using fullFilePathStr assuming it's the canonical path used for comparison
    val noteMapFilePaths = noteIdToNoteMap.values.map { it.fullFilePathStr }.toSet()

    val concerns = mutableListOf<Concern>()

    // 1. Find files on disk that are NOT in the note map
    val filesMissingFromMap = vaultFilePaths - noteMapFilePaths
    filesMissingFromMap.forEach { filePath ->
      val vaultName = vaultFilePathsAndVaults[filePath] ?: "UnknownVault"
      val filenameOnly = Paths.get(filePath).fileName.toString()
      val concernFilename = "concern_file_missing_from_map_$filenameOnly.txt"
      val supportingContent =
        """
        File found on disk but not in the noteIdToNoteMap.
        Vault: $vaultName
        Full Path: $filePath
        Reason: This file might have failed parsing, be a duplicate that was ignored, or is not considered a valid note by the map generation process.
        """.trimIndent()
      val concernFilePath = writeSupportingDataToFile(concernFilename, supportingContent)
      concerns.add(
        Concern(
          file = concernFilePath,
          description = "File found in vault '$vaultName' at path '$filePath' but is not represented in the Note ID map.",
        ),
      )
    }

    // 2. Find notes in the map whose file path is NOT found on disk
    // We need to iterate the map values to get both ID and path for the concern
    noteIdToNoteMap.values.forEach { note ->
      if (note.fullFilePathStr !in vaultFilePaths) {
        // It's possible a note exists in the map but its file is gone (or path changed unexpectedly)
        val concernFilename = "concern_map_entry_missing_file_${note.id}.txt"
        val supportingContent =
          """
          Note ID exists in noteIdToNoteMap, but its associated file was not found during vault scan.
          Note ID: ${note.id}
          Note Name: ${note.noteNameOriginalCase}
          Recorded File Path: ${note.fullFilePathStr}
          Vault: ${note.vault.name}
          Reason: The file might have been deleted, moved, renamed outside of the application, or the path stored in the note map is incorrect/stale.
          """.trimIndent()
        val concernFilePath = writeSupportingDataToFile(concernFilename, supportingContent)
        concerns.add(
          Concern(
            file = concernFilePath,
            description = "Note ID [${note.id}] exists in map (path: '${note.fullFilePathStr}') but its file was not found during vault scan.",
          ),
        )
      }
    }

    return concerns
  }
}

/**
 * Writes the provided supporting data content to a file in the system's temporary directory.
 * Ensures the temporary directory exists.
 *
 * @param filename The name of the file to create (including extension).
 * @param content The content to be written to the file.
 * @return The absolute path string of the created file.
 */
private fun writeSupportingDataToFile(
  filename: String,
  content: String,
): String {
  val tmpDir = System.getProperty("java.io.tmpdir")
  // Sanitize filename slightly more aggressively for file system compatibility
  val safeFilename = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
  val filePath = Paths.get(tmpDir, safeFilename)

  Files.createDirectories(filePath.parent) // Ensure tmp dir exists

  // Using Java NIO
  Files.writeString(filePath, content)
  return filePath.toAbsolutePath().normalize().toString()
}
