package com.asgard.core.file.encrypt

import com.asgard.core.file.File

interface EncryptedReadWriter {
  fun readEncryptedFile(file: File): String

  fun overwriteEncryptedFile(
    file: File,
    plaintextContent: String,
  )
}
