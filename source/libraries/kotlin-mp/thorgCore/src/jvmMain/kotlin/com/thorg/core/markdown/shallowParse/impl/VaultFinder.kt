package com.thorg.core.markdown.shallowParse.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.platform.SimplifiedOS
import com.asgardjvm.core.file.filePath
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultGetter
import com.thorg.core.exception.VaultNotFoundException

/**
 * Old naming here for navigation purposes. This interface was
 * renamed to [VaultFinder] */
private interface VaultResolver

/**
 * Finds the vault that contains a given file path.
 *
 * Methods are suspend because the vault list is fetched dynamically
 * to support runtime vault additions.
 */
interface VaultFinder {
  /** Gets the registered vault for the given file. */
  suspend fun find(file: File): Vault

  suspend fun find(filePath: FilePath): Vault

  suspend fun find(filePathStr: String): Vault
}

/**
 * Implementation of [VaultFinder] that queries vaults dynamically via [VaultGetter].
 *
 * WHY VaultGetter instead of List<Vault>: Supports runtime vault additions.
 * Each find() call fetches the current vault list, ensuring newly added vaults are visible.
 */
class VaultFinderImpl(
  private val vaultGetter: VaultGetter,
) : VaultFinder {
  private val fileSeparator = SimplifiedOS.CURRENT.fileSeparator

  override suspend fun find(file: File): Vault = find(file.path)

  override suspend fun find(filePath: FilePath): Vault {
    val filePathStr = filePath.absoluteNormalizedPathStr

    return find(filePathStr)
  }

  override suspend fun find(filePathStr: String): Vault {
    val vaults = vaultGetter.getVaults()
    val matchingVaults =
      vaults.filter { vault ->
        val vaultDirPath = vault.directory.absoluteNormalizedPathStr
        // filePath == vaultDirPath -> if vault itself is passed in to resolve.
        //
        // filePath.startsWith("$vaultDirPath$fileSeparator") -> if the file is in the vault
        //    fileSeparator is used to account for edge case where '/vault' and '/vault2' are
        //    both vaults and the file in '/vault2' is '/vault2/file.md' could get
        //    matched up with '/vault' if we don't use the separator.
        filePathStr == vaultDirPath || filePathStr.startsWith("$vaultDirPath$fileSeparator")
      }

    return when (matchingVaults.size) {
      1 -> matchingVaults.first()

      0 -> throw VaultNotFoundException(filePath(filePathStr))

      else -> throw AsgardIllegalStateException(
        "multiple_vaults_found_for_single_file",
        Val(filePathStr, ValType.FILE_PATH_STRING),
      )
    }
  }
}
