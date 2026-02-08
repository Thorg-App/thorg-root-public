package com.asgard.testTools.extensionMethods

import com.asgard.core.exception.surface.AsgardVerifyException
import com.asgard.core.file.File

fun File.verifyContentEquals(expected: String): File {
  val actual = this.readText()

  if (actual == expected) {
    return this
  } else {
    throw AsgardVerifyException(
      "File=$this content does not match expected content. Expected content=$expected actual file content=$actual",
    )
  }
}
