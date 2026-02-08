package com.thorg.testsetup.extensions

import com.asgard.test.mock.Mocker
import com.thorg.core.index.nameIndex.NoteNameIndex

fun NoteNameIndex.Companion.mock(relaxed: Boolean): NoteNameIndex = Mocker.mock(relaxed = relaxed)
