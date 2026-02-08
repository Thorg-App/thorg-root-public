package com.thorg.core.testutil.extensions

import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import com.thorg.testsetup.linkIndex.LinkedTestNote

suspend fun List<LinkedTestNote>.notifyKernelAsFilesModifiedToKernel(kernel: ThorgKernelForTests) {
  kernel.fileChangesEventEmitter.emitFilesModified(
    this.map { it.file.path },
  )
}
