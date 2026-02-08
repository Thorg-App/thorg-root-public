package com.thorg.devCli.shellWrapped.postBuild.devGenerator

import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.shell.dataFromCode.ExposesDataFromCodeAsJson
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.CursorRulesModifier
import kotlin.system.exitProcess

/**
 * Responsible for generation of generated development related tooling
 *
 * Including:
 * - shell commands that are generated.
 * - Cursor rules.
 *
 * NOT responsible:
 * - for wrapping kotlin main functions with shell wrappers.*/
class PostBuildGenerator(
  val outFactory: OutFactory = DevCliFactory.outFactory,
) {
  private val out = outFactory.getOutForClass(PostBuildGenerator::class)

  suspend fun go(): MutableList<File> {
    out.info("Starting post build generation...")

    val touchedFiles = mutableListOf<File>()

    // Expose data for shell
    touchedFiles.addAll(ExposesDataFromCodeAsJson().go())

    // Cursor rule related.
    touchedFiles.addAll(CursorRulesModifier.standard(outFactory).go())

    return touchedFiles
  }
}

suspend fun main(args: Array<String>) {
  PostBuildGenerator().go()

  exitProcess(0)
}
