package com.benchmark.lucene.reading

/**
 * Represents metadata for a note as stored in the Lucene index.
 *
 * Used for comparing approaches to reading note metadata from the index
 * without having to read the full note content.
 *
 * @property noteId The unique identifier for the note (dendron ID)
 * @property updatedMillis The note's updated timestamp in milliseconds (from note frontmatter).
 *                         Note: For future optimization, this would be OS-level file modification time.
 */
data class IndexedNoteMetadata(
  val noteId: String,
  val updatedMillis: Long,
)
