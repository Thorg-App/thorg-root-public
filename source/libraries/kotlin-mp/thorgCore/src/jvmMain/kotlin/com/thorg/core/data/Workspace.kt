package com.thorg.core.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.FilePath
import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.serialization.AsgardDebugStateDumpable
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.RecentVaultsProvider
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

@AnchorPoint("anchor_point.VgHMrx5AyjiSfSbf2Qjou1Uz")
interface Workspace :
  ExternallyDocumented,
  AsgardDebugStateDumpable {
  suspend fun achievedStates(): AchievedWorkspaceStates

  suspend fun doesEncompassState(state: WorkspaceStateMarker): Boolean

  val noteMutator: NoteMutator
  val noteIdIndex: NoteIdIndex
  val traverserL2: TraverserL2

  /**
   * Root directory of the workspace.
   *
   * Under this directory we should find the ./dendron.yml while
   * we interoperate with Dendron.
   * */
  val directoryWorkspace: DirectoryWorkspace

  val supporters: WorkspaceSupporters

  /**
   * Gets all vaults in this workspace.
   *
   * Returns dynamic vault list from VaultManager.
   */
  suspend fun getVaults(): List<Vault>

  suspend fun notes(): List<Note>

  /**
   * TODO: temporarily exposing it, so I can override its value for
   * testing initialization.
   * */
  val workspaceStateCalculator: WorkspaceStateCalculator

  suspend fun noteNameIndex(): NoteNameIndex

  // TODO: rename to searchIndex()
  suspend fun getSearchIndex(): SearchIndex

  suspend fun traverser(): TraverserL1

  suspend fun searchProcessor(): SearchRequestProcessor

  /**
   * Gets the note by its path, if it exists in the workspace.
   *
   * Questionable whether this method belongs here or should be moved down; but we need
   * it for API. Hence, better to expose this rather than loop through notes. This interface
   * is not exposed to customer; Hence, we can refactor in the future. */
  suspend fun getNoteByPath(path: FilePath): Note?
}
