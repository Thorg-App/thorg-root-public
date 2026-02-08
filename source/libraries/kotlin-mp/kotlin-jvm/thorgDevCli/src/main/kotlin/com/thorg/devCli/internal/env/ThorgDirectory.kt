package com.thorg.devCli.internal.env

import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.util.env

object ThorgDirectory {
  fun kotlinMpRoot(): Directory = directory(env("THORG_KOTLIN_MP_ROOT"))

  fun outDir(): Directory = directory(env("THORG_ROOT_OUT"))

  fun root(): Directory = directory(env("THORG_ROOT"))

  fun cursorRules(): CursorRulesDirectories = CursorRulesDirectories()
}
