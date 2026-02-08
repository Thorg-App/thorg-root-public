package com.thorg.core.dev_only.lucene

import com.asgard.core.annotation.DevOnly
import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import org.apache.lucene.index.DirectoryReader
import org.apache.lucene.store.FSDirectory
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Paths

/**
 * Utility class for reading Lucene index documents and converting them to JSON-friendly ObjectNode format.
 *
 * This class provides functionality to read all non-deleted documents from a Lucene index directory
 * and return them as structured ObjectNodes, making it easier to inspect and work with Lucene index
 * data during development.
 */
@DevOnly
@VibedIn(primaryModelUsed = LLMModel.Gemini_2_5)
class DevLuceneIndexReader(
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DevLuceneIndexReader::class)
  private val objectMapper: ObjectMapper = jacksonObjectMapper()

  suspend fun readDocumentsAsObjectNodes(directoryLuceneIndex: DirectoryLuceneIndex): List<ObjectNode> =
    this.readDocumentsAsObjectNodes(directoryLuceneIndex.path.absoluteNormalizedPathStr)

  /**
   * Reads all non-deleted documents from a Lucene index directory and returns
   * them as a list of ObjectNodes.
   *
   * Each document in the returned list includes:
   * - A special "_docId" field containing the global document ID
   * - All indexed fields with their values
   * - Multi-valued fields are represented as JSON arrays
   * - Binary data is represented as "[BINARY_DATA]" placeholder strings
   *
   * @param indexDirectoryPath The absolute path to the Lucene index directory.
   * @return A list of ObjectNode representations of the Lucene documents.
   * @throws java.nio.file.NoSuchFileException if the index directory does not exist.
   * @throws IllegalStateException if the index does not exist or is empty.
   */
  suspend fun readDocumentsAsObjectNodes(indexDirectoryPath: String): List<ObjectNode> {
    val documents = mutableListOf<ObjectNode>()
    val path = Paths.get(indexDirectoryPath)

    if (!Files.exists(path)) {
      throw NoSuchFileException("Lucene index directory not found at $indexDirectoryPath")
    }

    FSDirectory.open(path).use { directory ->
      // Check if the index exists and is not empty
      if (!DirectoryReader.indexExists(directory)) {
        throw IllegalStateException("Lucene index does not exist or is empty at path $indexDirectoryPath")
      }

      DirectoryReader.open(directory).use { reader ->
        val maxDoc = reader.maxDoc()
        val numDocs = reader.numDocs() // Number of non-deleted documents

        out.info(
          "Reading Lucene index documents",
          Val(maxDoc, ValType.NUMBER_OF_DOCUMENTS, "total_documents_in_index"),
          Val(numDocs, ValType.NUMBER_OF_DOCUMENTS, "live_documents_in_index"),
        )

        for (leafReaderContext in reader.leaves()) {
          val leafReader = leafReaderContext.reader()
          val liveDocs = leafReader.liveDocs
          val docBase = leafReaderContext.docBase
          val storedFields = leafReader.storedFields()

          for (docId in 0 until leafReader.maxDoc()) {
            // Skip deleted documents
            if (liveDocs != null && !liveDocs.get(docId)) {
              continue
            }

            val doc = storedFields.document(docId)
            val objectNode = objectMapper.createObjectNode()

            // Add document ID (global ID)
            objectNode.put("_docId", docBase + docId)

            for (field in doc.getFields()) {
              val fieldName = field.name()
              val existingNode = objectNode.get(fieldName)

              // Determine the value to add and add it to the ObjectNode
              when {
                field.stringValue() != null -> {
                  addValueToObjectNode(objectNode, fieldName, existingNode, field.stringValue())
                }

                field.numericValue() != null -> {
                  addValueToObjectNode(objectNode, fieldName, existingNode, field.numericValue())
                }

                field.binaryValue() != null -> {
                  // Represent binary data as a placeholder string
                  addValueToObjectNode(objectNode, fieldName, existingNode, "[BINARY_DATA]")
                }

                else -> {
                  // Handle unknown types
                  addValueToObjectNode(objectNode, fieldName, existingNode, "[UNKNOWN_TYPE]")
                }
              }
            }
            documents.add(objectNode)
          }
        }

        // Verify count matches reader.numDocs()
        if (documents.size != numDocs) {
          out.warn(
            "Mismatch between counted documents and reader.numDocs()",
            Val(documents.size, ValType.COUNT, "counted_docs"),
            Val(numDocs, ValType.COUNT, "reader_numDocs"),
          )
        }
      }
    }
    return documents
  }

  /**
   * Helper function to handle single vs multi-value fields for ObjectNode.
   *
   * If the field doesn't exist yet, it's added as a single value.
   * If the field already exists as a single value, it's converted to an array with both values.
   * If the field is already an array, the new value is appended.
   */
  private fun addValueToObjectNode(
    node: ObjectNode,
    fieldName: String,
    existingNode: JsonNode?,
    value: Any?,
  ) {
    // Convert value to appropriate JsonNode type before adding
    val valueNode =
      objectMapper.valueToTree<JsonNode>(value)
        ?: return // Skip null values

    if (existingNode == null) {
      // First value for this field
      node.set<JsonNode>(fieldName, valueNode)
    } else {
      // Field already exists, handle multi-value
      if (existingNode is ArrayNode) {
        // Already an array, add to it
        existingNode.add(valueNode)
      } else {
        // Convert single value to an array and add the new value
        val arrayNode = objectMapper.createArrayNode()
        arrayNode.add(existingNode) // Add the original value first
        arrayNode.add(valueNode) // Add the new value
        node.set<JsonNode>(fieldName, arrayNode) // Replace single value with array
      }
    }
  }
}
