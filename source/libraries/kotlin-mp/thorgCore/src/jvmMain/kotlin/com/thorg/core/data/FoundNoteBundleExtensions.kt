package com.thorg.core.data

import com.thorg.core.data.impl.TreeBundle
import com.thorg.core.data.impl.TreeBundleImpl
import com.thorg.core.data.response.FoundNoteBundle
import com.thorg.core.index.nameIndex.NoteNameIndex

fun FoundNoteBundle.toTreeBundle(noteNameIndex: NoteNameIndex): TreeBundle = TreeBundleImpl(this.asNotes(), noteNameIndex)
