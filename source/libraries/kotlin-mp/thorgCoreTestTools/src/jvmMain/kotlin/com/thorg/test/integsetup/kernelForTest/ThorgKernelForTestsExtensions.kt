package com.thorg.test.integsetup.kernelForTest

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests

suspend fun ThorgKernelForTests.getByIdOrThrow(id: NoteId): Note = this.workspace().noteIdIndex.getByIdOrThrow(id)

suspend fun ThorgKernelForTests.getByIdOrNull(id: NoteId): Note? = this.workspace().noteIdIndex.getById(id)
