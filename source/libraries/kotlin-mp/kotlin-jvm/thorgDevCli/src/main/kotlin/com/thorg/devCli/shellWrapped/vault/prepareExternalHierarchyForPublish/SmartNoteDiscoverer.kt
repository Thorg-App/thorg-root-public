package com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.isRelationshipNote
import com.thorg.core.data.core.isTag
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.markdown.resolve.data.ResolvedNoteLink
import com.thorg.core.markdown.resolve.data.UnresolvedNoteLink
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext

/**
 * Discovers notes to copy for external hierarchy preparation.
 *
 * Uses source workspace kernel to analyze note graph and find:
 * 1. Initial matched notes (exact matches + hierarchy prefixes)
 * 2. Linked relationship/tag notes from initial matches (non-transitive, 1-hop only)
 *
 * ## Algorithm
 * - Find initial notes matching allowedExactMatches or allowedHierarchyPrefixes
 * - For each initial note, traverse outgoing links
 * - Discover linked notes that are relationship notes or tags
 * - Return union of initial + discovered note names (lowercase)
 *
 * ## Kernel Lifecycle
 * Creates its own kernel at start of discoverNotesToCopy() and closes it before returning.
 * This ensures proper resource cleanup and allows caller to manage their own kernel separately.
 *
 * @property sourceWorkspaceDir Source workspace directory (parent of vault)
 * @property sourceVaultDir Source vault directory containing notes
 * @property allowedExactMatches Exact note name matches (lowercase)
 * @property allowedHierarchyPrefixes Hierarchy prefixes to match
 * @property outFactory For structured logging
 */
class SmartNoteDiscoverer(
  private val sourceWorkspaceDir: Directory,
  private val sourceVaultDir: Directory,
  private val allowedExactMatches: Set<String>,
  private val allowedHierarchyPrefixes: List<String>,
  private val outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(SmartNoteDiscoverer::class)

  /**
   * Discovers all notes that should be copied to external hierarchy.
   *
   * Process:
   * 1. Initialize source kernel (or use provided kernel for testing)
   * 2. Find initial matched notes (exact + hierarchy matches)
   * 3. Discover linked rel/tag notes
   * 4. Close kernel (only if we created it)
   *
   * @param existingKernel Optional kernel to use (for testing). If null, creates and manages own kernel.
   * @return Set of note names (lowercase, without .md extension) to copy
   * @throws AsgardBaseException if kernel initialization fails
   */
  suspend fun discoverNotesToCopy(existingKernel: ThorgKernel? = null): Set<String> {
    val kernel = existingKernel ?: createSourceKernel()
    val shouldCloseKernel = existingKernel == null

    try {
      // Find initial matched notes
      val initialNotes = findInitialMatchedNotes(kernel)
      out.info("initial_matched_notes", Val(initialNotes.size, ValType.COUNT))

      // Discover linked rel/tag notes
      val linkedNotes = discoverLinkedRelTagNotes(kernel, initialNotes)

      // Combine and convert to note names
      val allNotes = initialNotes + linkedNotes
      val noteNames = allNotes.map { it.noteNameOriginalCase.lowercase() }.toSet()

      out.info("total_notes_to_copy", Val(noteNames.size, ValType.COUNT))

      return noteNames
    } finally {
      if (shouldCloseKernel) {
        kernel.close()
        out.info("source_kernel_closed")
      }
    }
  }

  /**
   * Creates and initializes source kernel for note discovery.
   *
   * Uses SearchIsReady state which is sufficient for link traversal
   * (faster than full initialization).
   *
   * @return Initialized ThorgKernel
   * @throws AsgardBaseException if kernel initialization fails
   */
  private suspend fun createSourceKernel(): ThorgKernel {
    out.info("initializing_source_kernel")

    val thorgTestContext = ThorgTestContext(outFactory = outFactory)
    val directoryWorkspace = DirectoryWorkspace.standard(sourceWorkspaceDir)

    val kernel =
      ThorgKernelTestSetup.startKernelForWorkspaceDir(
        directory = directoryWorkspace,
        desiredStatesToMeet = listOf(WorkspaceStateMarker.SearchIsReady),
        thorgTestContext = thorgTestContext,
      )

    try {
      kernel.waitForInitializationToComplete()
      out.info("source_kernel_initialized")
      return kernel
    } catch (e: Exception) {
      out.error("source_kernel_initialization_failed", Val(e, ValType.THROWABLE_KT))
      throw AsgardBaseException("Failed to initialize source kernel", e)
    }
  }

  /**
   * Finds initial matched notes based on exact matches and hierarchy prefixes.
   *
   * Reuses shouldCopyNote() logic from FileSystemCopier for consistency (DRY principle).
   *
   * @param kernel Source kernel with all notes loaded
   * @return Set of initial matched notes
   */
  private suspend fun findInitialMatchedNotes(kernel: ThorgKernel): Set<Note> {
    val allNotes = kernel.notes()

    return allNotes
      .filter { note ->
        val noteNameLower = note.noteNameOriginalCase.lowercase()
        shouldCopyNote(noteNameLower, allowedExactMatches, allowedHierarchyPrefixes)
      }.toSet()
  }

  /**
   * Discovers linked relationship and tag notes from initial notes.
   *
   * Only discovers direct links (non-transitive, 1-hop).
   * Only includes resolved links (ignores broken links).
   * Only includes notes that are relationship notes or tags.
   *
   * Uses when-expression for type-safe handling of sealed class EvaluatedNoteLink.
   *
   * @param kernel Source kernel for resolving note IDs to Note objects
   * @param initialNotes Initial matched notes to traverse links from
   * @return Set of discovered relationship and tag notes
   */
  private suspend fun discoverLinkedRelTagNotes(
    kernel: ThorgKernel,
    initialNotes: Set<Note>,
  ): Set<Note> {
    val discovered = mutableSetOf<Note>()

    initialNotes.forEach { note ->
      val outgoingLinks = note.outgoingLinks()

      outgoingLinks.unsortedLinks.forEach { link ->
        when (link) {
          is ResolvedNoteLink -> {
            // Get target notes from the resolved link
            val targetNotes = link.directTargets.notes(kernel.workspace().noteIdIndex)

            targetNotes.forEach { target ->
              if (target.isRelationshipNote() || target.isTag()) {
                discovered.add(target)

                out.debug("discovered_linked_note") {
                  listOf(
                    Val(note.noteNameOriginalCase, ValType.NOTE_NAME),
                    Val(target.noteNameOriginalCase, ValType.NOTE_NAME),
                    Val(target.isRelationshipNote(), ValType.BOOLEAN),
                    Val(target.isTag(), ValType.BOOLEAN),
                  )
                }
              }
            }
          }

          is UnresolvedNoteLink -> {
            // Explicitly ignore unresolved links (no action needed)
            // This is intentional - we only copy notes that exist and are reachable
          }
        }
      }
    }

    out.info("discovered_linked_notes", Val(discovered.size, ValType.COUNT))
    return discovered
  }
}
