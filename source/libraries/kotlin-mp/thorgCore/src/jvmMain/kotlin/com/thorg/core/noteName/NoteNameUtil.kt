package com.thorg.core.noteName

class NoteNameUtil {
  companion object {
    private val NOTE_NAME_WORD_SEPARATOR = "-"
    private val TITLE_WORD_SEPARATOR = " "

    /** Extracts parent note name, null if note is top level.
     *
     * Eg:
     * - a1.a2.a3 -> a1.a2
     * - a1 -> null
     * */
    fun generateParentNoteName(noteName: String): String? {
      if (!noteName.contains(".")) {
        return null
      }

      return noteName.substringBeforeLast(".")
    }

    /** Extracts last part of note name.
     *
     *  Eg:
     *  - a1.a2.a3 -> a3
     *  - a1 -> a1
     *  */
    fun extractLastPartOfNoteName(noteName: String): String = noteName.substringAfterLast(".")

    fun extractDefaultTitle(noteName: String): String =
      extractLastPartOfNoteName(noteName)
        .split(NOTE_NAME_WORD_SEPARATOR)
        .joinToString(" ") { it ->
          it.replaceFirstChar {
            if (it.isLowerCase()) {
              it.titlecase()
            } else {
              it.toString()
            }
          }
        }

    /** Converts a user-typed search string to a valid note name by trimming and replacing spaces with dashes. */
    fun searchStringToNoteName(searchString: String): String =
      searchString.trim().replace(TITLE_WORD_SEPARATOR, NOTE_NAME_WORD_SEPARATOR)

    fun formatChildName(
      noteNameOriginalCase: String,
      childSuffixName: String,
    ): String {
      require(!childSuffixName.startsWith(".")) {
        "Child name suffix should not start with '.'"
      }
      return "$noteNameOriginalCase.$childSuffixName"
    }
  }
}
