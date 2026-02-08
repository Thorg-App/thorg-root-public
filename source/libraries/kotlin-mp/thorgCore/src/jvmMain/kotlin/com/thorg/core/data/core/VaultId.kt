package com.thorg.core.data.core

import kotlin.jvm.JvmInline

/** [vault Id](thorg://notes/d0hjf6wbbrfeiriivbahumm) */
@JvmInline
value class VaultId(
  val id: String,
) {
  override fun toString(): String = id
}
