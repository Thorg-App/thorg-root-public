package com.asgard.core.out.impl

object ANSIColors {
  /** No color applied when default is used. Note any previous
   * styling will remain in effect. */
  const val DEFAULT = "" //
  const val RESET = "\u001B[0m"
  const val BLACK = "\u001B[30m"
  const val RED = "\u001B[31m"
  const val GREEN = "\u001B[32m"
  const val YELLOW = "\u001B[33m"
  const val ORANGE = "\u001B[38;5;208m"
  const val BLUE = "\u001B[34m"
  const val PURPLE = "\u001B[35m"
  const val CYAN = "\u001B[36m"
  const val WHITE = "\u001B[37m"
  const val GRAY = "\u001B[90m"

  /** Consider using [[GRAY]] instead as DIM does not appear to be supported by
   *  IntelliJ terminal output. While GRAY does work. */
  const val DIM = "\u001B[2m" // Dim effect
}
