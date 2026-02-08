package com.thorg.core.markdown.parse.data

/**
 * Represents a note link that is parsed but not resolved yet.
 *
 * At this point we know what type of link it is, examples:
 * - [[note-1]]: wiki link pointing to a 'note-1'
 * - ![[note-2]]: transcluded wiki link pointing to a 'note-2'
 *
 * However, we don't have a reference to note-1/note-2, we don't even know
 * if note-1/note-2 exist.
 *
 * ### Parsing Phase
 * - [Markdown Parsing Phase](thorg://notes/aqgckwwkkbsrmax4kl4os49)
 *
 * ### Note
 * For now we are NOT accounting for obsidian style images within wiki style
 * embeds. See [Image](thorg://notes/xgekrlklbo0qlar03sp0fnv)
 * */
class ParsedNoteLink(
  val type: Type,
  val pointsToAnchorlessLowercase: PointsToAnchorlessLowercase,
  val alias: String?,
  val location: Location,
  val anchor: Anchor? = null,
) {
  /**
   * [[vault-1/path/some-note#anchor]] -> vault-1
   * [[dendron://vault-1/note.name]] -> vault-1
   * [[link-1#header-1]] -> null */
  val vaultNameLowercase: String? = pointsToAnchorlessLowercase.vaultName()

  /** True when the link does NOT have a vault name.
   *
   * Link is NOT [Fully Qualified](thorg://notes/bciwunu0tizpfjz7y661o1l)
   *
   * Example: [[note-1]]
   * */
  fun isVaultLess(): Boolean = vaultNameLowercase == null

  override fun toString(): String = "ParsedNoteLink(pointsTo=$pointsToAnchorlessLowercase, type=$type, location=$location, alias=$alias)"

  /**
   * [[vault-1/path/some-note#anchor]] -> path/some-note
   * [[dendron://vault-1/note.name]] -> note.name
   * [[link-1#header-1]] -> link-1 */
  val noteNameLowercase: String = pointsToAnchorlessLowercase.noteName()

  enum class Type(
    val prefix: String,
    val suffix: String,
    val isEmbed: Boolean,
  ) {
    /** Regular wiki link type [[]] */
    WIKI(
      prefix = "[[",
      suffix = "]]",
      isEmbed = false,
    ),

    /** Embed type of link like ![[]] */
    EMBED(
      prefix = "![[",
      suffix = "]]",
      isEmbed = true,
    ),

    /** Embed type of link like c![[]] */
    EMBED_CHILDREN(
      prefix = "c![[",
      suffix = "]]",
      isEmbed = true,
    ),

    /** Embed type of link like d![[]] */
    EMBED_DESCENDENTS(
      prefix = "d![[",
      suffix = "]]",
      isEmbed = true,
    ),

    /** Wiki tag #tag */
    TAG(
      prefix = "#",
      suffix = "",
      isEmbed = false,
    ),
  }
}
