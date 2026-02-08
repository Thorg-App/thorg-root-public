package com.thorg.devCli.shellWrapped.vault

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.out.LogLevelProvider
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.out.impl.OutGeneralFactory
import com.asgard.core.out.impl.backup.logBackup.LogBackupStdErr
import com.asgard.core.out.sink.core.file.SimpleFileJsonSink
import com.asgard.core.util.envDirectory
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.ExternalNoteValidator
import com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.FileSystemCopier
import com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.PrepareExternalHierarchyForPublishConfig
import com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.SmartNoteDiscoverer
import com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.ValidationReport
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

/**
 * Main entry point for PrepareExternalHierarchyForPublish CLI tool.
 *
 * Filters and copies notes from source vault to destination vault, then validates
 * the copied notes for broken links, forbidden words, empty notes, and stubs.
 *
 * ## Usage
 * ```
 * thorg_dev.vault.prepare_external_hierarchy_for_publish.kt [--by-pass-validation]
 * ```
 *
 * ## Flags
 * - `--by-pass-validation`: Return exit code 0 even if validation errors exist
 *
 * ## Environment
 * - Requires `THORG_ROOT` environment variable
 *
 * ## Output
 * - JSON validation report to STDOUT
 * - Diagnostic logging to `.tmp/prepare_external_hierarchy.jsonl`
 *
 * ## Exit Codes
 * - 0: Success (all validations passed OR --by-pass-validation flag used)
 * - 1: Validation failures (and no --by-pass-validation flag) OR fatal error
 */
fun main(args: Array<String>): Unit =
  runBlocking {
    val config = PrepareExternalHierarchyForPublishConfig.parse(args)

    val outFactory = createOutFactory()
    val out = outFactory.getOutForClass(com.thorg.devCli.shellWrapped.vault.PrepareExternalHierarchyForPublishMain::class)

    try {
      out.info("starting_prepare_external_hierarchy", Val(config.force, ValType.BOOLEAN))

      copyReplacingContentInExternalVault(outFactory, config, out)

      // 3. Create single kernel on destination workspace for validation
      out.info("creating_validation_kernel")
      val kernel = createValidationKernel(config.destWorkspaceDir, outFactory)

      try {
        kernel.waitForInitializationToComplete()
        out.info("kernel_initialized")
      } catch (e: Exception) {
        out.error("kernel_initialization_failed", Val(e, ValType.THROWABLE_KT))
        // Not necessarily user-caused - could be system error (memory, corruption, etc.)
        throw AsgardBaseException("Failed to initialize validation kernel", e)
      }

      // 4. Validate copied notes
      val validator =
        ExternalNoteValidator(
          kernel = kernel,
          forbiddenWords = config.forbiddenWords,
          exemptDocNoteIds = config.exemptDocNoteIds,
          urlScanFileExtensions = config.urlScanFileExtensions,
          outFactory = outFactory,
        )
      val report = validator.validateAll()

      copyExternalAssets(config)

      // 5. Cleanup
      kernel.close()
      out.info("kernel_closed")

      outFactory.close()

      // 6. Output JSON report to STDOUT
      // IMPORTANT: println is intentional here - STDOUT is the explicit contract
      // for CLI tool output (not logging). All diagnostic output goes to
      // file-based structured logging in .tmp/prepare_external_hierarchy.jsonl
      println(report.toJson())

      // 7. Determine exit code
      val exitCode =
        if (config.force) {
          out.info("force_mode_exit_success")
          0 // Success despite validation errors
        } else if (report.hasErrors) {
          out.info("validation_errors_exit_failure", Val(report.issues.size, ValType.COUNT))
          1 // Validation errors
        } else {
          out.info("validation_success_exit_success")
          0 // No errors
        }

      exitProcessImpl(exitCode)
    } catch (e: Exception) {
      out.error("fatal_error", Val(e, ValType.THROWABLE_KT))

      // Still output JSON to STDOUT (empty report on fatal error)
      println(ValidationReport.empty().toJson())

      outFactory.close()
      exitProcessImpl(1)
    }
  }

/**
 * Derives workspace directory from vault directory.
 *
 * Workspace structure:
 * - workspace/
 *   - thorg-vault/ (vault directory)
 *   - .thorg/ (workspace metadata)
 *
 * @param vaultDir Vault directory
 * @return Workspace directory (parent of vault)
 * @throws IllegalArgumentException if vault has no parent directory
 */
private fun deriveWorkspaceDir(vaultDir: Directory): Directory {
  val parentPath =
    vaultDir.path.parent()
      ?: throw IllegalArgumentException(
        "Vault directory has no parent (cannot derive workspace): ${vaultDir.path}",
      )

  return directory(parentPath.absoluteNormalizedPathStr)
}

