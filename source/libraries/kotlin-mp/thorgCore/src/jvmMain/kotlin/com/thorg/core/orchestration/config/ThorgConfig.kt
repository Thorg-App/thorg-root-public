package com.thorg.core.orchestration.config

import com.asgard.core.annotation.DontCache
import com.thorg.core.index.fileChangeProcessor.FileChangeProcessorConfig
import kotlinx.serialization.Serializable

/**
 * Configuration of ThorgKernel.
 *
 * ### Configuration Requirements:
 *  - Enable config changes without restarting the application.
 *  - Allow serialization and deserialization of the configuration.
 *    - Deserialization should not require a restart.
 *  - Allow atomic updates between multiple configuration objects.
 *
 * ### Usage of config/Updating: hand off responsibility to [[ThorgConfigManager]]
 * Don't update any of the values directly instead hand off responsibility of changes
 * to dedicated [[ThorgConfigManager]].
 *
 * ### Usage of config/Access: Don't cache, Ask [[ThorgConfigManager]]
 * When we use objects of configuration type we must NOT cache the values at creation of other
 * objects but rather GET the configurations from [[ThorgConfigManager]] when
 * we need them.
 *
 * [[ThorgConfigManager]] will be responsible for providing the latest configuration
 * in a way that is aligned with atomic updates across multiple configuration objects.
 *  */
@Serializable
@DontCache
data class ThorgConfig(
  val fileChangeProcessorConfig: FileChangeProcessorConfig = FileChangeProcessorConfig(),
  val indexConfig: IndexConfig = IndexConfig(),
  val markdownConfig: MarkdownConfig = MarkdownConfig(),
  val timeoutConfig: TimeoutConfig = TimeoutConfig(),
)
