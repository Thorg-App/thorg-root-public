package com.thorg.core.data

import com.thorg.core.data.core.Note

/**
 * Abstraction to encompass 1 or more notes that have the same lower-cased
 * note name. Most likely to have multiple notes under the same name when
 * we have multiple vaults.
 *
 * Coming up the name chat (and some description of primary use case):
 * https://chat.openai.com/share/4bfa12b7-0726-4db5-a387-6521640c7a0d
 *
 * Filtered: refers to usage of this composite in places like note bundles that represent
 * search results. Only some of the notes are included in the search results and likely
 * some of the children of the notes have been filtered out. */
interface NoteCompositeByNameFiltered {
  val id: String

  /** Will return a single title using one of the notes, titles.
   *
   *  When there are multiple notes in the composite:
   *  For now the initial default implementation will be returning the longest
   *  title, however, the implementation can change, so don't depend on longest
   *  title to be returned.*/
  suspend fun title(): String

  val notes: List<Note>

  /** Children that are also composited by noteNameLowercase. */
  val children: List<NoteCompositeByNameFiltered>

  /** If it's a top most note the filtered parent will be null. */
  val parent: NoteCompositeByNameFiltered?

  val noteNameLowercase: String
    get() = notes.first().noteNameLowercase

  /** Empty composite could have children that are non-empty. */
  val isEmpty: Boolean get() = notes.isEmpty()

  /**
   * Returns the updated millis, when multiple notes, returns the latest
   * updated millis. */
  suspend fun updatedMillis(): Long
}
