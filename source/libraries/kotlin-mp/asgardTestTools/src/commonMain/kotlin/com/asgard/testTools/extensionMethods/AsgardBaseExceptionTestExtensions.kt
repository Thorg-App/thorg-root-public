package com.asgard.testTools.extensionMethods

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.File
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.testTools.TestVerify

/**
 * The reason WHY this is an extension method in test tools and not a method on exception itself:
 * Is because in production we will want to process the values from exception in a
 * different way without willy-nilly throwing again if there is an extra value
 * added onto an exception, while in a unit test such approach will make
 * our unit test much simpler to work with. */
fun AsgardBaseException.getSingleValByTypeOrThrow(type: ValType): Val {
  val values = this.values.filter { it.valType == type }
  if (values.size != 1) {
    throw IllegalStateException("Expected to find exactly one value of type $type but found ${values.size}")
  }
  return values[0]
}

/** Validates that there is [[ValType.SERVER_DOC_NOTE_ID]] with expected note identifier. */
fun AsgardBaseException.shouldHaveThorgDocId(expectedDocNoteId: ThorgDocNoteId) {
  val thorgDocNoteId = this.getSingleValByTypeOrThrow(ValType.SERVER_DOC_NOTE_ID)

  TestVerify.shouldBeEqual(thorgDocNoteId.value, expectedDocNoteId)
}

/**
 * Validates that exception has a [[Val]] of [[ValType.FILE]]
 * that has the given file name (not path). */
fun AsgardBaseException.shouldHaveFileWithName(expectedFileName: String) {
  val file = this.getSingleValByTypeOrThrow(ValType.FILE)

  TestVerify.shouldBeEqual((file.value as File).name, expectedFileName)
}
