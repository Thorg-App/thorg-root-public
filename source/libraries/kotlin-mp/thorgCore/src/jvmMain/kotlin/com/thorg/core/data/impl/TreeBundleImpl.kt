package com.thorg.core.data.impl

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.annotation.SingleUse
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.util.verify
import com.thorg.core.data.NoteCompositeByNameFiltered
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndex
import com.thorg.core.noteName.NoteNameUtil

private class InitVerifier {
  companion object {
    fun verifyInitializationForTreeGivenRootNodes(rootNodes: List<NoteCompositeByNameFiltered>) {
      rootNodes.forEach {
        verifyInitialization(it)

        verifyInitializationForTreeGivenRootNodes(it.children)
      }
    }

    fun verifyInitialization(composite: NoteCompositeByNameFiltered) {
      if (composite.isEmpty) {
        verifyEmptyComposite(composite)
      } else {
        verifyNonEmptyComposite(composite)
      }
    }

    private fun verifyEmptyComposite(composite: NoteCompositeByNameFiltered) {
      verify(composite.children.isNotEmpty()) {
        MessageWithValues(
          "Empty composite must have children, as the point of empty composite is to act as connector.",
          Val(ThorgDocNoteId.NoteConnectorInBundle, ValType.SERVER_DOC_NOTE_ID),
        )
      }
    }

    private fun verifyNonEmptyComposite(composite: NoteCompositeByNameFiltered) {
      verify(composite.notes.isNotEmpty()) {
        MessageWithValues("Notes cannot be empty")
      }
      verify(
        composite.notes
          .map { it.noteNameLowercase }
          .distinct()
          .size == 1,
      ) {
        MessageWithValues(
          "All notes must have the same noteNameLowercase within the composite",
        )
      }
    }
  }
}

private data class NeededFieldsForTreeView(
  val topAncestors: List<NoteCompositeByNameFiltered>,
)

@NotThreadSafe(
  "This class is not thread safe as it uses mutable collections without locking. It is meant to be used a single use object and then discarded post usage.",
)
@SingleUse("To encapsulate logic and then discard after usage.")
private class TreeBundleMaker(
  inputNotes: List<Note>,
  val noteNameIndex: NoteNameIndex,
) {
  val compositesByLowercaseName: MutableMap<String, NoteCompositeByNameFilteredMutable>

  val topAncestors: MutableList<NoteCompositeByNameFilteredMutable> = mutableListOf()

  /**
   * To avoid re-processing we will use this set to keep track of what we
   * have already processed.
   *
   * As we will be using the original notes as entry points as we build out the tree,
   * there is high likelihood of having processing a grandchild before processing an
   * ancestor of the same note chain. Hence, we can avoid re-processing by keeping track
   * of what we have already processed.
   * */
  val processedLowercaseName: MutableSet<String> = mutableSetOf()

  init {
    val originalComposites =
      inputNotes
        .groupBy { it.noteNameLowercase }
        .map {
          val notes = it.value

          NoteCompositeByNameFilteredMutable(
            notes.first().noteNameLowercase,
            notes,
            noteNameIndex = noteNameIndex,
          )
        }

    // We want to have a way to access composites quickly by their names, as we
    // process them.
    compositesByLowercaseName =
      originalComposites
        .associateByTo(mutableMapOf()) { it.noteNameLowercase }

    // We are going to use the original composites as entry points into the tree.
    originalComposites.forEach {
      goUpParentChainAndProcess(it)
    }
  }

  /**
   * Our goal is to build the tree from the entry points up. Sometimes entry points will
   * be the bottom of the tree, otherwise they will be in the middle or top.
   *  */
  private fun goUpParentChainAndProcess(composite: NoteCompositeByNameFilteredMutable) {
    // First check if we have already processed this composite.
    if (alreadyProcessed(composite)) {
      return
    }

    val parentNoteNameLowercase = NoteNameUtil.generateParentNoteName(composite.noteNameLowercase)
    // if we don't have a parent, we are a top ancestor.
    if (parentNoteNameLowercase == null) {
      processAsTopAncestor(composite)
    } else {
      // We aren't top ancestor, that means we should have a parent.
      val parentComposite = getOrCreateEmptyComposite(parentNoteNameLowercase)

      // Associate ourselves with the parent.
      parentComposite.addChild(composite)
      composite.setParent(parentComposite)

      // Go up the parent chain and process. Note, we haven't registered ourselves
      // as processed yet. Which should not matter for optimization purposes, since
      // we are going up our parent chain and would not be re-processing ourselves.
      goUpParentChainAndProcess(parentComposite)
    }

    recordAsProcessed(composite)
  }

  /**
   * If node's parent leaf is missing from our map we will create an empty
   * composite as the leaf. */
  private fun getOrCreateEmptyComposite(noteNameLowercase: String): NoteCompositeByNameFilteredMutable {
    val parentComposite =
      compositesByLowercaseName[noteNameLowercase]
        ?: NoteCompositeByNameFilteredMutable(
          noteNameLowercase,
          emptyList(),
          noteNameIndex = noteNameIndex,
        )

    // Make sure the composite is registered in our map in cases where we create it.
    compositesByLowercaseName[noteNameLowercase] = parentComposite

    return parentComposite
  }

  private fun processAsTopAncestor(composite: NoteCompositeByNameFilteredMutable) {
    topAncestors.add(composite)
  }

  private fun recordAsProcessed(composite: NoteCompositeByNameFilteredMutable) {
    processedLowercaseName.add(composite.noteNameLowercase)
  }

  private fun alreadyProcessed(composite: NoteCompositeByNameFilteredMutable): Boolean =
    processedLowercaseName.contains(composite.noteNameLowercase)

  fun make(): NeededFieldsForTreeView {
    InitVerifier.verifyInitializationForTreeGivenRootNodes(topAncestors)

    return NeededFieldsForTreeView(topAncestors)
  }
}

/** Refer to [[TreeBundle]] for concepts used in this implementation. */
class TreeBundleImpl(
  val notes: List<Note>,
  noteNameIndex: NoteNameIndex,
) : TreeBundle {
  private val topAncestors: List<NoteCompositeByNameFiltered>

  init {
    val fields = TreeBundleMaker(notes, noteNameIndex).make()

    topAncestors = fields.topAncestors
  }

  override fun topAncestors(): List<NoteCompositeByNameFiltered> = topAncestors

  override fun allNonEmptyInTree(): Set<NoteCompositeByNameFiltered> {
    val results = mutableSetOf<NoteCompositeByNameFiltered>()

    topAncestors.forEach {
      collectAllNonEmptyDFS(it, results)
    }

    return results
  }

  private fun collectAllNonEmptyDFS(
    root: NoteCompositeByNameFiltered,
    results: MutableSet<NoteCompositeByNameFiltered>,
  ) {
    verify(results.contains(root).not()) {
      MessageWithValues(
        "We should not be reaching the same note composite twice " +
          "if we have a proper tree. We must have a bug on tree formation" +
          "or misunderstanding of how we are traversing this tree.",
      )
    }
    if (!root.isEmpty) {
      results.add(root)
    }

    root.children.forEach {
      collectAllNonEmptyDFS(it, results)
    }
  }
}
