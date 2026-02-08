package com.thorg.testsetup.data

import com.asgard.core.file.File
import com.thorg.testsetup.CommonTF

/** This file is staged in some temporary directory and is allowed to be modified.
 *
 *  It's a copy off of [[PristineSourceDataNote]] */
data class StagedTestNote(
  val file: File,
  val shouldAppendReversedIdToContent: Boolean,
) {
  init {
    if (shouldAppendReversedIdToContent) {
      val parsed = CommonTF.shallowNoteParser.shallowParse(file)

      parsed.fmId.reversed().let {
        file.appendText("\n\nAPPENDED_REVERSED_ID: $it \n")
      }
    }
  }
}
