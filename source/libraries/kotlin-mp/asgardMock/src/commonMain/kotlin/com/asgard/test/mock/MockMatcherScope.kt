package com.asgard.test.mock

expect open class MockMatcherScope {
  inline fun <reified T : Any> match(noinline matcher: (T) -> Boolean): T

  inline fun <reified T : Any> capture(lst: CapturingSlotAs<T>): T

  inline fun <reified T : Any> capture(lst: MutableList<T>): T

  inline fun <reified T : Any> any(): T
}
