package com.thorg.devCli.internal.util.code.kotlin

import com.asgard.core.file.File
import kotlin.reflect.KClass

class KotlinCodeFileAnalyzed(
  val kotlinFile: KotlinCodeFile,
  val issues: List<KotlinCodeIssue>,
) {
  val file = kotlinFile.file

  fun println() {
    println("File: ${file.path}")
    issues.forEach {
      println(" - Issue: ${it.issueType.description}")
    }
  }
}

class KotlinCodeFile(
  val file: File,
) {
  val fileContent by lazy { file.readText() }

  val isNotTestFile: Boolean
    get() = isTestFile.not()

  val isTestFile: Boolean by lazy {
    file.path.contains("/jvmTest/") ||
      file.path.contains("/commonTest/") ||
      file.path.contains("/iosTest/")
  }

  fun analyze(): KotlinCodeFileAnalyzed {
    val issues = mutableListOf<KotlinCodeIssue>()

    if (doesHaveMismatchOfExceptionAndCancellationExceptionCatches()) {
      issues.add(KotlinCodeIssue(KotlinCodeIssue.IssueType.MISMATCH_OF_EXCEPTION_AND_CANCELLATION_EXCEPTION_CATCHES))
    }

    return KotlinCodeFileAnalyzed(this, issues)
  }

  fun doesHaveMismatchOfExceptionAndCancellationExceptionCatches(): Boolean {
    val countOfExceptionCatches = countCatchesWithException()
    val countOfCancellationExceptionCatches = countCatchesWithCancellationException()

    return countOfExceptionCatches != countOfCancellationExceptionCatches
  }

  fun countCatchesWithException(): Int = countOccurrencesOfExceptionCatch(Exception::class)

  fun countCatchesWithCancellationException(): Int = countOccurrencesOfExceptionCatch(kotlinx.coroutines.CancellationException::class)

  private fun countOccurrencesOfExceptionCatch(clazz: KClass<*>): Int {
    val exceptionSimpleName = clazz.simpleName
    return countOccurrences("catch.*:\\s*$exceptionSimpleName\\s*\\)")
  }

  private fun countOccurrences(pattern: String): Int = pattern.toRegex().findAll(fileContent).count()
}
