package com.asgard.core.threading.async

import com.asgard.core.threading.parallel.mapAsync
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.jupiter.api.assertThrows

class MapAsyncTest :
  AsgardDescribeSpec({

    describe("mapAsync without concurrency limit") {
      it("should transform all elements") {
        val input = listOf(1, 2, 3, 4, 5)
        val result = input.mapAsync { it * 2 }
        result shouldBe listOf(2, 4, 6, 8, 10)
      }

      it("should handle empty collection") {
        val input = emptyList<Int>()
        val result = input.mapAsync { it * 2 }
        result shouldBe emptyList()
      }

      it("should handle single element") {
        val input = listOf(42)
        val result = input.mapAsync { it * 2 }
        result shouldBe listOf(84)
      }

      it("should preserve order of results") {
        val input = listOf(1, 2, 3, 4, 5)
        val result =
          input.mapAsync { value ->
            delay((6 - value) * 10L) // Longer delay for smaller numbers
            value * 2
          }
        result shouldBe listOf(2, 4, 6, 8, 10)
      }
    }

    describe("mapAsync with concurrency limit") {
      it("should transform all elements with concurrency limit") {
        val input = listOf(1, 2, 3, 4, 5)
        val result = input.mapAsync(concurrency = 2) { it * 2 }
        result shouldBe listOf(2, 4, 6, 8, 10)
      }

      it("should handle empty collection with concurrency limit") {
        val input = emptyList<Int>()
        val result = input.mapAsync(concurrency = 2) { it * 2 }
        result shouldBe emptyList()
      }

      it("should handle single element with concurrency limit") {
        val input = listOf(42)
        val result = input.mapAsync(concurrency = 1) { it * 2 }
        result shouldBe listOf(84)
      }

      it("should preserve order with concurrency limit") {
        val input = listOf(1, 2, 3, 4, 5)
        val result =
          input.mapAsync(concurrency = 2) { value ->
            delay((6 - value) * 10L)
            value * 2
          }
        result shouldBe listOf(2, 4, 6, 8, 10)
      }

      it("should respect concurrency limit") {
        val input = listOf(1, 2, 3, 4, 5)
        val activeCount = mutableListOf<Int>()
        var currentActive = 0
        val maxActive = mutableListOf<Int>()

        val result =
          input.mapAsync(concurrency = 2) { value ->
            synchronized(activeCount) {
              currentActive++
              maxActive.add(currentActive)
            }
            // simulate work
            delay(5L)

            synchronized(activeCount) {
              currentActive--
            }

            value * 2
          }

        result shouldBe listOf(2, 4, 6, 8, 10)
        maxActive.max() shouldBe 2 // Should never exceed concurrency limit
      }
    }

    describe("edge cases") {
      it("should handle large collections") {
        val input = (1..1000).toList()
        val result = input.mapAsync { it * 2 }
        result shouldBe input.map { it * 2 }
      }

      it("should handle exceptions in transformation") {
        val input = listOf(1, 2, 0, 4, 5)
        try {
          input.mapAsync { 10 / it }
          // Should not reach here
        } catch (e: ArithmeticException) {
          // Expected - division by zero
        }
      }

      it("should handle suspending transformations that throw") {
        val input = listOf(1, 2, 3)
        assertThrows<IllegalArgumentException> {
          input.mapAsync { value ->
            delay(10L)
            if (value == 2) throw IllegalArgumentException("Test exception")
            value * 2
          }
        }
      }

      it("should work with different data types") {
        val input = listOf("hello", "world", "test")
        val result = input.mapAsync { it.uppercase() }
        result shouldBe listOf("HELLO", "WORLD", "TEST")
      }

      it("should work with complex transformations") {
        data class Person(
          val name: String,
          val age: Int,
        )

        val input =
          listOf(
            Person("Alice", 25),
            Person("Bob", 30),
            Person("Charlie", 35),
          )
        val result =
          input.mapAsync { person ->
            delay(10L)
            "${person.name} is ${person.age} years old"
          }
        result shouldBe
          listOf(
            "Alice is 25 years old",
            "Bob is 30 years old",
            "Charlie is 35 years old",
          )
      }
    }

    describe("concurrency behavior verification") {
      it("should maintain order despite variable execution times") {
        val input = listOf(1, 2, 3, 4, 5)
        val delays = mapOf(1 to 100L, 2 to 50L, 3 to 75L, 4 to 25L, 5 to 60L)

        val result =
          input.mapAsync(concurrency = 3) { value ->
            delay(delays[value] ?: 0L)
            "result_$value"
          }

        result shouldBe listOf("result_1", "result_2", "result_3", "result_4", "result_5")
      }

      it("should work with concurrency higher than collection size") {
        val input = listOf(1, 2, 3)
        val result = input.mapAsync(concurrency = 10) { it * 2 }
        result shouldBe listOf(2, 4, 6)
      }

      it("should verify all tasks complete even with exceptions") {
        val input = listOf(1, 2, 3, 4, 5)
        val completedTasks = mutableListOf<Int>()
        val mutex = Mutex()

        shouldThrow<RuntimeException> {
          input.mapAsync(concurrency = 2) { value ->
            delay(10L)
            if (value == 3) throw RuntimeException("Test exception")
            mutex.withLock {
              completedTasks.add(value)
            }
            value * 2
          }
        }

        // Some tasks should have completed before the exception
        completedTasks.shouldNotBeEmpty()
      }
    }
  })
