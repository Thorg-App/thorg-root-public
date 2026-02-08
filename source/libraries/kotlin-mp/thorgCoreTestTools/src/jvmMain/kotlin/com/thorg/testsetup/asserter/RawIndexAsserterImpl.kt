package com.thorg.testsetup.asserter

import com.asgard.core.out.OutFactory
import com.fasterxml.jackson.databind.node.ObjectNode
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.dev_only.lucene.DevLuceneIndexReader

class RawIndexAsserterImpl(
  private val directoryLuceneIndex: DirectoryLuceneIndex,
  private val outFactory: OutFactory,
) : RawIndexAsserter {
  private val rawReader = DevLuceneIndexReader(outFactory)

  override suspend fun assertContainsNoteId(noteId: String) {
    val result = checkIfContains(noteId)

    if (!result.contains) {
      throw AssertionError(
        "Expected to find noteId [$noteId] in raw lucene index, but it was not found. Total documents: [${result.nodes.size}], Found nodes: ${result.nodes}",
      )
    }
  }

  override suspend fun assertDoesNotContainNoteId(noteId: String) {
    val result = checkIfContains(noteId)

    if (result.contains) {
      throw AssertionError(
        "Expected to NOT find noteId [$noteId] in raw lucene index, but it was found. Total documents: [${result.nodes.size}], Found nodes: ${result.nodes}",
      )
    }
  }

  override suspend fun assertSizeOfDocuments(size: Int) {
    val nodes = rawReader.readDocumentsAsObjectNodes(directoryLuceneIndex)

    if (nodes.size != size) {
      throw AssertionError("Expected size of documents to be [$size], but was [${nodes.size}]. Documents: $nodes")
    }
  }

  private suspend fun checkIfContains(noteId: String): Result {
    val nodes = rawReader.readDocumentsAsObjectNodes(directoryLuceneIndex)

    val contains =
      nodes.any({
        it["note_id"].textValue() == noteId
      })

    return Result(
      contains,
      nodes,
    )
  }
}

private data class Result(
  val contains: Boolean,
  val nodes: List<ObjectNode>,
)
