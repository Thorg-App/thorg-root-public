package com.asgard.ssh

import com.asgard.core.file.File

interface PrivateKeyWriter {
  fun writePrivateKey(
    keyContentProvider: IHavePrivateKeyContent,
    privateKeyFile: File,
  )
}
