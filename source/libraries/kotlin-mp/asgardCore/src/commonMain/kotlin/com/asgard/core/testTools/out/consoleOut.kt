package com.asgard.core.testTools.out

enum class ConsoleColor {
  RED,
  GREEN,
  YELLOW,
  BLUE,
  DARK_ORANGE,
}

interface ConsoleOut {
  fun printlnColored(
    message: String,
    color: ConsoleColor,
  )

  /** Prints out entire stack trace without truncating the stack trace of causes like
   *  e.printStackTrace or Throwables.getStackTraceAsString does. */
  fun printStackTrace(exception: Exception)
}

/** To be used during running tests to allow us to print things to console in color. */
expect fun consoleOut(): ConsoleOut

fun printlnGreen(message: String) {
  consoleOut().printlnColored(message, ConsoleColor.GREEN)
}
