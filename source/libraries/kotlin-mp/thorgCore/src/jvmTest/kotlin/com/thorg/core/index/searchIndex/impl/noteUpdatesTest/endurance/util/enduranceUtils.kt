package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.endurance.util

import com.asgard.core.health.HealthVerifier
import com.asgard.core.health.HealthVerifierThresholds
import com.asgard.core.out.Out
import com.asgard.testTools.health.combinedHealthVerifier
import com.thorg.test.integsetup.FilterNotesStartWith
import com.thorg.test.integsetup.TestNoteProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.testsetup.data.PreCopied

fun ThorgKernelDescribeSpec.getHealthVerifier(healthVerifierThresholds: HealthVerifierThresholds) =
  combinedHealthVerifier(
    healthVerifierThresholds,
    outFactory,
  )

suspend fun ThorgKernelDescribeSpec.preCopyNotesToStagingDir(startWith: FilterNotesStartWith): PreCopied {
  val testNoteProvider = TestNoteProvider.instance()
  val vault = kernel.workspace().getVaults().first()

  // Staging notes that are ready to be copied to final destination.
  val preCopied =
    testNoteProvider.preCopyToStagingThatStartWith(
      startWith,
      vault.directory,
    )
  return preCopied
}

suspend fun ThorgKernelDescribeSpec.preCopyNotesToStagingDir(howManyNotes: Int): PreCopied {
  val testNoteProvider = TestNoteProvider.instance()
  val vault = kernel.workspace().getVaults().first()

  // Staging notes that are ready to be copied to final destination.
  val preCopied =
    testNoteProvider.preCopyToStaging(
      howManyNotes,
      vault.directory,
    )
  return preCopied
}

suspend fun ThorgKernelDescribeSpec.preCopyNotesToStagingDir(intRange: IntRange): PreCopied {
  val testNoteProvider = TestNoteProvider.instance()
  val vault = kernel.workspace().getVaults().first()

  // Staging notes that are ready to be copied to final destination.
  val preCopied =
    testNoteProvider.preCopyToStaging(
      intRange,
      vault.directory,
    )
  return preCopied
}

suspend fun ThorgKernelDescribeSpec.verifyHealth(
  out: Out,
  healthVerifier: HealthVerifier,
) {
  out.infoHighlight("Starting: Health checks.")
  healthVerifier.verify()
  verifyAndClearLogs()
}
