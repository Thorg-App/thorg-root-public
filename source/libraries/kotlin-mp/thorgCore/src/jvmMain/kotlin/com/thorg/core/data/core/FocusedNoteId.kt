package com.thorg.core.data.core

import kotlin.jvm.JvmInline

/**
 * Note id that is in focus.
 *
 * Meaning last note that has received
 * [FOCUS - Visit Event](https://notes.thorg.app/notes/dbbtv5m5mo9uj15npscblqo)
 *  */
@JvmInline
value class FocusedNoteId(
  val value: String,
)
