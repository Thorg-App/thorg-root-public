package com.asgard.core.lifecycle

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay

class AsgardCloseableExtensionsTest :
  DescribeSpec({

    describe("AsgardCloseable.use extension function") {

      describe("GIVEN a closeable resource") {

        describe("WHEN block executes successfully") {
          it("THEN should close resource and return block result") {
            // Arrange
            var closeInvoked = false
            val testResource =
              object : AsgardCloseable {
                override suspend fun close() {
                  closeInvoked = true
                }
              }
            val expectedResult = "Success"

            // Act
            val result =
              testResource.use { resource ->
                resource shouldBe testResource // Verify correct resource is passed
                expectedResult
              }

            // Assert
            result shouldBe expectedResult
            closeInvoked shouldBe true
          }
        }

        describe("WHEN block throws exception") {
          it("THEN should still close resource and rethrow exception") {
            // Arrange
            var closeInvoked = false
            val testResource =
              object : AsgardCloseable {
                override suspend fun close() {
                  closeInvoked = true
                }
              }
            val testException = RuntimeException("Block failed")

            // Act & Assert
            val thrownException =
              shouldThrow<RuntimeException> {
                testResource.use {
                  throw testException
                }
              }

            thrownException shouldBe testException
            closeInvoked shouldBe true
          }
        }

        describe("WHEN close throws exception and block succeeds") {
          it("THEN should throw close exception") {
            // Arrange
            val closeException = RuntimeException("Close failed")
            val testResource =
              object : AsgardCloseable {
                override suspend fun close(): Unit = throw closeException
              }

            // Act & Assert
            val thrownException =
              shouldThrow<RuntimeException> {
                testResource.use {
                  "Success"
                }
              }

            thrownException shouldBe closeException
          }
        }

        describe("WHEN both block and close throw exceptions") {
          it("THEN should throw block exception with close exception suppressed") {
            // Arrange
            val blockException = RuntimeException("Block failed")
            val closeException = RuntimeException("Close failed")
            val testResource =
              object : AsgardCloseable {
                override suspend fun close(): Unit = throw closeException
              }

            // Act & Assert
            val thrownException =
              shouldThrow<RuntimeException> {
                testResource.use {
                  throw blockException
                }
              }

            thrownException shouldBe blockException
            thrownException.suppressedExceptions shouldContain closeException
          }
        }

        describe("WHEN resource is passed to block") {
          it("THEN should pass the correct resource instance") {
            // Arrange
            var passedResource: AsgardCloseable? = null
            val testResource =
              object : AsgardCloseable {
                override suspend fun close() {
                  // Nothing to do
                }
              }

            // Act
            testResource.use { resource ->
              passedResource = resource
            }

            // Assert
            passedResource shouldBe testResource
          }
        }

        describe("WHEN used with suspend functions") {
          it("THEN should support suspend operations in block") {
            // Arrange
            var operationCompleted = false
            var closeInvoked = false
            val testResource =
              object : AsgardCloseable {
                override suspend fun close() {
                  delay(10) // Simulate async close
                  closeInvoked = true
                }
              }

            // Act
            val result =
              testResource.use { resource ->
                delay(10) // Simulate async operation
                operationCompleted = true
                "Async result"
              }

            // Assert
            result shouldBe "Async result"
            operationCompleted shouldBe true
            closeInvoked shouldBe true
          }
        }

        describe("WHEN close is called multiple times") {
          it("THEN should only be invoked once via use") {
            // Arrange
            var closeCount = 0
            val testResource =
              object : AsgardCloseable {
                override suspend fun close() {
                  closeCount++
                }
              }

            // Act
            testResource.use {
              // Do something
            }

            // Assert
            closeCount shouldBe 1
          }
        }

        describe("WHEN resource state is mutated in block") {
          it("THEN should reflect changes before close") {
            // Arrange
            class TestResource : AsgardCloseable {
              var state = "initial"
              var stateAtClose = ""

              override suspend fun close() {
                stateAtClose = state
              }
            }

            val testResource = TestResource()

            // Act
            testResource.use { resource ->
              resource.state = "modified"
            }

            // Assert
            testResource.state shouldBe "modified"
            testResource.stateAtClose shouldBe "modified"
          }
        }
      }
    }
  })
