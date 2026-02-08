package com.thorg.serverInterface.data.request.addOn

import com.thorg.thorg.serverInterface.data.value.NameTruncationSize

/** Request add on for reply to contain [NoteNameTruncationReplyAddOn] */
interface NoteNameTruncationRequestAddOn {
  /**
   * Optional argument, if specified will be used with
   * [NoteNameTruncator](thorg://notes/216vfxnxp73kqsiyi273qie) for
   * reply to contain [NoteNameTruncationReplyAddOn.nameTruncated], that is
   * shortened per this max length value.
   * */
  val noteNameTruncationMaxLength: Int?

  fun toNameTruncationSize(): NameTruncationSize? {
    if (noteNameTruncationMaxLength == null) {
      return null
    }
    return NameTruncationSize(noteNameTruncationMaxLength!!)
  }
}
