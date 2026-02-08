package com.thorg.core.exception

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.NonRetryableException
import com.asgard.core.file.FilePath

class UnableToGetVaultException(
  messageWithValues: MessageWithValues,
) : NonRetryableException(messageWithValues) {
  constructor(
    vaultDirPath: FilePath,
  ) : this(
    MessageWithValues(
      message = "Unable to get vault at path: {vaultDirPath}",
      Val(vaultDirPath.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
    ),
  )
}
