package com.asgard.core.util

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardVerifyException
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.atomicfu.atomic
import org.junit.jupiter.api.assertThrows

class VerifyKtTest :
  DescribeSpec({

    describe("verifyInNonRelease() tests") {
      if (AsgardEnvironment.buildType.isNonRelease) {
        it("should throw exception if condition is false") {
          val condition = false
          val message = "Hello, World!"
          val values = listOf(Val("hi.txt", ValType.FILE_NAME))
          val exception =
            assertThrows<AsgardVerifyException> {
              verifyInNonRelease(
                { condition },
                { MessageWithValues(message, *values.toTypedArray()) },
              )
            }
          exception.message shouldContain message
          exception.values shouldBe values
        }

        it("should not throw exception if condition is true") {
          verifyInNonRelease(
            { true },
            { MessageWithValues("Hello, World!") },
          )
        }
      } else {
        it("should not throw exception if condition is false") {
          verifyInNonRelease(
            { false },
            { MessageWithValues("Hello, World!") },
          )
        }

        it("should not throw exception if condition is true") {
          verifyInNonRelease(
            { true },
            { MessageWithValues("Hello, World!") },
          )
        }

        it("should not evaluate condition") {
          val evalCounter = atomic(0)

          verifyInNonRelease(
            {
              evalCounter.incrementAndGet()
              true
            },
            { MessageWithValues("Hello, World!") },
          )

          evalCounter.value shouldBe 0
        }
      }
    }

    describe("verify() tests") {
      it("should throw exception if condition is false") {
        val condition = false
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        val exception =
          assertThrows<AsgardVerifyException> {
            verify(condition) {
              MessageWithValues(message, *values.toTypedArray())
            }
          }
        exception.message shouldContain message
        exception.values shouldBe values
      }

      it("should not throw exception if condition is true") {
        val condition = true
        val message = "Hello, World!"
        val values = listOf(Val("hi.txt", ValType.FILE_NAME))
        verify(condition) {
          MessageWithValues(message, *values.toTypedArray())
        }
      }
    }

    describe("verifyTmp() tests") {
      it("should throw exception if condition is false") {
        val condition = false
        val message = "Hello, World!"
        val exception =
          assertThrows<AsgardVerifyException> {
            verifyTmp(condition) {
              message
            }
          }
        exception.message shouldContain message
      }

      it("should not throw exception if condition is true") {
        val condition = true
        val message = "Hello, World!"
        verifyTmp(condition) {
          message
        }
      }
    }
  })
