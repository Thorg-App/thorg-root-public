package com.thorg.core.util

// TODO: move under constants.
class NoteAttributeConstants {
  companion object {
    /** Per [Note Id Generation](thorg://notes/3iwjiwvoh3znmgdaso7z317) bumped to 25
     *  with aim of outperforming GUID in chances of collision. */
    const val NOTE_ID_LENGTH = 25

    /**
     * Per [Note Id Generation](thorg://notes/3iwjiwvoh3znmgdaso7z317) we should keep
     * IDs to lowercase. */
    val NOTE_ID_CHARS = ('a'..'z') + ('0'..'9')
  }
}
