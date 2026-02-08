package com.thorg.core.markdown.parse.data

/**
 *  [[link-1#header-1]] -> header-1
 *  */
data class Anchor(
  val value: String,
  val type: Type,
) {
  /**
   * Type of anchor reference
   */
  enum class Type {
    /**
     * Regular anchor ref: [[link#anchor-ref]]
     */
    REGULAR,

    /**
     * Block anchor ref: [[link#^block-ref]]
     */
    BLOCK,
  }
}
