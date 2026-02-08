package com.thorg.thorg.serverInterface.data.value

import kotlinx.serialization.Serializable

/**
 * Max size for [NoteNameTruncator](thorg://notes/216vfxnxp73kqsiyi273qie) to use.*/
@Serializable
@JvmInline
value class NameTruncationSize(
  val maxSize: Int,
)
