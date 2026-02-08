package com.asgard.test.mock

import io.kotest.core.spec.style.DescribeSpec
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals

class MockerJVMTest :
  DescribeSpec({

    describe("MockerJVM class") {

      describe("mock function") {
        it("returns a mock object and that the mock works as expected") {
          val mock = mockImpl<TestInterface>(false)
          every { mock.testFunction() } returns "Mocked!"
          assertEquals("Mocked!", mock.testFunction())
        }
      }

      describe("every function") {
        it("sets up the behavior for a mock object correctly") {
          val mock = mockk<TestInterface>(relaxed = false)
          everyImpl {
            mock.testFunction()
          } returns "Mocked by MockerJVMTest"
          assertEquals("Mocked by MockerJVMTest", mock.testFunction())
        }
      }

      listOf(0, 1, 2).forEach { times ->

        describe("verify function with $times invocations") {
          it("correctly verifies the number of times a mock object's method is called") {
            val mock = mockk<TestInterface>(relaxed = true)
            every { mock.testFunction() } returns "Mocked!"

            // Call the function 'times' number of times
            repeat(times) {
              mock.testFunction()
            }

            verifyImpl({
              mock.testFunction()
            }, times = times)
          }
        }
      }

      describe("coEvery function") {
        it("sets up the behavior for a mock object correctly") {
          val mock = mockk<TestSuspendInterface>(relaxed = false)
          coEveryImpl {
            mock.testSuspendFunction()
          } returns "Mocked by MockerJVMTest"

          var result: String? = null
          runBlocking {
            result = mock.testSuspendFunction()
          }
          assertEquals("Mocked by MockerJVMTest", mock.testSuspendFunction())
        }
      }

      describe("coVerify function") {
        it("correctly verifies the number of times a mock object's method is called") {
          val mock = mockk<TestSuspendInterface>(relaxed = true)
          coEvery { mock.testSuspendFunction() } returns "Mocked!"

          // Call the function 'times' number of times
          repeat(2) {
            runBlocking {
              mock.testSuspendFunction()
            }
          }

          coVerifyImpl({
            mock.testSuspendFunction()
          }, times = 2)
        }
      }

      describe("mockKotlinClassesCrossPlatformImpl function") {
        it("mocks platform-specific classes with expected names") {
          val testFileString = "com.asgard.test.mock.TestExpectFunction"
          mockKotlinClassesCrossPlatformImpl(testFileString)

          every { testFunction() } returns "Mocked!"

          assertEquals("Mocked!", testFunction())
        }
      }
    }
  })
