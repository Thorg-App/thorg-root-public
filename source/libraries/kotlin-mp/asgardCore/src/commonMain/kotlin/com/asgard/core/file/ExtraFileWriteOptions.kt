package com.asgard.core.file

enum class ExtraFileWriteOptions {
  /** When this is specified if the file does not exist and the directory
   * path to it does not exist the parent directories leading to the file
   * will be created. */
  CREATE_DIRECTORY_PATHS,
}
