package com.thorg.devCli

import com.asgard.core.annotation.AnchorPoint
import com.thorg.devCli.internal.env.ThorgDirectory
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.CursorRuleGenerationRequest

object DevConfiguration {
  @AnchorPoint("anchor_point.q7NYrbZn1UjlOLkkbrW9wbK2")
  val CROSS_LANGUAGE_RULES_HIERARCHY_NOTE_ID: String = "anut9nndxnvmtyascjz5kjp"

  /**
   * Configuration for generating cursor rules from markdown notes.
   * */
  val CURSOR_RULE_GENERATION_CONFIG =
    listOf(
      @AnchorPoint("anchor_point.GzsfbCUWXSnF3XhCuLBYprPf")
      CursorRuleGenerationRequest(
        ThorgDirectory.cursorRules().forThorgRoot(),
        "kotlin_common.generated.kt.mdc",
        listOf(
          "mii8oen45engxrxkav8bfqq",
          CROSS_LANGUAGE_RULES_HIERARCHY_NOTE_ID,
        ),
      ),
      CursorRuleGenerationRequest(
        ThorgDirectory.cursorRules().forThorgRoot(),
        "kotlin_testing.generated.kt.mdc",
        listOf("9cuuasa6bbbli2w5fkibncm"),
      ),
      @AnchorPoint("anchor_point.hgMlKo0eAv9ZXnxb8eCxL9KH")
      CursorRuleGenerationRequest(
        ThorgDirectory.cursorRules().forVSCodePlugin(),
        "typescript_common.generated.ts.mdc",
        listOf(
          "r5m3uc6u3bgii7z51jf513a",
          CROSS_LANGUAGE_RULES_HIERARCHY_NOTE_ID,
        ),
      ),
      @AnchorPoint("anchor_point.LGr6r6hG4Zi5qkrcftPzkf8e")
      CursorRuleGenerationRequest(
        ThorgDirectory.cursorRules().forVSCodePlugin(),
        "typescript_react.generated.tsx.mdc",
        listOf(
          "vo21cqkmea3oest96cgfrbk",
        ),
      ),
    )
  val NAMES_OF_THORG_ROOT_RULES_THAT_ARE_SYMLINKED_TO_VSCODE_PLUGIN =
    setOf(
      "thorg_description.mdc",
    )
}
