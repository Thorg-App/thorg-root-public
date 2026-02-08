package com.asgard.core.annotation

/**
 * Annotate classes that expect a single instance per application and why.
 *
 * Put the WHY into the comments of the class using this annotation.
 *
 * ⚠️ This is documentation marker, it does NOT limit the creation of instances in the code.
 *    In the future we will be able to at least a linting check on this to see that there
 *    is only one constructor usage of this but for now just make sure to respect it.
 *
 * ⚠️️ Also note do not create factory methods for classes that are annotated with this
 *    so that we can add linter check based on constructor name. ⚠️
 *
 * [ExpectsSingleInstance]: <WHY>
 *
 * */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class ExpectsSingleInstance
