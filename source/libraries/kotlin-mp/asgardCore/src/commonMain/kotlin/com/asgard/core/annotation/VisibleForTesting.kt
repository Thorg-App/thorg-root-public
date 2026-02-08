package com.asgard.core.annotation

/**
 * JetBrains visible for testing is giving compilation error.
 * */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class VisibleForTesting
