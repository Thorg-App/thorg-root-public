package com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.DevConfiguration.NAMES_OF_THORG_ROOT_RULES_THAT_ARE_SYMLINKED_TO_VSCODE_PLUGIN
import com.thorg.devCli.internal.env.ThorgDirectory
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.io.path.absolutePathString

interface SymlinkCreatorForCursorRules {
  suspend fun createSymlinks(): List<File>

  companion object {
    fun standard(outFactory: OutFactory = DevCliFactory.outFactory): SymlinkCreatorForCursorRules =
      SymlinkCreatorForCursorRulesImpl(outFactory)
  }
}

private class SymlinkCreatorForCursorRulesImpl(
  outFactory: OutFactory,
) : SymlinkCreatorForCursorRules {
  val out = outFactory.getOutForClass(SymlinkCreatorForCursorRulesImpl::class)

  override suspend fun createSymlinks(): List<File> =
    listOf(
      symlinksForDirectoriesOfFullSuiteOfRules(),
      symlinksForVSCodePlugin(),
    ).flatten()

  private fun symlinksForVSCodePlugin(): MutableList<File> {
    val sourceDir = ThorgDirectory.cursorRules().forThorgRoot()
    val targetDir = ThorgDirectory.cursorRules().forVSCodePlugin()

    val linksCreated = mutableListOf<File>()

    NAMES_OF_THORG_ROOT_RULES_THAT_ARE_SYMLINKED_TO_VSCODE_PLUGIN.forEach {
      sourceDir.resolve(it).verifyExists(
        "We expected the rule file [$it] to exist in the source directory [$sourceDir]",
      )
    }

    sourceDir
      .listFiles()
      .filter {
        NAMES_OF_THORG_ROOT_RULES_THAT_ARE_SYMLINKED_TO_VSCODE_PLUGIN.contains(it.name)
      }.forEach { sourceRuleFile ->
        linksCreated.add(sourceRuleFile.createSymlinkIn(targetDir))
      }

    return linksCreated
  }

  private suspend fun symlinksForDirectoriesOfFullSuiteOfRules(): MutableList<File> {
    out.info("Creating symlinks for cursor rules for directories that are getting the full suite of rules...")

    val sourceDir = ThorgDirectory.cursorRules().forThorgRoot()
    val targetDirs =
      listOf(
        ThorgDirectory.cursorRules().forKotlinMpRoot(),
        ThorgDirectory.cursorRules().forKotlinJvmRoot(),
      )

    val linksCreated = mutableListOf<File>()

    sourceDir.listFiles().forEach { sourceRuleFile ->
      targetDirs.forEach { targetDir ->
        linksCreated.add(sourceRuleFile.createSymlinkIn(targetDir))
      }
    }

    return linksCreated
  }
}

fun File.createSymlinkIn(directory: Directory): File {
  val source = Paths.get(this.absoluteNormalizedPathStr)
  val link = Paths.get(directory.absoluteNormalizedPathStr, this.name)

  // Delete existing link if it exists
  if (Files.exists(link)) {
    if (Files.isSymbolicLink(link)) {
      Files.delete(link)
    } else {
      throw IllegalStateException(
        "Cannot create symlink at $link: a non-symlink file already exists",
      )
    }
  }

  // Create the symlink
  Files.createSymbolicLink(link, source)

  return file(link.absolutePathString())
}

/** Here for dev purposes, is NOT shell wrapped. */
suspend fun main(args: Array<String>) {
  SymlinkCreatorForCursorRules.standard().createSymlinks()
}
