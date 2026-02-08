package com.thorg.devCli.shellWrapped.testSetup

import com.beust.jcommander.JCommander
import com.beust.jcommander.Parameter
import com.beust.jcommander.ParameterException
import com.thorg.test.integsetup.kernelForTest.ThorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import kotlin.system.exitProcess

/**
 * Main function that creates a new Thorg workspace for tests with the specified number of notes.
 * When successful, Prints the absolute path of the created workspace to standard output.
 */
fun main(args: Array<String>): Unit =
  runBlocking {
    // Parse command-line arguments
    val cliArgs = CreateWorkspaceArgsParser.parse(args)

    try {
      // Create the workspace using ThorgKernelForTestsFactory
      val thorgKernelForTests =
        ThorgKernelForTestsFactory.standard().withHowManyNotes(
          howManyNonRootNotes = cliArgs.howManyNonRootNotes,
          // No need to wait for states as we just care about the workspace.
          statesToWaitFor = listOf(),
        )(ThorgTestContext.empty())

      // Extract the workspace path
      val workspacePath = thorgKernelForTests.workspace().directoryWorkspace.path

      thorgKernelForTests.close()

      // Print the workspace path to standard output
      println(workspacePath)
      exitProcess(0)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      System.err.println("Failed to create Thorg workspace for tests: ${e.message}")
      e.printStackTrace(System.err)
      exitProcess(1)
    }
  }

/**
 * Command-line arguments for creating a new Thorg workspace for tests.
 */
internal class CreateWorkspaceArgs {
  @Parameter(
    names = ["--how-many-notes"],
    description = "Number of non root.d notes to create in the test workspace (root.md note will be added on-top of the provider number).",
    required = true,
    order = 1,
  )
  var howManyNonRootNotes: Int = 0
}

/**
 * Parser for command-line arguments.
 */
internal object CreateWorkspaceArgsParser {
  fun parse(args: Array<String>): CreateWorkspaceArgs {
    val parsedArgsInstance = CreateWorkspaceArgs()
    val jCommanderInstance =
      JCommander
        .newBuilder()
        .addObject(parsedArgsInstance)
        .programName("create-new-thorg-workspace-for-tests")
        .build()

    try {
      jCommanderInstance.parse(*args)
    } catch (e: ParameterException) {
      val usageBuilder = StringBuilder()
      System.err.println("Error: ${e.message}")
      System.err.println(usageBuilder.toString())
      exitProcess(1)
    }

    return parsedArgsInstance
  }
}
