package com.thorg.devCli.shellWrapped.kotlin

import com.asgard.testTools.extensionMethods.openInIntellij
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.internal.util.code.CodeFileFinder.thorgKotlinCodeFiles

private class CheckForKnownKotlinIssuesMain

fun main(args: Array<String>) {
  val filesWithIssues =
    thorgKotlinCodeFiles()
      .filter { it.isNotTestFile }
      .map { it.analyze() }
      .filter { it.issues.isNotEmpty() }

  println("Found ${filesWithIssues.size} Kotlin files with known issues.")

  filesWithIssues
    .take(5)
    .forEach {
      it.println()
      it.file.openInIntellij(DevCliFactory.outFactory)
      println("Opened in IntelliJ: ${it.file.path}")
      println()
    }

  println("--------------------------------------------------------------------------------")
  println("DONE: Note only NON-test files are checked right now.")
}
