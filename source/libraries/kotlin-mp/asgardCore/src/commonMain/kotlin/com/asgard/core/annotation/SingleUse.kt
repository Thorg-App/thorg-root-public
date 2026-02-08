package com.asgard.core.annotation

/**
 * Annotation to indicate objects that are single use and should not be reused.
 *
 * Also note just because an object lacks this annotation does not mean it is reusable.
 * However, usage of annotation allows more structured documentation of classes.
 * */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class SingleUse(
  val whySingleUse: String = "",
)
