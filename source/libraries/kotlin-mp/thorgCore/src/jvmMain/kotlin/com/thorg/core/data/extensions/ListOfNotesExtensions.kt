package com.thorg.core.data.extensions

import com.thorg.core.data.core.Note

fun List<Note>.filterByIncludeStubs(includeStubs: Boolean): List<Note> {
  if (includeStubs) {
    return this
  }

  return this.filter { !it.isStub }
}
