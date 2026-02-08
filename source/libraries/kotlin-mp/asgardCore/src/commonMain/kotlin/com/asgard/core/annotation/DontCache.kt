package com.asgard.core.annotation

/**
 * Indicates that data from the annotated object should not be cached
 * and should instead be retrieved on each usage.
 *
 * This annotation helps prevent stale data issues by signalling to consumers to
 * always pull fresh values directly from the source object. It's particularly
 * useful for objects that may change state during runtime.
 *
 * Main use case: configuration objects.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class DontCache(
  val whyDontCache: String = "",
)
