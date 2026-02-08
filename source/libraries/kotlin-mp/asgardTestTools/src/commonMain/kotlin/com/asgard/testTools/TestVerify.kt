package com.asgard.testTools

import com.asgard.testTools.exception.TestVerifyException

class TestVerify {
  // companion
  companion object {
    // should be equal
    fun shouldBeEqual(
      actual: Any?,
      expected: Any?,
    ) {
      if (actual != expected) {
        fail("Expected $actual to be equal to $expected")
      }
    }

    private fun fail(msg: String): Unit = throw TestVerifyException(msg)

    fun verify(
      expression: Boolean,
      failMsg: String,
    ) {
      if (!expression) {
        fail(failMsg)
      }
    }
  }
}
