package com.thorg.core.markdown.resolve.data

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.markdown.parse.data.ParsedNoteLink

/**
 * [NamedRelationship](thorg://notes/nnqueyde477xl66c6futuo1)
 *
 * [status.Not-Implemented](thorg://notes/7iwdcof2rx7e22pe93q5m6j)/its not being populated yet.
 * */
@AnchorPoint("anchor_point.T5zMyDW0NDVwChLiwL0oQq9R")
class NamedRelationship(
  val parsedLink: ParsedNoteLink,
  /**
   * Points to `rel.` note matched by this relationship
   *
   * Example:
   *
   * ```
   * [[rel.depends-on]]:[[component-A]]
   * ```
   *
   * DirectTargets will point to the note -> [rel.depends-on.md].
   *
   *
   * Note while typically we expect there to be a single relationship note there are cases
   * where there will be multiple relationship notes that match up to a single
   * `rel.X` note due to Multi Vault support.
   * */
  val relationshipNotes: DirectTargets,
)
