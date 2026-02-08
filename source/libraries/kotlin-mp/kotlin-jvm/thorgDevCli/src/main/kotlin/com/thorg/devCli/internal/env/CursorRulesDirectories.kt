package com.thorg.devCli.internal.env

import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.util.env
import com.thorg.devCli.internal.data.directory.DirectoryCursorRules

class CursorRulesDirectories {
  fun forThorgRoot(): DirectoryCursorRules = resolveCursorRulesDirForEnv("THORG_ROOT")

  fun forKotlinMpRoot(): DirectoryCursorRules = resolveCursorRulesDirForEnv("THORG_KOTLIN_MP_ROOT")

  fun forKotlinJvmRoot(): DirectoryCursorRules = resolveCursorRulesDirForEnv("THORG_KOTLIN_JVM_ROOT")

  fun forVSCodePlugin(): DirectoryCursorRules = resolveCursorRulesDirForEnv("THORG_VSCODE_ROOT")

  fun allCursorRulesDirs(): List<Directory> =
    listOf(
      forThorgRoot(),
      forKotlinMpRoot(),
      forKotlinJvmRoot(),
      forVSCodePlugin(),
    )
}

private fun resolveCursorRulesDirForEnv(envName: String): DirectoryCursorRules = directory(env(envName)).resolveCursorRulesDir()

private fun Directory.resolveCursorRulesDir(): DirectoryCursorRules {
  val cursorRulesDir =
    DirectoryCursorRules(
      this
        .resolveDirectory(".cursor")
        .resolveDirectory("rules"),
    )

  cursorRulesDir.verifyExists()

  return cursorRulesDir
}
