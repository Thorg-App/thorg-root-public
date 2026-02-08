package com.thorg.core.dev_only.debug

import com.asgard.core.file.File

interface DebugFile {
  val file: File

  fun clear()

  fun append(obj: Any)

  fun append(
    name: String,
    value: Any,
  )

  //  fun append(text: String)
}
