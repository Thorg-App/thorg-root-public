package com.asgard.core.annotation

/** Annotation for methods that should be called from init only block.
 *
 *  When method is annotated with this. It is expected to be:
 *  - private.
 *  - called only on initialization of a class.
 *  */
@Target(
  AnnotationTarget.FUNCTION,
)
@Retention(AnnotationRetention.SOURCE)
annotation class InitOnly
