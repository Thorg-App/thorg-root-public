package com.thorg.core.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.threading.scope.TopCoroutineScope
import com.thorg.core.data.core.MachineName
import com.thorg.core.data.core.ThorgUsername
import com.thorg.core.data.core.vault.impl.VaultIdProviderImpl
import com.thorg.core.data.environment.directories.DirectoryLuceneIndex
import com.thorg.core.index.EnsureNoteIndexedLogic
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.fileChangeProcessor.FileChangeOutstandingEventsCounter
import com.thorg.core.index.fileChangeProcessor.FileChangeStagingArea

import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.linkIndex.unresolved.UnresolvedLinksIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.searchIndex.impl.NewNoteInSearchEligibilityChecker
import com.thorg.core.kernel.lifecycle.init.verify.singleProcess.SingleProcessPerWorkspaceVerifier
import com.thorg.core.markdown.shallowParse.NoteShallowParserL2
import com.thorg.core.markdown.shallowParse.impl.VaultFinder
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.core.orchestration.events.EventSystem
import com.thorg.core.testing.chaos.ChaosSnail
import com.thorg.core.visitHistory.impl.persistence.VisitHistoryFileLocator

/** [InternalObjects](thorg://notes/pdmc2bruql002a8yp6jwab9)*/
@AnchorPoint("anchor_point.O6QWgpIW60yy5fu1f8dZEo6A.E")
class InternalObjects(
  val thorgUsername: ThorgUsername,
  val search: InternalSearchObjects,
  val index: InternalIndexObjects,
  val mutation: InternalMutationObjects,
  val byPathFind: InternalByPathFindObjects,
  val machineName: MachineName,
  val topCoroutineScope: TopCoroutineScope,
  val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
  val incomingBacklinksIndex: IncomingBacklinksIndex,
  val noteNameIndex: NoteNameIndex,
  val outgoingLinksIndex: OutgoingLinksIndex,
  val unresolvedLinksIndex: UnresolvedLinksIndex,
  val fileChangeOutstandingEventsCounter: FileChangeOutstandingEventsCounter,
  val chaosSnail: ChaosSnail,
  val stagingArea: FileChangeStagingArea,
  val eventSystem: EventSystem,
  val noteShallowParserL2: NoteShallowParserL2,
  val visitHistoryFileLocator: VisitHistoryFileLocator,
  val vaultIdProvider: VaultIdProviderImpl,
  val ensureNoteIndexedLogic: EnsureNoteIndexedLogic,
  val dir: InternalDirectories,
  val singleProcessPerWorkspaceVerifier: SingleProcessPerWorkspaceVerifier,
)

data class InternalDirectories(
  val luceneIndex: DirectoryLuceneIndex,
)

data class InternalIndexObjects(
  val noteIdIndex: NoteIdIndex,
  val pathToNoteMap: PathToNoteMap
)

class InternalSearchObjects(
  val newNoteInSearchEligibilityChecker: NewNoteInSearchEligibilityChecker,
)

data class InternalMutationObjects(
  val noteMutator: NoteMutator,
  val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
)

data class InternalByPathFindObjects(
  val vaultFinder: VaultFinder,
)
