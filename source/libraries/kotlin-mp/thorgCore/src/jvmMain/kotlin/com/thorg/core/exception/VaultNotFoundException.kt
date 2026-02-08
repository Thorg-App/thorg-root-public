package com.thorg.core.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.file.FilePath

/**
 * Thrown when a vault cannot be found for the given path.
 *
 * This is a user-caused exception as the user provided an invalid vault path.
 */
class VaultNotFoundException(
  vaultPath: FilePath,
) : AsgardIllegalStateException(
    "no_vault_found_for_path",
    Val(vaultPath.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING),
  )
