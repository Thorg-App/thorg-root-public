package com.asgard.core.platform

/** OS that mainly is concerned with how file paths are handled as that is
 * our biggest difference on desktop. */

enum class SimplifiedOS(
  val fileSeparator: Char,
) {
  Unixy('/'),
  Windows('\\'),
  ;

  companion object {
    val CURRENT: SimplifiedOS by lazy { getSimplifiedOS() }

    fun get(): SimplifiedOS = CURRENT
  }
}

expect fun getSimplifiedOS(): SimplifiedOS
