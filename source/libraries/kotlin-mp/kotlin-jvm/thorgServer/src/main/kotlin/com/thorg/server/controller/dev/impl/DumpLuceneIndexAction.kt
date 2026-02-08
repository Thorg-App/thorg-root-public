package com.thorg.server.controller.dev.impl

// kotlinx.serialization.Serializable is likely no longer needed here unless DevControllerDumpLuceneIndexSuccessResponse uses it
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.file.toJavaFile
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.thorg.core.dev_only.lucene.DevLuceneIndexReader
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.controller.dev.DumpLuceneIndexActionResponse
import com.thorg.server.controller.dev.LuceneIndexDump
import com.thorg.server.controller.dev.NoteIdToNoteMapDump
import java.io.BufferedWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class DumpLuceneIndexAction(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DumpLuceneIndexAction::class)
  private val luceneIndexReader = DevLuceneIndexReader(outFactory)

  // Keep objectMapper for writing JSONL, or inject ObjectMapper if preferred
  private val objectMapper: ObjectMapper = jacksonObjectMapper()

  suspend fun dumpLuceneIndex(outputFilePath: String = ""): DumpLuceneIndexActionResponse {
    val luceneIndexDir = thorgKernel.workspace().getSearchIndex().directoryLuceneIndex
    val indexDirectoryPath = luceneIndexDir.absoluteNormalizedPathStr

    // 1. Prepare output file path and directory
    val outputFile: File = getOutputFile(outputFilePath) // This already ensures parent dir exists

    // 2. Read documents using the utility class
    out.info("Attempting to read Lucene index from: $indexDirectoryPath")
    val documents = luceneIndexReader.readDocumentsAsObjectNodes(indexDirectoryPath)

    writeDocumentsToFile(documents, outputFile)

    val message = "Successfully dumped ${documents.size} Lucene documents to ${outputFile.absoluteNormalizedPathStr}"
    out.info(message)

    return DumpLuceneIndexActionResponse(
      luceneDocuments = documents,
      noteIdToNoteMap =
        thorgKernel
          .workspace()
          .getSearchIndex()
          .devData()
          .idToNoteMapCopy,
      luceneIndexDump =
        LuceneIndexDump(
          indexDirectoryPath,
          LuceneIndexDump.DocumentsDumped(
            outputFile.absoluteNormalizedPathStr,
            documents.size,
          ),
        ),
      noteIdToNoteMapDump =
        NoteIdToNoteMapDump(
          thorgKernel.workspace().getSearchIndex().sizeOfNoteIdToNoteMap(),
        ),
    )
  }

  private fun getConcernFiles(luceneDocuments: List<ObjectNode>): List<Concern> {
//    luceneDocuments.map {
//      it.get("")
//    }

    return emptyList()
  }

  private suspend fun writeDocumentsToFile(
    documents: List<ObjectNode>,
    outputFile: File,
  ) {
    // 3. Write documents to the file
    out.info("Writing ${documents.size} documents to: $outputFile")

    outputFile.toJavaFile().bufferedWriter().use { writer ->
      writeDocumentsToFile(documents, writer)
    }
  }

  // Extracted writing logic into a separate function
  private fun writeDocumentsToFile(
    documents: List<ObjectNode>,
    writer: BufferedWriter,
  ) {
    documents.forEach { docNode ->
      // Convert the ObjectNode to a JSON string and write it
      val jsonString = objectMapper.writeValueAsString(docNode)
      writer.write(jsonString)
      writer.newLine()
    }
  }

  private suspend fun getOutputFile(outputFilePath: String): File {
    val outputFilePathActual = getActualOutputPath(outputFilePath)

    // Ensure parent directory exists
    val outputFile = file(outputFilePathActual)
    val outputFileParent = outputFile.path.parent()
    // Use java.nio.file API for directory creation for better exception handling if needed
    if (outputFileParent != null && !outputFileParent.exists()) {
      out.info("Creating parent directory for output file: $outputFileParent")
      // Consider using Files.createDirectories for robustness
      outputFileParent.toDirectory().mkdirs()
    }
    return outputFile
  }

  /**
   * Generate a default output file path if not provided
   * */
  private fun getActualOutputPath(outputFilePath: String) =
    outputFilePath.ifBlank {
      val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
      // Ensure /tmp exists or use a more robust temporary directory strategy
      "/tmp/lucene_index_dump_$timestamp.jsonl"
    }

  // The old dumpLuceneDocuments method is now removed.
}
