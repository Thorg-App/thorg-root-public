package com.thorg.core.data

import com.thorg.core.data.context.ContextResolver
import com.thorg.core.data.core.vault.VaultIdProvider
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.linkIndex.LinkIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.kernel.lifecycle.init.Initializer
import com.thorg.core.markdown.resolve.MarkdownResolutionProcessor

/**
 * This class exists due to a bit convoluted initialization code, which requires
 * getting some classes through [Workspace] to [Initializer].
 *
 * As we continue refactoring, hopefully this class goes away.
 *
 * The idea with this class is to lower pollution of workspace interface with
 * classes that are only used during initialization wire up, while avoiding
 * having to do a deeper refactor on the initialization code.
 * */
data class WorkspaceSupporters(
  val noteNameIndex: NoteNameIndex,
  val contextResolver: ContextResolver,
  val pathToNoteMap: PathToNoteMap,
  val linkIndex: LinkIndex,
  val markdownResolutionProcessor: MarkdownResolutionProcessor,
  val noteIdIndex: NoteIdIndex,
  val vaultIdProvider: VaultIdProvider,
)
