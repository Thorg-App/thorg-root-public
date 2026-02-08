package com.thorg.core.util

/**
 * See Dendron documentation on note ID format:
 * https://wiki.dendron.so/notes/ffec2853-c0e0-4165-a368-339db12c8e4b/#id
 */
interface NoteIdGenerator {
  fun generateUniqueNoteId(
    length: Int = NoteAttributeConstants.NOTE_ID_LENGTH,
    allowedChars: List<Char> = NoteAttributeConstants.NOTE_ID_CHARS,
  ): String
}
