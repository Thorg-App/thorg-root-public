package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

/**
 * Simplified vault entry from dendron.yml for migration purposes.
 *
 * This represents a single vault configuration extracted from the
 * dendron.yml file. For self-contained vaults, the fsPath already
 * includes the '/notes' subdirectory.
 */
data class DendronVaultEntry(
  /**
   * Filesystem path to vault, relative to workspace root.
   *
   * For self-contained vaults, this includes the '/notes' subdirectory.
   * Uses Unix-style forward slashes as path separator.
   */
  val fsPath: String,
)
