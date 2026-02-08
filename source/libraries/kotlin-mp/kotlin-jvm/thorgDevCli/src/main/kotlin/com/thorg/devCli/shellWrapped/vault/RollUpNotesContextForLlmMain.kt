package com.thorg.devCli.shellWrapped.vault

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneralFactory
import com.asgard.core.out.impl.backup.logBackup.LogBackupStdErr
import com.asgard.core.out.sink.core.file.SimpleFileJsonSink
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM.NoteContextFormatter
import com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM.PrerequisiteNotMetException
import com.thorg.devCli.shellWrapped.vault.rollUpNotesContextForLLM.RollUpNotesContextConfig
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

/**
 * Main entry point for LLM Notes Context Rollup CLI tool.
 *
 * Reads all markdown notes from the external vault using ThorgKernel and creates
 * a single LLM-friendly context file with XML-wrapped note content.
 *
 * ## Usage
 * ```
 * thorg_dev.vault.roll_up_notes_context_for_llm.kt
 * ```
 *
 * ## Environment
 * - Requires `THORG_ROOT` environment variable
 *
 * ## Prerequisites
 * - External vault directory must exist: `${THORG_ROOT}/dendron_notes_external/thorg-vault-external/`
 * - External vault must contain .md files
 * - Output file must exist: `${THORG_ROOT}/.tmp/thorg-public-notes-context-for-llm/context/all.md`
 *
 * ## Output
 * - Rolled-up context written to output file
 * - Diagnostic logging to `.tmp/roll_up_notes_context_for_llm.jsonl`
 *
 * ## Exit Codes
 * - 0: Success
 * - 1: Prerequisite not met OR fatal error
 */
fun main(args: Array<String>): Unit =
  runBlocking {
    val outFactory = createOutFactory()
    val out = outFactory.getOutForClass(RollUpNotesContextForLlmMain::class)

    try {
      out.info("starting_roll_up_notes_context_for_llm")

      val config = RollUpNotesContextConfig.configure()

      // Validate prerequisites
      validatePrerequisites(config.externalVaultDir, config.outputFile, out)

      // Create kernel for external workspace
      out.info("creating_kernel", Val(config.externalWorkspaceDir, ValType.DIRECTORY))
      val kernel = createKernel(config.externalWorkspaceDir, outFactory)

      try {
        kernel.waitForInitializationToComplete()
        out.info("kernel_initialized")

        // Get all notes from kernel
        val notes = kernel.notes()
        out.info("notes_loaded", Val(notes.size, ValType.COUNT))

        // Format notes using formatter
        val formatter = NoteContextFormatter()
        val content = formatter.formatAll(notes)

        // Write output
        config.outputFile.writeText(content)
        out.info("output_written", Val(config.outputFile, ValType.FILE))

        // Count non-stub notes for final message
        val nonStubCount = notes.count { !it.isStub }
        out.info("roll_up_complete", Val(nonStubCount, ValType.COUNT))

        kernel.close()
        out.info("kernel_closed")
      } catch (e: Exception) {
        kernel.close()
        throw e
      }

      outFactory.close()
      exitProcessImpl(0)
    } catch (e: PrerequisiteNotMetException) {
      out.error("prerequisite_not_met", Val(e, ValType.THROWABLE_KT))
      outFactory.close()
      System.err.println("Prerequisite not met: ${e.message}")
      e.printStackTrace(System.err)
      exitProcessImpl(1)
    } catch (e: Exception) {
      out.error("fatal_error", Val(e, ValType.THROWABLE_KT))
      outFactory.close()
      System.err.println("Fatal error: ${e.message}")
      e.printStackTrace(System.err)
      exitProcessImpl(1)
    }
  }

/**
 * Validates that all prerequisites are met before processing.
 *
 * @throws PrerequisiteNotMetException if any prerequisite is not met
 */
private suspend fun validatePrerequisites(
  vaultDir: Directory,
  outputFile: File,
  out: Out,
) {
  // Check vault directory exists
  if (!vaultDir.exists()) {
    throw PrerequisiteNotMetException(
      "External vault directory does not exist. Run \${THORG_ROOT}/shell/scripts/publish_external/full_publish.sh first.",
      Val(vaultDir, ValType.DIRECTORY),
    )
  }
  out.info("vault_dir_exists", Val(vaultDir, ValType.DIRECTORY))

  // Check vault contains .md files
  val markdownFiles = vaultDir.listFiles().filter { it.name.endsWith(".md") }
  if (markdownFiles.isEmpty()) {
    throw PrerequisiteNotMetException(
      "External vault directory contains no .md files. Run \${THORG_ROOT}/shell/scripts/publish_external/full_publish.sh first.",
      Val(vaultDir, ValType.DIRECTORY),
    )
  }
  out.info("markdown_files_found", Val(markdownFiles.size, ValType.COUNT))

  // Check output file exists
  if (!outputFile.exists()) {
    throw PrerequisiteNotMetException(
      "Output file does not exist. Run \${THORG_ROOT}/shell/scripts/publish_external/full_publish.sh first.",
      Val(outputFile, ValType.FILE),
    )
  }
  out.info("output_file_exists", Val(outputFile, ValType.FILE))
}

/**
 * Creates ThorgKernel for the external workspace.
 *
 * Uses ThorgKernelTestSetup which is appropriate for CLI tools that need
 * ad-hoc kernel initialization (similar to test setup).
 *
 * Waits for HierarchyIsReady to ensure notes are indexed.
 */
private suspend fun createKernel(
  workspaceDir: Directory,
  outFactory: OutFactory,
): ThorgKernel {
  val thorgTestContext = ThorgTestContext(outFactory = outFactory)
  val directoryWorkspace = DirectoryWorkspace.standard(workspaceDir)

  return ThorgKernelTestSetup.startKernelForWorkspaceDir(
    directory = directoryWorkspace,
    desiredStatesToMeet = listOf(WorkspaceStateMarker.ReadyForNoteCreation),
    thorgTestContext = thorgTestContext,
  )
}

/**
 * Creates OutFactory with file-based JSON logging to .tmp/ directory.
 */
private fun createOutFactory(): OutFactory {
  val logDir = directory("./.tmp")
  if (!logDir.exists()) {
    logDir.mkdirs()
  }

  val logFile = logDir.resolve("roll_up_notes_context_for_llm.jsonl")

  val sink = SimpleFileJsonSink(logFile)

  return OutGeneralFactory(
    sink = sink,
    logLevelProvider = LogLevelProvider.INFO_VERBOSE,
    logBackup = LogBackupStdErr.INSTANCE,
  )
}

private fun exitProcessImpl(exitCode: Int): Nothing {
  System.err.println("Exiting with code [$exitCode]")
  exitProcess(exitCode)
}

class RollUpNotesContextForLlmMain
