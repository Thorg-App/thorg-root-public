package com.asgard.core.out.impl.console.impl

import com.asgard.core.out.impl.ANSIColors

class ConsoleOutputUtil {
  companion object Companion {
    fun print(
      message: String,
      color: Color? = null,
    ) {
      kotlin.io.print(ColorizeUtil.colorize(color, message))
    }

    fun println(
      message: String,
      color: Color? = null,
    ) {
      kotlin.io.println(ColorizeUtil.colorize(color, message))
    }
  }
}

object ColorizeUtil {
  fun colorize(
    color: Color?,
    message: String,
  ): String {
    val builder = StringBuilder()

    if (color != null) {
      builder.append(color.ansiColor)
    }

    builder.append(message)

    if (color != null) {
      builder.append(ANSIColors.RESET)
    }

    return builder.toString()
  }
}
