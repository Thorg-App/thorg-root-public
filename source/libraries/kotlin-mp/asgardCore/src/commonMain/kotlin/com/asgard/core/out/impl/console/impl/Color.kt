package com.asgard.core.out.impl.console.impl

import com.asgard.core.out.impl.ANSIColors

enum class Color(
  val ansiColor: String,
) {
  BLACK(ANSIColors.BLACK),
  RED(ANSIColors.RED),
  GREEN(ANSIColors.GREEN),
  YELLOW(ANSIColors.YELLOW),
  BLUE(ANSIColors.BLUE),
  PURPLE(ANSIColors.PURPLE),
  CYAN(ANSIColors.CYAN),
  WHITE(ANSIColors.WHITE),
  DEFAULT(ANSIColors.DEFAULT),
  DIM(ANSIColors.DIM),
}
