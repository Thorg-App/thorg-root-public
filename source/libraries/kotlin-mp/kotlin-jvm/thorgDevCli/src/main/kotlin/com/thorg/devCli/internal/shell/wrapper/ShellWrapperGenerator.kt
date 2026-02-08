package com.thorg.devCli.internal.shell.wrapper

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.file.toJavaFile
import com.asgard.core.file.toJavaPath
import com.asgard.core.util.env
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * Core logic for generating bash wrapper functions for Kotlin Main classes.
 * These wrappers provide a convenient way to execute Kotlin code from the shell.
 */
class ShellWrapperGenerator(
  private val thorgDevCli: FilePath =
    filePath(env("THORG_KOTLIN_JVM_ROOT")).resolveStrictlyPrefixed("thorgDevCli"),
  private val shellWrappedDir: FilePath =
    thorgDevCli.resolveStrictlyPrefixed(
      filePath("src", "main", "kotlin", "com", "thorg", "devCli", "shellWrapped"),
    ),
  private val wrappersOutputFile: FilePath =
    thorgDevCli.resolveStrictlyPrefixed(
      filePath("to_source", "impl", "generated_wrappers.sh"),
    ),
) {
  /**
   * Scans the shellWrapped directory for files ending with 'Main.kt' and generates
   * corresponding bash wrapper functions in the output file.
   *
   * The generated wrapper functions call `_thorg_dev.kotlin_wrapper_run` with the proper
   * Kotlin main class.
   */
  fun generateWrappers() {
    val shellWrappedPath = shellWrappedDir.toJavaPath()
    val wrapperFile = wrappersOutputFile.toFile().toJavaFile()

    // Create parent directories if they don't exist
    wrapperFile.parentFile?.mkdirs()
    wrapperFile.delete()

    // Find all *Main.kt files and generate wrappers
    Files.walk(shellWrappedPath).use { stream ->
      stream
        .filter { it.fileName.toString().endsWith("Main.kt") }
        .forEach { mainFile ->
          val relativePath = shellWrappedPath.relativize(mainFile)
          val functionName = generateFunctionName(relativePath)
          val kotlinClass = generateKotlinClassName(relativePath)

          wrapperFile.appendText(formatWrapperFunction(functionName, kotlinClass))
        }
    }

    // Ensure file ends with a newline
    wrapperFile.appendText("\n")
  }

  /**
   * Formats a bash wrapper function with the given function name and Kotlin class.
   */
  internal fun formatWrapperFunction(
    functionName: String,
    kotlinClass: String,
  ) = """
                          |
                          |# Auto-Generated. 
                          |$functionName() {
                          |  _thorg_dev.kotlin_wrapper_run $kotlinClass "$@"
                          |}
                          |export -f $functionName
                          |
    """.trimMargin()

  /**
   * Generates a bash function name from a Kotlin file path.
   *
   * The function name follows these rules:
   * - Prefixed with "thorg_dev."
   * - Subdirectories are converted to dot-separated segments
   * - PascalCase/camelCase is converted to snake_case
   * - Suffixed with ".kt"
   *
   * @param relativePath The path relative to the shellWrapped directory
   * @return The generated bash function name
   */
  internal fun generateFunctionName(relativePath: Path): String {
    val fileName =
      relativePath.fileName
        .toString()
        .removeSuffix("Main.kt")

    // Convert the filename to snake_case
    val snakeCaseName = fileName.toSnakeCase()

    // Build the full function name
    val parts = mutableListOf("thorg_dev")

    // Add subdirectory parts if they exist
    if (relativePath.parent != null) {
      val subdirParts =
        relativePath.parent
          .toString()
          .replace(File.separator, ".")
          .split(".")
          .map { it.toSnakeCase() }
      parts.addAll(subdirParts)
    }

    // Add the final name part
    parts.add(snakeCaseName)
    parts.add("kt")

    return parts.joinToString(".")
  }

  /**
   * Generates a fully qualified Kotlin class name from a file path.
   *
   * The class name includes:
   * - Base package (com.thorg.devCli.shellWrapped)
   * - Any subdirectories as package segments
   * - The file name with 'Kt' suffix (Kotlin's naming convention for top-level functions)
   *
   * @param relativePath The path relative to the shellWrapped directory
   * @return The fully qualified Kotlin class name
   */
  internal fun generateKotlinClassName(relativePath: Path): String {
    val packagePath = "com.thorg.devCli.shellWrapped"
    val fileName = relativePath.fileName.toString()

    // Build the full class name
    val parts = mutableListOf(packagePath)

    // Add subdirectory parts if they exist
    if (relativePath.parent != null) {
      parts.add(relativePath.parent.toString().replace(File.separator, "."))
    }

    // Add the class name without .kt extension
    parts.add(fileName.removeSuffix(".kt") + "Kt")

    return parts.joinToString(".")
  }

  /**
   * Extension function to convert a string from camelCase or PascalCase to snake_case.
   */
  private fun String.toSnakeCase(): String =
    this
      .replace(Regex("([a-z])([A-Z])"), "$1_$2")
      .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1_$2")
      .lowercase()
}
