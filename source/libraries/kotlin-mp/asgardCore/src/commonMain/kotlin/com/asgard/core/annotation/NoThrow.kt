package com.asgard.core.annotation

/**
 * This is for annotations of functions that are NOT going to throw regular exceptions.
 *
 * These methods SHOULD still throw:
 *  - Throwable (this represents world is crashing down scenarios like out of memory throwable)
 *  - CancellationException: this is a special type of exception that is part of
 *        [Cooperative Cancellation](http://www.glassthought.com/notes/3ha01u9931je002miy86vdo)
 *
 * WHEN method is annotated with this it should either have try catch like mechanism
 * of its own or call other safe methods that have try catch mechanisms already
 * and are annotated with [com.asgard.core.annotation.NoThrow]
 *
 * WHEN using this tag look at [com.asgard.core.threading.extensions.catching] and
 * [com.asgard.core.threading.extensions.catchingReturns] for writing cooperative
 * cancellation code that is low boilerplate.
 * */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class NoThrow
