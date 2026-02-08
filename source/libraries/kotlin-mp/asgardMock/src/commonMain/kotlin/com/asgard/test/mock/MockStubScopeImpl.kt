package com.asgard.test.mock

/**
 * Platform-independent mock scope wrapper to support `return` infix function. In mockK, `returns` is a
 * function defined directly on the MockStubScope class, which should not be exposed to higher-level classes in
 * `asgardMock`.
 */
interface MockStubScope<T> {
  infix fun returns(value: T)

  infix fun answers(answer: MockAnswerScopeAs<T>.(CallAs) -> T): AdditionalAnswerScopeAs<T>

  infix fun throws(ex: Throwable)
}
