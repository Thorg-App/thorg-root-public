package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.file.FilePath
import com.thorg.core.data.core.IsVaultChecker
import com.thorg.core.index.fileChangeProcessor.data.StagedResult

/** Responsible for deciding if we are going to be processing the event of hte file. */
class ProcessingDecider(
  private val isVaultChecker: IsVaultChecker,
) {
  suspend fun splitByWhetherWeWillProcessOrNot(result: StagedResult): StagedResult.SplitResult {
    val (toProcessIndex, toIgnoreIndex) =
      result.toIndex.partition { shouldProcess(it.filePath) }

    // De-index events should always be processed, regardless of vault status.
    // This handles cases like vault deregistration where the vault is removed
    // before de-index events are processed.
    val toProcessDeindex = result.toDeindex

    return StagedResult.SplitResult(
      toProcess =
        StagedResult(
          toDeindex = toProcessDeindex,
          toIndex = toProcessIndex,
        ),
      toIgnoreDueToBeingOutOfVault =
        StagedResult(
          toDeindex = emptyList(),
          toIndex = toIgnoreIndex,
        ),
    )
  }

  private suspend fun shouldProcess(filePath: FilePath): Boolean =
    isVaultChecker.isValidVault(filePath.parent()) &&
      // This is added mainly against .thorg directory being processed.
      ifExistsMustBeAFile(filePath)

  /**
   * This is added mainly against .thorg directory in vault being picked
   * up for processing.
   * */
  private fun ifExistsMustBeAFile(filePath: FilePath): Boolean {
    val file = filePath.toFile()

    // Account for the deleted cases
    if (!file.exists()) {
      return true
    }

    // If the file exists, it must be a file, not a directory.
    return file.isFile
  }
}
