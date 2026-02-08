package com.asgard.core.annotation

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class NoAutomatedTests(
  val howToManuallyTest: String,
)
