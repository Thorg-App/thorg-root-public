package com.thorg.core.orchestration.config

import com.thorg.core.data.environment.directories.DirectoryThorgWorkspaceData
import com.thorg.core.index.fileChangeProcessor.FileChangeProcessorConfig

/**
 * Key responsibility: handling updates on [[ThorgConfig]].
 *
 * ### Implementation note
 * `fun` instead of `val` is used in case we want to introduce mutex usage
 * in the manager in the future.
 *
 * ### Being phased out
 * This is being phased out in favor of [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j)
 * which is actually available to be set by the user.
 * */
@Deprecated(
  "Use [ThorgBackendConfig](thorg://notes/u45s77uohtumkv35k7wry1j) instead and move the data out of this to ThorgBackendConfig as ThorgBackendConfig is actually able to be set by the user.",
)
interface ThorgConfigManager {
  fun fileChangeProcessorConfig(): FileChangeProcessorConfig

  fun indexConfig(): IndexConfig

  fun markdownConfig(): MarkdownConfig

  fun timeoutConfig(): TimeoutConfig

  companion object {
    /**  */
    fun standard(parentDir: DirectoryThorgWorkspaceData): ThorgConfigManager = ThorgConfigManagerImpl()
  }
}

private class ThorgConfigManagerImpl : ThorgConfigManager {
  private val thorgConfig = ThorgConfig()

  override fun fileChangeProcessorConfig(): FileChangeProcessorConfig = thorgConfig.fileChangeProcessorConfig

  override fun indexConfig(): IndexConfig = thorgConfig.indexConfig

  override fun markdownConfig(): MarkdownConfig = thorgConfig.markdownConfig

  override fun timeoutConfig(): TimeoutConfig = thorgConfig.timeoutConfig
}
