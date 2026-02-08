package com.asgard.core.out.sink.core.console.util

import com.asgard.core.data.value.HighlightTrait
import com.asgard.core.data.value.Val
import com.asgard.core.out.LogLevel
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.out.impl.ANSIColors

object StandardOutUtils {
  fun format(outDataLine: OutDataLine): String {
    val line = "[${outDataLine.logLevel}] ${outDataLine.message} ${formatValues(outDataLine.values)}"

    if (outDataLine.logLevel == LogLevel.INFO_HIGHLIGHT) {
      return colorBlue(line)
    } else {
      return line
    }
  }

  fun formatValues(values: List<Val>): String {
    if (values.isEmpty()) {
      return ""
    } else {
      return "[" +
        values.map {
          if (HighlightTrait.HIGHLIGHTED == it.highlightedTrait) {
            // surround with color
            colorGreen(it.toString())
          } else {
            it.toString()
          }
        } + "]"
    }
  }

  private fun colorGreen(str: String): String = "${ANSIColors.GREEN}$str${ANSIColors.RESET}"

  private fun colorBlue(str: String): String = "${ANSIColors.BLUE}$str${ANSIColors.RESET}"
}
