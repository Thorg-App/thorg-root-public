package com.thorg.core.markdown.parse.impl.flexmark.extensions

import com.vladsch.flexmark.util.sequence.BasedSequence

fun BasedSequence.toNonEmptyStringOrNull(): String? =
  if (this.isNotEmpty) {
    this.toString()
  } else {
    null
  }

fun BasedSequence.containsNewLine(): Boolean = this.contains('\n')
