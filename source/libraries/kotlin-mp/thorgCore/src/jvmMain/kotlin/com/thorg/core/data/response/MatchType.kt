package com.thorg.core.data.response

import kotlinx.serialization.Serializable

/** [matchType](thorg://notes/21p33doiwyeefy3sg1ex4yh) */
@Serializable
enum class MatchType {
  /** Matched via exact keyword search  */
  SEARCH_KEYWORD,

  /** Matched via wildcard search */
  SEARCH_WILDCARD,

  LOOKUP_WILDCARD,

  RECENTLY_USED,
}
