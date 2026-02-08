package com.thorg.core.data.context.data

/**
 * Context for note, starting out will be a list of files, typically source code files
 * relevant to the note.
 *
 * Starting out the context files will be in the frontmatter of note under 'context' field.
 **/
data class Context(
  val type: Type,
  val items: List<ContextItem>,
) {
  fun isEmpty(): Boolean = items.isEmpty()

  enum class Type {
    SELF_ONLY,
  }

  companion object {
    val EMPTY: Context =
      Context(
        type = Type.SELF_ONLY,
        items = emptyList(),
      )
  }
}