private suspend fun copyReplacingContentInExternalVault(
  outFactory: OutFactory,
  config: PrepareExternalHierarchyForPublishConfig,
  out: Out,
) {
  // 1. Prepare destination directory
  val copier = FileSystemCopier(outFactory)
  copier.prepareDestination(config.destVaultDir)

  // 2. Discover notes to copy using source kernel
  val sourceWorkspaceDir = deriveWorkspaceDir(config.sourceVaultDir)

  val discoverer =
    SmartNoteDiscoverer(
      sourceWorkspaceDir = sourceWorkspaceDir,
      sourceVaultDir = config.sourceVaultDir,
      allowedExactMatches = config.allowedExactMatches,
      allowedHierarchyPrefixes = config.allowedHierarchyPrefixes,
      outFactory = outFactory,
    )

  val discoveredNoteNames = discoverer.discoverNotesToCopy()
  out.info("discovery_complete", Val(discoveredNoteNames.size, ValType.COUNT))

  // 3. Copy discovered notes using filesystem copier
  // Strategy: Use discovered names as exact matches, empty hierarchy prefixes
  val copiedCount =
    copier.copyFilteredNotes(
      sourceVaultDir = config.sourceVaultDir,
      destVaultDir = config.destVaultDir,
      allowedExactMatches = discoveredNoteNames, // Use discovered names as exact matches
      allowedHierarchyPrefixes = emptyList(), // No hierarchy matching needed
    )
  out.info("notes_copied", Val(copiedCount, ValType.COUNT))

  // 4. Copy additional files (e.g., root.schema.yml)
  val additionalFilesCopiedCount =
    copier.copyAdditionalFiles(
      sourceVaultDir = config.sourceVaultDir,
      destVaultDir = config.destVaultDir,
      fileNames = config.additionalFilesToAddFullFileNames,
    )
  out.info("additional_files_copied", Val(additionalFilesCopiedCount, ValType.COUNT))
}

private fun exitProcessImpl(exitCode: Int): Nothing {
  System.err.println("Exiting with code [$exitCode] logFile=[${getLogFile()}]")

  exitProcess(exitCode)
}

/**
 * Creates OutFactory with file-based JSON logging to .tmp/ directory.
 *
 * All diagnostic output goes to structured log file, keeping STDOUT clean
 * for JSON report output only.
 */
private fun createOutFactory(): OutFactory {
  val logFile = getLogFile()

  val sink = SimpleFileJsonSink(logFile)

  return OutGeneralFactory(
    sink = sink,
    logLevelProvider = LogLevelProvider.INFO_VERBOSE,
    logBackup = LogBackupStdErr.INSTANCE,
  )
}

private fun getLogFile(): File {
  val logDir = directory("./.tmp")
  if (!logDir.exists()) {
    logDir.mkdirs()
  }

  val logFile = logDir.resolve("prepare_external_hierarchy.jsonl")
  return logFile
}

/**
 * Copy for [${THORG_VAULT}/assets-submodule/for_external](thorg://notes/251ne6mouddxctdh5fcdb8a) */
@AnchorPoint("anchor_point.qT9g4td2GitFMNBcRzaMdeEN.E")
fun copyExternalAssets(config: PrepareExternalHierarchyForPublishConfig) {
  // These are the assets that we want to copy
  // See [${THORG_VAULT}/assets-submodule/for_external](thorg://notes/251ne6mouddxctdh5fcdb8a)
  val sourceDir =
    config.sourceVaultDir
      .resolveDirectory("assets")
      .resolveDirectory("submodule")
      .resolveDirectory("for_external")

  val destDir =
    envDirectory("THORG_ROOT")
      .resolveDirectory("dendron_notes_external")
      .resolveDirectory("thorg-vault-external")
      .resolveDirectory("assets")
      .resolveDirectory("submodule")
      .resolveDirectory("for_external")

  // Recrease clean directory
  destDir.deleteRecursively()

  sourceDir.copyRecursivelyTo(destDir)
}

/**
 * Creates ThorgKernel for validation on destination workspace.
 *
 * Uses ThorgKernelTestSetup which is appropriate for CLI tools that need
 * ad-hoc kernel initialization (similar to test setup).
 *
 * Waits for SearchIsReady to ensure hierarchy, links, and search are all initialized.
 */
private suspend fun createValidationKernel(
  workspaceDir: Directory,
  outFactory: OutFactory,
): ThorgKernel {
  val thorgTestContext = ThorgTestContext(outFactory = outFactory)
  val directoryWorkspace = DirectoryWorkspace.standard(workspaceDir)

  return ThorgKernelTestSetup.startKernelForWorkspaceDir(
    directory = directoryWorkspace,
    desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
    thorgTestContext = thorgTestContext,
  )
}

class PrepareExternalHierarchyForPublishMain
