package com.asgard.core.annotation

/**
 * UnderMutex is a documentation aid annotation, for PRIVATE functions that are
 * running within a mutex lock. Or implementation classes that are fully running
 * under mutex.
 *
 * ### Use case
*  Is to make it easier to ensure that the functions are running within
 * the context of mutex that we expect, example
 *
 * ```
 * foo1: lock.withLock { foo2() }
 * foo2: @UnderMutex fun foo2() { foo3() }
 * foo3: @UnderMutex fun foo3() { foo4() }
 * ```
 *
 * Now when we want to make sure that foo4 is running within the mutex lock
 * we can go back up to foo3 and see that it is annotated with @UnderMutex
 * rather than retracing our steps and keeping all the functions that trace
 * up to foo1 in our head.
 *
 * ### How to use:
 * Since we add mutex object (reference object) into the annotation as a field the pattern
 * that we should follow when we use this annotation is adding the following into the
 * KDoc of the function that is annotated with this annotation
 *
 * ```kdoc
 * [UnderMutex]: [<fieldNameOfMutexObject>]
 * ```
 * */
@Target(
  AnnotationTarget.FUNCTION,
  AnnotationTarget.CLASS,
)
annotation class UnderMutex
