package com.thorg.core.data.config.backendConfig.section

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.out.sink.core.file.ExtraOutOptions
import kotlinx.serialization.Serializable

/** [DevOptions](thorg://notes/oj416nsth48r4ub7eqmew57) */
@Serializable
@AnchorPoint("anchor_point.vTcvaDpWOX809AWqUjBgQNLF.E")
data class DevOptionsConfig(
  /** Extra output options. Primary use case is during development when running server in terminal to see certain messages in console (Eg. INFO_HIGHLIGHT and above). */
  val extraOutOptions: ExtraOutOptions = ExtraOutOptions.NONE,
  /**
   * [disableFileWatcher](thorg://notes/m8pkx10y1u9xvx2iecdi99l)
   *
   * Disable file watcher for testing how the system would behave if OS file
   * watching hiccups and does not send events.
   *
   * When true, file system changes will not be automatically detected.
   * Default: false (file watcher enabled).
   */
  @AnchorPoint("anchor_point.rQUaL14I2msb0SQHxcemaQ2w.E")
  val disableFileWatcher: Boolean = false,
)
