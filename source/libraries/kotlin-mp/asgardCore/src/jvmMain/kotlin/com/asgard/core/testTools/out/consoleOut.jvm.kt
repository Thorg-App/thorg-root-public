package com.asgard.core.testTools.out

/** To be used during running tests to allow us to print things to console in color. */
actual fun consoleOut(): ConsoleOut = ConsoleOutJVM()

class ConsoleOutJVM : ConsoleOut {
  /**
   * Prints a colored message to the console.
   * @param message The text message to be printed.
   * @param color The color in which the message should be printed.
   */
  override fun printlnColored(
    message: String,
    color: ConsoleColor,
  ) {
    val ansiCode =
      when (color) {
        ConsoleColor.RED -> "\u001B[31m"
        ConsoleColor.GREEN -> "\u001B[32m"
        ConsoleColor.YELLOW -> "\u001B[33m"
        ConsoleColor.BLUE -> "\u001B[34m"
        ConsoleColor.DARK_ORANGE -> "\u001B[38;5;208m" // Dark orange
      }

    println("$ansiCode$message\u001B[0m")
  }

  override fun printStackTrace(exception: Exception) {
    val out = consoleOut()
    var exc = exception

    while (true) {
      out.printlnColored("Exception Class: " + exc.javaClass.name, ConsoleColor.RED)
      out.printlnColored(formatMessage(exc), ConsoleColor.RED)
      println("Exception Stack Trace:")
      exc.stackTrace.forEach {
        out.printlnColored("  at $it", ConsoleColor.DARK_ORANGE)
      }

      if (exc.cause == null) {
        break
      }

      consoleOut().printlnColored("Caused by:", ConsoleColor.RED)
      exc = exc.cause as Exception
    }
  }

  private fun formatMessage(exc: Exception): String {
    val message = exc.message
    return if (message != null) {
      "Exception Message: $message"
    } else {
      "Exception Message: no-message"
    }
  }
}
