package com.asgard.core.annotation

/**
 * Annotation to indicate that the annotated class is thread safe.
 * */
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class ThreadSafe(
  val whyThreadSafe: String = "",
  val whyThreadSafeByPattern: KnownThreadSafePattern = KnownThreadSafePattern.NOT_SET,
)

enum class KnownThreadSafePattern {
  NOT_SET,

  /** In this pattern we split up the class into 2 layers,
   *
   *  - 1st layer is the decorator layer, it just locks and calls the deeper layer.
   *  - 2nd layer is the deeper layer, it does the actual work, without having to worry about
   *    thread safety.
   *
   *  Related design pattern: [Decorator](https://refactoring.guru/design-patterns/decorator)*/
  PRIVATE_CLASS_HAS_LOCKING_DECORATOR,
}
