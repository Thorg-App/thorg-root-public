package com.asgard.test.mock

import io.mockk.MockKMatcherScope

actual open class MockMatcherScope {
  var mockKMatcherScope: MockKMatcherScope

  constructor(mockKMatcherScope: MockKMatcherScope) {
    this.mockKMatcherScope = mockKMatcherScope
  }

  actual inline fun <reified T : Any> match(noinline matcher: (T) -> Boolean): T = mockKMatcherScope.match(matcher)

  actual inline fun <reified T : Any> capture(lst: CapturingSlotAs<T>): T = mockKMatcherScope.capture(lst.slot)

  actual inline fun <reified T : Any> capture(lst: MutableList<T>): T = mockKMatcherScope.capture(lst)

  actual inline fun <reified T : Any> any(): T = mockKMatcherScope.any()

  companion object {
    fun <T> bridgeToMockKMatcherScope(block: MockMatcherScope.() -> T): MockKMatcherScope.() -> T = { block(MockMatcherScope(this)) }

    fun <T> bridgeToMockKMatcherScope(block: suspend MockMatcherScope.() -> T): suspend MockKMatcherScope.() -> T =
      {
        block(MockMatcherScope(this))
      }
  }
}
