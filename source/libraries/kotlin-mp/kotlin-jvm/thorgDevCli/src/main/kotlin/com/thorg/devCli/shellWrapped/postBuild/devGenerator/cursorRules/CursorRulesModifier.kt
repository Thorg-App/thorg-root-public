package com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules

import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.DevConfiguration.CURSOR_RULE_GENERATION_CONFIG
import com.thorg.devCli.internal.data.directory.DirectoryCursorRules
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl.DeadSymlinkCleaner
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl.RuleFromHierarchyCreator
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl.SymlinkCreatorForCursorRules
import kotlin.system.exitProcess

interface CursorRulesModifier {
  suspend fun go(): List<File>

  companion object {
    fun standard(outFactory: OutFactory = DevCliFactory.outFactory): CursorRulesModifier =
      CursorRulesModifierImpl(
        outFactory,
      )
  }
}

data class CursorRuleGenerationRequest(
  val cursorRuleDir: DirectoryCursorRules,
  val ruleName: String,
  val noteId: List<String>,
)

class CursorRulesModifierImpl(
  outFactory: OutFactory,
) : CursorRulesModifier {
  // This class is a placeholder for future implementations.
  // Currently, it does not contain any methods or properties.
  override suspend fun go(): List<File> {
    val touchedFiles = mutableListOf<File>()

    val ruleFromHierarchyCreator = RuleFromHierarchyCreator.standard()

    touchedFiles.addAll(
      ruleFromHierarchyCreator.create(
        CURSOR_RULE_GENERATION_CONFIG,
      ),
    )

    touchedFiles.addAll(SymlinkCreatorForCursorRules.standard().createSymlinks())
    touchedFiles.addAll(DeadSymlinkCleaner.standard().cleanDeadCursorRulesSymlinks())

    return touchedFiles
  }
}

suspend fun main(args: Array<String>) {
  val cursorRulesModifier = CursorRulesModifier.standard()
  cursorRulesModifier.go()

  exitProcess(0)
}
