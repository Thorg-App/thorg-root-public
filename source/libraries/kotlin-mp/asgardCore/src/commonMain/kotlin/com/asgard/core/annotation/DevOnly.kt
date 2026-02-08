package com.asgard.core.annotation

/**
 * Annotation to be put on classes that are only meant to be used for
 * development purposes and should NOT be in the tree of production facing code.
 *
 * It's ok to use the code annotation with this in:
 * - Development server endpoints
 * - Test code
 *
 * It's NOT ok to use it in logic that powers production use cases.
 * */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class DevOnly
