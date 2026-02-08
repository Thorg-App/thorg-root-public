package com.thorg.core.markdown.resolve.impl.addedModified.impl

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.data.core.Note
import com.thorg.core.index.linkIndex.backlink.IncomingBacklinksIndex
import com.thorg.core.index.linkIndex.outgoing.OutgoingLinksIndex
import com.thorg.core.index.nameIndex.NoteNameIndex

/** [Re-evaluate Resolved Links for Multi-Vault Targets](thorg://notes/rv5g5eosfrsy5s0tbzx5s0w) */
@AnchorPoint("anchor_point.XE7D3MZDK4EJfxBqRrLxqnx7")
class ReEvaluateResolvedLinks(
  private val noteNameIndex: NoteNameIndex,
  private val incomingBacklinksIndex: IncomingBacklinksIndex,
  private val outgoingLinksIndex: OutgoingLinksIndex,
) {
  suspend fun process(targetNote: Note) {
    // [Tyozka Solution](thorg://notes/tlme0ysi3auuxuk3kis1tzm)
    // Same name note in a different vault, see why we only need one instead of all potential same
    // name notes in linked documentation.
    val tyozkaNote =
      noteNameIndex
        .notesForName(targetNote.noteNameLowercase)
        .firstOrNull { it != targetNote }

    if (tyozkaNote != null) {
      incomingBacklinksIndex
        .getBacklinksTargeting(tyozkaNote)
        .filter { it.isVaultLess() }
        // We have links that are coming from origin notes in question. Now for each origin
        // note we need to make sure our target note is added to links that are targetting
        // the name of our target note in VAULTLESS manner.
        .forEach { tyozkaBacklink ->
          // We are looping through multiple ORIGIN NOTES.
          //
          // In this context we have a SINGLE ORIGIN NOTE.

          val vaultLessNameMatchedLinksWithoutOurTarget =
            outgoingLinksIndex
              .getOutgoingLinks(tyozkaBacklink.originId)
              // We only care about resolved links at this stage as unresolved links would have been
              // processed in [Resolve Links Previously Unresolved](thorg://notes/lcdg8fztd68xmm9bddo5728)
              .resolved
              .filter { resolvedLink ->
                // We only care about vaultLess links for ["Tyozka" Problem](thorg://notes/mltxr2t6noj1cvbab068btw)
                resolvedLink.isVaultLess() &&
                  // For vaultLess links we can compare points-to with note name lowercase.
                  resolvedLink.pointsToAnchorlessLowercase.doesVaultLesslyPointsTo(targetNote) &&
                  // If the resolved link already has our target note we don't need to do
                  // processing to add it again.
                  !resolvedLink.hasTarget(targetNote)
              }

          for (resolvedLink in vaultLessNameMatchedLinksWithoutOurTarget) {
            // We need to add another target to resolved link.
            // That means we need to replace the existing links in:
            // - the outgoing links index
            // - the backlink index.
            //
            // We need to add new link to incoming backlink index as well.
            val newLink = resolvedLink.copyWithAddedTarget(targetNote)

            outgoingLinksIndex.replaceLink(
              resolvedLink,
              newLink,
            )

            // The new link already has the target note. Hence, when we replace the old
            // link with the new link. The new target note will get the new backlink.
            incomingBacklinksIndex.replaceLinkOnAllTargets(
              resolvedLink,
              newLink,
            )
          }
        }
    }
  }
}
