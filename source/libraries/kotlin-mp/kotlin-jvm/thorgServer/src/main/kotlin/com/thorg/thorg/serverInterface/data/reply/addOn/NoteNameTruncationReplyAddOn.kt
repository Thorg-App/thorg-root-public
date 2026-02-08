package com.thorg.thorg.serverInterface.data.reply.addOn

/** Reply for [NoteNameTruncationRequestAddOn] */
interface NoteNameTruncationReplyAddOn {
  /**
   * Truncated [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq) that uses
   * [NoteNameTruncator](thorg://notes/216vfxnxp73kqsiyi273qie) for truncation
   *
   *
   * The length of the reply is specified by
   * [NoteNameTruncationRequestAddOn.noteNameTruncationMaxLength]*/
  val nameTruncated: String?
}
