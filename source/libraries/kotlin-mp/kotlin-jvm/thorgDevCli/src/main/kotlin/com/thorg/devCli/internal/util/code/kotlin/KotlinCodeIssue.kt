package com.thorg.devCli.internal.util.code.kotlin

data class KotlinCodeIssue(
  val issueType: IssueType,
) {
  enum class IssueType(
    val description: String,
  ) {
    MISMATCH_OF_EXCEPTION_AND_CANCELLATION_EXCEPTION_CATCHES("Mismatch of Exception and CancellationException catches"),
  }
}
