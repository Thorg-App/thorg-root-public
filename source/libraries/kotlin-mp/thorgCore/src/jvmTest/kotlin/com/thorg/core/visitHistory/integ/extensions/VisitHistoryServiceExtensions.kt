package com.thorg.core.visitHistory.integ.extensions

import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.visitHistory.VisitHistoryService
import com.thorg.core.visitHistory.VisitationHistoryConfig
import com.thorg.core.visitHistory.data.VisitPair
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

suspend fun ThorgKernelForTests.getPairsForNoteForCurrentUser(noteId: String): List<VisitPair> {
  val bundle = this.visitHistoryService.getAllVisitEventsForUser(this.workspace().getVaults())

  val pairsForNote = bundle.pairsForNote[noteId] ?: emptyList()

  return pairsForNote
}

/**
 * Get the current auto-unfocus TTL value for tests.
 *
 * [Auto Unfocus](thorg://notes/mxo8g632keryd5uutlxr87b)
 * */
fun ThorgKernel.getAutoUnfocusTtl(): Long {
  val config = getVisitationHistoryConfig(this.visitHistoryService) as VisitationHistoryConfigImpl

  return config.autoUnfocusTtlMillis
}

private fun getVisitationHistoryConfig(visitHistoryService: VisitHistoryService): VisitationHistoryConfig = visitHistoryService.getConfig()
