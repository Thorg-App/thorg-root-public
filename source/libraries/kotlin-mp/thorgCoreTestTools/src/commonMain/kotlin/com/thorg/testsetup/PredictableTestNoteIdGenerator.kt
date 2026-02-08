package com.thorg.testsetup

import kotlinx.atomicfu.atomic

private val noteIdCounter = atomic(0L)

object PredictableTestNoteIdGenerator {
  fun getNoteId(idFriendlyAdditionalInfo: String? = null): String {
    val builder = StringBuilder()
    builder.append("test_note_id")
    idFriendlyAdditionalInfo?.let {
      builder.append(".")
      builder.append(it)
    }
    builder.append(".")
    builder.append(noteIdCounter.incrementAndGet())
    return builder.toString()
  }
}
