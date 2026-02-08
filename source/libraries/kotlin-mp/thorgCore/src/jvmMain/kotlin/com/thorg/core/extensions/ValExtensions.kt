package com.thorg.core.extensions

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.thorg.core.data.core.Note

fun Val.Companion.from(note: Note): Val = Val(note, ValType.NOTE)
