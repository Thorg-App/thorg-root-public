@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.thorg.core.markdown.resolve.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.graph.traverserL1.data.GraphLinkType
import com.thorg.core.markdown.parse.data.Location
import com.thorg.core.markdown.parse.data.ParsedNoteLink
import com.thorg.core.markdown.parse.data.PointsToAnchorlessLowercase

/**
 * [EvaluatedNoteLink](thorg://notes/k9xnosgh0kgqwumyt0xnyg2)
 *
 * Represents a note link that has passed through markdown resolution phase.
 *
 * ### Why not call it ResolvedLink?
 * While this has passed through resolution phase does not mean that the link has
 * been resolved. As it could have the state [[ResolutionStatus.UNRESOLVED]]
 *
 * ### Note references:
 * - [NoteLink](thorg://notes/utr6ptuj8qi5az2mkfcqhj6)
 * - [Markdown Resolution](thorg://notes/8s4tmcaeppin53qk3tlwgm8) phase.
 * */
@AnchorPoint("anchor_point.AzClXHXMziL45yocVpfvHh17")
sealed class EvaluatedNoteLink(
  val parsedLink: ParsedNoteLink,
  val originId: NoteId,
  /**
   * Target notes (where this link points directly)
   *
   * ### Why collection (and not just one target)?
   * [Use case: Added Same Name Target Note in 2nd Vault ('Tyoska' Edge Case)](thorg://notes/ac7mcukuffqwhrj45xaf8xi)
   *
   * ### Naming: Why called direct targets?
   * The direct targets name aims to signify that this will point to the notes
   * in question that are directly referenced by the link. So when we are dealing
   * with children type transclusion like c![[note-1]] the direct targets will contain
   * 'note-1' NOT the children of note-1.
   *
   * ### Unresolved state
   * When link is UNRESOLVED this will be empty list.
   *  */
  val directTargets: DirectTargets,
  private val resolutionStatus: ResolutionStatus,
  val namedRelationship: NamedRelationship? = null,
) {
  constructor(
    parsedLink: ParsedNoteLink,
    /** Note id of the origin note. */
    originId: NoteId,
    directTargets: Set<NoteId>,
    resolutionStatus: ResolutionStatus,
    namedRelationship: NamedRelationship? = null,
  ) : this(
    parsedLink,
    originId,
    DirectTargetsImpl(directTargets),
    resolutionStatus,
    namedRelationship,
  )

  val isEmbed: Boolean get() = parsedLink.type.isEmbed

  val location: Location get() = parsedLink.location

  /**
   * ### Related use case:
   * - [Use case: Delayed Target Resolution](thorg://notes/hvmkc5q60iej9i7ws3hepkl)
   *  */
  val isResolved: Boolean = resolutionStatus == ResolutionStatus.RESOLVED
  val isUnresolved: Boolean = resolutionStatus == ResolutionStatus.UNRESOLVED

  val pointsToAnchorlessLowercase: PointsToAnchorlessLowercase
    get() = parsedLink.pointsToAnchorlessLowercase

  /** See [ParsedNoteLink.isVaultLess] */
  fun isVaultLess() = parsedLink.isVaultLess()

  enum class ResolutionStatus {
    UNRESOLVED,
    RESOLVED,
  }

  override fun toString(): String =
    "${this::class.simpleName}(parsedLink=$parsedLink, originId=$originId, resolutionStatus=$resolutionStatus, directTargets=$directTargets)"

  fun hasTarget(targetNote: Note): Boolean = directTargets.contains(targetNote)

  fun toVal(): Val = Val(this, ValType.EVALUATED_NOTE_LINK)

  val linkType: GraphLinkType
    get() {
      val linkType =
        if (isEmbed) {
          GraphLinkType.EMBED
        } else {
          if (namedRelationship != null) {
            GraphLinkType.NAMED_WIKI_LINK
          } else {
            GraphLinkType.UNNAMED_WIKI_LINK
          }
        }
      return linkType
    }
}

object EvaluatedNoteLinkUtil {
  fun createLink(
    parsedNoteLink: ParsedNoteLink,
    /** Note id of the origin note. */
    originId: NoteId,
    directTargets: Set<NoteId>,
  ): EvaluatedNoteLink {
    val evaluated =
      if (directTargets.isNotEmpty()) {
        ResolvedNoteLink(
          parsedNoteLink,
          originId,
          directTargets,
        )
      } else {
        UnresolvedNoteLink(
          parsedNoteLink,
          originId,
        )
      }
    return evaluated
  }
}

class ResolvedNoteLink(
  parsedNoteLink: ParsedNoteLink,
  originId: NoteId,
  directTargets: Set<NoteId>,
) : EvaluatedNoteLink(
    parsedNoteLink,
    originId,
    directTargets,
    ResolutionStatus.RESOLVED,
  ) {
  fun copyWithAddedTarget(targetNote: Note) =
    ResolvedNoteLink(
      parsedNoteLink = parsedLink,
      originId = originId,
      directTargets = directTargets.ids() + targetNote.id,
    )

  fun copyWithRemovedTarget(removedTarget: Note): EvaluatedNoteLink =
    EvaluatedNoteLinkUtil.createLink(
      parsedNoteLink = parsedLink,
      originId = originId,
      directTargets = directTargets.ids().filter { it != removedTarget.id }.toSet(),
    )
}

class UnresolvedNoteLink(
  parsedLink: ParsedNoteLink,
  /** Note id of the origin note. */
  originId: NoteId,
) : EvaluatedNoteLink(
    parsedLink,
    originId,
    emptySet(),
    ResolutionStatus.UNRESOLVED,
  ) {
  fun toResolved(targets: List<Note>) =
    ResolvedNoteLink(
      parsedNoteLink = parsedLink,
      originId,
      directTargets = targets.map { it.id }.toSet(),
    )
}
