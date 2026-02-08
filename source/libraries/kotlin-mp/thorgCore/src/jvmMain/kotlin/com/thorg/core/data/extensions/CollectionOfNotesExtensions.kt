package com.thorg.core.data.extensions

import com.asgard.core.file.FilePath
import com.asgard.core.threading.collections.MutableSynchronizedMap
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId

suspend fun Collection<Note>.getTopNotesByMaxUpdateDate(howManyNotesToGet: Int): List<Note> {
  // [Optimization Candidate](thorg://notes/p9ctz0lssyyt3rlrarzli0v)
  //
  // With sort we have O(n log n) complexity.
  // With heap, we can have have O(n log k) complexity.
  // Where:
  //  n - number of Notes
  //  k - number of Notes to return
  //
  // There is no built-in kotlin-mp heap yet, hence just sorting it for now.
  //
  // Why is this a great candidate for optimization later? Because:
  // 1. Will not drastically affect performance (presuming we are in sub 100ms range)
  //    log(50000) ~= 16
  //    log(50)    ~= 6
  //
  // 2. Will cost either the same OR quite likely LESS in the future (if we have a heap implementation).
  //    2b. Additionally, if we have a central heap implementation, it is less likely to have
  //        bugs than a home-grown one.
  //
  // 3. Finally, initially we will only use this in tests and hence no point to optimize this.
  //
  // Sort the list by updatedMillis in descending order and take the top k
  // First collect updatedMillis for each note, then sort (since updatedMillis is suspend)
  val notesWithUpdatedMillis = this.map { note -> note to note.updatedMillis() }
  return notesWithUpdatedMillis.sortedByDescending { it.second }.take(howManyNotesToGet).map { it.first }
}

fun Collection<Note>.names(isOriginalCase: Boolean = true): List<String> =
  if (isOriginalCase) {
    this.map { it.noteNameOriginalCase }
  } else {
    this.map { it.noteNameLowercase }
  }

fun Collection<Note>.filePathsSorted(): List<FilePath> =
  this
    .sortedBy {
      it.filePath.absoluteNormalizedPathStr
    }.map { it.filePath }

/**
 * Checks whether this collection contains a note using file path as
 * a matching criteria. */
fun Collection<Note>.containsByFilePath(note: Note): Boolean = this.any { it.filePath == note.filePath }

fun Collection<Note>.toMutableSynchronizedMap(): MutableSynchronizedMap<NoteId, Note> {
  // Make map out of notes using id as key
  return MutableSynchronizedMap(this.associateBy { it.id })
}

fun Collection<Note>.toMapById(): Map<NoteId, Note> {
  // Make map out of notes using id as key
  return this.associateBy { it.id }
}
