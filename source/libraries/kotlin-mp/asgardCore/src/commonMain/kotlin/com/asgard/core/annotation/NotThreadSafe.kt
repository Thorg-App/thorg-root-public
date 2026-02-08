package com.asgard.core.annotation

/**
 * Annotation to indicate that this class is not envisioned to be thread safe.
 *
 * Note just because a class lacks this annotation does NOT mean it is thread safe.
 *
 * ### Why this annotation?
 * - show that this class is not envisioned to be thread safe. And hence, be able to take
 *   this class out of analyzers that look for classes using mutable data without
 *   thread safety in place.
 * - spot out the usages of this class to ensure the classes that use it are thread safe,
 *   and marked with [[ThreadSafe]].
 *
 * ### Use cases of not making class thread safe:
 * Use case: there are times when it makes sense to take mutex at higher level than
 * the class that we are dealing with immediately.
 * */
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class NotThreadSafe(
  val whyNotThreadSafe: String = "",
)
