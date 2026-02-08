package com.thorg.core.index.searchIndex

import com.thorg.core.data.environment.directories.DirectoryLuceneIndex

/**
 * Reader for efficiently retrieving all note IDs with their OS modification timestamps
 * from the Lucene index.
 *
 * Uses TermsEnum approach for optimal performance (~4x faster than document iteration).
 */
interface FullIndexNoteOsUpdatedReader {
  /**
   * Reads all note IDs with their OS modification timestamps from the index.
   *
   * @param indexDir The Lucene index directory
   * @return List of all notes with their OS modification timestamps.
   *         Returns empty list if index does not exist.
   */
  fun readAll(indexDir: DirectoryLuceneIndex): List<NoteIdWithOsUpdated>
}
