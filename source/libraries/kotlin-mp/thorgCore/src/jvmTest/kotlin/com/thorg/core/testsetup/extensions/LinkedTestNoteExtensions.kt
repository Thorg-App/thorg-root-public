package com.thorg.core.testsetup.extensions

import com.thorg.core.data.core.Note
import com.thorg.test.integsetup.kernelForTest.getByIdOrThrow
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.testsetup.linkIndex.LinkedTestNote

suspend fun LinkedTestNote.awaitKernelAndGetActualNote(kernel: ThorgKernelForTests): Note {
  kernel.awaitZeroOutstandingEventsWithoutDelay()

  return kernel.getByIdOrThrow(this.id)
}
