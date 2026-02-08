package com.asgard.core.annotation

/** For annotating code that is added as an extra layer of security. */
@Target(
  AnnotationTarget.FUNCTION,
  AnnotationTarget.CLASS,
  AnnotationTarget.FILE,
  AnnotationTarget.PROPERTY,
  AnnotationTarget.CONSTRUCTOR,
  AnnotationTarget.EXPRESSION,
)
@Retention(AnnotationRetention.SOURCE)
annotation class SecurityAddOn(
  val description: String,
)
