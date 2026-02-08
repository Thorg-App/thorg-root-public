package com.thorg.core.index.searchIndex.impl

class WildcardMassager {
  companion object {
    /** [Secondary Query](thorg://notes/89ipihnou0xz1dwmz38s7js) */
    fun massageForSecondarySearchQuery(values: List<String>): List<String> = values.map { massageAddingWildcardsAndLowercasing(it) }

    fun massageLookupString(str: String): String = massageAddingWildcardsAndLowercasing(str)

    private fun massageAddingWildcardsAndLowercasing(str: String): String =
      massageWildcardStart(
        massageWildcardEnd(str),
      ).lowercase()

    private fun massageWildcardStart(string: String): String =
      if (string.startsWith("*")) {
        string
      } else if (string.startsWith("^")) {
        // Lucene doesn't support ^, but it will expect the match start
        // at the first character, so we can just remove it, to expect behavior like ^xxx
        string.replaceFirst("^", "")
      } else {
        // Lucene expects the match to start at the first character, so we can
        // just add * to the beginning to get grep like matching
        "*$string"
      }

    private fun massageWildcardEnd(string: String): String =
      if (string.endsWith("*")) {
        string
      } else if (string.endsWith("$")) {
        // Lucene doesn't support $, but it will expect the match end at
        // the last character, so we can just remove it, to expect behavior like xxx$
        string.replaceRange(string.length - 1, string.length, "")
      } else {
        // Lucene expects the match to end at the last character, so we can
        // just add .* to the end to get grep like matching
        "$string*"
      }
  }
}
