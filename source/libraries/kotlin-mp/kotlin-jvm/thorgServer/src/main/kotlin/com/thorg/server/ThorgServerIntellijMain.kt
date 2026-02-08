package com.thorg.server

import com.asgard.core.util.env

/**
 * Entry point for running Thorg server from IntelliJ during development.
 *
 * Uses THORG_SERVER_DEV_CONFIG_FILE environment variable for config path.
 */
fun main(args: Array<String>) {
  val devArgs =
    arrayOf(
      "--config-file",
      env("THORG_SERVER_DEV_CONFIG_FILE"),
    )

  ThorgServerMain.main(devArgs)
}
