package com.thorg.testsetup.data

data class PreCopied(
  /** Notes which were copied to staging directory as is (no modification) */
  val stagedAsIs: PreCopiedNotesReadyForMove,
  /** Notes were copied to staging directory and had REVERSE of NOTE_ID added to
   *  the end of the note content. This REVERSE ID can be used for testing search
   *  of the modified notes.*/
  val appendedReverseId: PreCopiedNotesReadyForMove,
)
