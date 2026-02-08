package com.thorg.core.data.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.FilePath
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.threading.scope.TopCoroutineScope
import com.thorg.core.data.Workspace
import com.thorg.core.data.WorkspaceSupporters
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultGetter
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.AchievedWorkspaceStates
import com.thorg.core.data.workspaceState.WorkspaceStateCalculator
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.graph.traverserL1.TraverserL1
import com.thorg.core.graph.traverserL2.TraverserL2
import com.thorg.core.index.NoteIdIndex
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.index.searchIndex.SearchIndex
import com.thorg.core.index.searchIndex.SearchRequestProcessor
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.util.dev.DebugDumpableCollector

@AnchorPoint("anchor_point.mcMEJKo4mN7XwEmb0yAEfuCN")
class WorkspaceImpl(
  override val directoryWorkspace: DirectoryWorkspace,
  val searchIndex: SearchIndex,
  val searchRequestProcessor: SearchRequestProcessor,
  override val workspaceStateCalculator: WorkspaceStateCalculator,
  private val vaultGetter: VaultGetter,
  private val noteNameIndex: NoteNameIndex,
  override val noteMutator: NoteMutator,
  val outFactory: OutFactory,
  override val supporters: WorkspaceSupporters,
  override val noteIdIndex: NoteIdIndex,
  private val traverserL1: TraverserL1,
  override val traverserL2: TraverserL2,
  private val scope: TopCoroutineScope,
) : Workspace {
  private val out: Out = outFactory.getOutForClass(WorkspaceImpl::class)

  override suspend fun achievedStates(): AchievedWorkspaceStates = workspaceStateCalculator.getAchievedWorkspaceStates()

  override suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean = workspaceStateCalculator.doesEncompassState(state)

  override suspend fun getVaults(): List<Vault> = vaultGetter.getVaults()

  override suspend fun notes(): List<Note> = supporters.pathToNoteMap.getNotes()

  override suspend fun noteNameIndex(): NoteNameIndex = noteNameIndex

  // TODO Simplify use val instead remove this method.
  override suspend fun getSearchIndex(): SearchIndex = this.searchIndex

  override suspend fun traverser(): TraverserL1 = this.traverserL1

  // TODO Simplify use val instead remove this method.
  override suspend fun searchProcessor(): SearchRequestProcessor = this.searchRequestProcessor

  override val docId: ThorgDocNoteId get() = ThorgDocNoteId.Workspace

  override suspend fun dumpDebugStateAsJson(): String {
    val collector = DebugDumpableCollector()

    collector.add("_noteNameIndex", noteNameIndex)

    return collector.dumpDebugStateAsJson()
  }

  override suspend fun getNoteByPath(path: FilePath): Note? = supporters.pathToNoteMap.getNoteForFileIfExists(path)

  override fun toString(): String = "WorkspaceImpl(directoryWorkspace=$directoryWorkspace)"
}
