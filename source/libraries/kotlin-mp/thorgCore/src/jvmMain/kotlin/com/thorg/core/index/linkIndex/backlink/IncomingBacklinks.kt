package com.thorg.core.index.linkIndex.backlink

import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import kotlin.jvm.JvmInline

@JvmInline
value class IncomingBacklinks(
  val links: Set<ResolvedNoteLink>,
)
