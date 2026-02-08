package com.benchmark.argumentParsing

import com.asgard.core.out.impl.console.impl.Color
import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.beust.jcommander.JCommander
import com.beust.jcommander.Parameter

// --- Data Structures ---
data class ManualArgs(
  var arg1: String? = null,
  var arg2: String? = null,
  var arg3: String? = null,
  var arg4: String? = null,
)

class JCommanderArgs {
  @Parameter(names = ["--arg1"], description = "Argument 1")
  var arg1: String? = null

  @Parameter(names = ["--arg2"], description = "Argument 2")
  var arg2: String? = null

  @Parameter(names = ["--arg3"], description = "Argument 3")
  var arg3: String? = null

  @Parameter(names = ["--arg4"], description = "Argument 4")
  var arg4: String? = null
}

// --- Parsers ---
object ManualParser {
  fun parse(inputArgs: Array<String>): ManualArgs {
    val result = ManualArgs()
    var i = 0
    while (i < inputArgs.size) {
      when (inputArgs[i]) {
        "--arg1" -> {
          if (i + 1 < inputArgs.size) {
            result.arg1 = inputArgs[i + 1]
            i++ // Consume value
          }
        }

        "--arg2" -> {
          if (i + 1 < inputArgs.size) {
            result.arg2 = inputArgs[i + 1]
            i++ // Consume value
          }
        }

        "--arg3" -> {
          if (i + 1 < inputArgs.size) {
            result.arg3 = inputArgs[i + 1]
            i++ // Consume value
          }
        }

        "--arg4" -> {
          if (i + 1 < inputArgs.size) {
            result.arg4 = inputArgs[i + 1]
            i++ // Consume value
          }
        }
      }
      i++ // Consume flag or unrecognized arg
    }
    return result
  }
}

// --- Benchmark Constants ---
val SAMPLE_ARGS: Array<String> =
  arrayOf(
    "--arg1",
    "valueOne",
    "--arg2",
    "valueTwo",
    "--arg3",
    "valueThree",
    "--arg4",
    "valueFour",
  )

const val ITERATIONS = 200_000
const val WARMUP_ITERATIONS = 20_000

// --- Main Benchmark Execution ---
suspend fun main() {
  println("Starting Argument Parsing Benchmark...")
  println("Input arguments: ${SAMPLE_ARGS.joinToString(" ")}")
  println("Iterations: $ITERATIONS, Warmup Iterations: $WARMUP_ITERATIONS")
  println("----------------------------------------------------")

  // --- Benchmark Manual Parsing ---
  val manualResult =
    BenchMarkerJVM.benchMark(
      iterations = ITERATIONS,
      warmupIterations = WARMUP_ITERATIONS,
      description = "Manual Loop Parsing (4 args)",
    ) {
      val parsed = ManualParser.parse(SAMPLE_ARGS)
      // Ensure 'parsed' is used to prevent dead code elimination by JIT
      if (parsed.arg1?.hashCode() == System.nanoTime().toInt()) {
        println("This should not happen - DCE prevention")
      }
    }
  manualResult.printFormattedTable(Color.GREEN) // Using a color for distinction
  println("----------------------------------------------------")

  // --- Benchmark JCommander Parsing ---
  val jCommanderResult =
    BenchMarkerJVM.benchMark(
      iterations = ITERATIONS,
      warmupIterations = WARMUP_ITERATIONS,
      description = "JCommander Parsing (4 args)",
    ) {
      val jcArgs = JCommanderArgs()
      JCommander
        .newBuilder()
        .addObject(jcArgs)
        .build()
        .parse(*SAMPLE_ARGS)
      // Ensure 'jcArgs' is used
      if (jcArgs.arg1?.hashCode() == System.nanoTime().toInt()) {
        println("This should not happen - DCE prevention")
      }
    }
  jCommanderResult.printFormattedTable(Color.CYAN) // Using a color for distinction
  println("----------------------------------------------------")
  println("Benchmark Complete.")
}
