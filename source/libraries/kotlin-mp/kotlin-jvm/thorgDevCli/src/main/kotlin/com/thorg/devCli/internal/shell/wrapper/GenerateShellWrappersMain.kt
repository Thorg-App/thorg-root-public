package com.thorg.devCli.internal.shell.wrapper

/**
 * Main entry point for generating bash wrapper functions for Kotlin Main classes.
 * These wrappers provide a convenient way to execute Kotlin code from the shell.
 */
object GenerateShellWrappersMain {
  /**
   * Main entry point that creates a ShellWrapperGenerator and generates the wrappers.
   *
   * @param args Command line arguments (not used).
   */
  @JvmStatic
  fun main(args: Array<String>) {
    ShellWrapperGenerator().generateWrappers()
  }
}
