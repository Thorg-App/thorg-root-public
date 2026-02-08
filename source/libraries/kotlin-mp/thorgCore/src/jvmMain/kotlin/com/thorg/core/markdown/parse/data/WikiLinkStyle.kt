package com.thorg.core.markdown.parse.data

import com.asgard.core.annotation.AnchorPoint

/**
 * Wiki link style as of now to account for alias first or link first.
 *
 * [WikiLinkStyle](thorg://notes/5k6oyfryaouyzhv530eu6vz)
 * */
@AnchorPoint("anchor_point.eHYRILtcFMnAnCW1PrN8M1o9")
enum class WikiLinkStyle(
  val isLinkFirst: Boolean,
) {
  /** [[alias|link]] */
  ALIAS_FIRST_DENDRON(false),

  /** [[link|alias]] */
  LINK_FIRST_OBSIDIAN(true),
}
