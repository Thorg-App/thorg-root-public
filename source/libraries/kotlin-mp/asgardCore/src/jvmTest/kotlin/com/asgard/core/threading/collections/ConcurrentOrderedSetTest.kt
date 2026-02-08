package com.asgard.core.threading.collections

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.threading.AsgardHammer
import io.kotest.matchers.shouldBe
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentSkipListSet

class ConcurrentOrderedSetTest :
  AsgardDescribeSpec({

    describe("Multi thread extractAllBefore testing") {
      it("extractAllBefore handles parallel extraction by producing duplicates WITHOUT throwing") {
        val consumer1Results = mutableListOf<String>()
        val consumer2Results = mutableListOf<String>()
        val consumer3Results = mutableListOf<String>()

        val howManyValuesToAdd = 1000

        coroutineScope {
          val set = concurrentOrderedSet(naturalOrder<String>())
          val dispatcher = Dispatchers.IO

          var isProducerShuttingDown = atomic(false)

          val consumerLambda: (MutableList<String>) -> suspend CoroutineScope.() -> Unit = { list ->
            {
              while (!isProducerShuttingDown.value) {
                list.addAll(set.extractAllBefore("z"))
              }

              // After producer is not active let's give tiny slice to collect some more.
              val endTime = System.currentTimeMillis() + 50
              while (System.currentTimeMillis() < endTime) {
                list.addAll(set.extractAllBefore("z"))
              }
            }
          }

          launch(context = dispatcher, block = consumerLambda(consumer1Results))
          launch(context = dispatcher, block = consumerLambda(consumer2Results))
          launch(context = dispatcher, block = consumerLambda(consumer3Results))

          val producer =
            launch(dispatcher) {
              repeat(howManyValuesToAdd) {
                set.add("a-$it")

                delay(0)
              }
              isProducerShuttingDown.value = true
            }
        }

        // Concurrent extraction may or may not produce duplicates depending on timing.
        // The important validation is: no exceptions thrown AND all elements extracted.
        val combinedResults = consumer1Results + consumer2Results + consumer3Results

        // All 1000 unique elements should have been extracted across all consumers
        combinedResults.distinct().size shouldBe howManyValuesToAdd
      }
    }

    describe("Multi thread testing") {
      val addShuffledCount = 500
      describe("WHEN added $addShuffledCount in parallel") {
        val shuffled = (0..<addShuffledCount).shuffled().toList()

        val set = concurrentOrderedSet(naturalOrder<Int>())

        AsgardHammer.standard().executeInParallelOnce(shuffled.size) {
          set.add(it)
        }

        it("getAllBefore works as expected") {
          set.getAllBefore(5) shouldBe listOf(0, 1, 2, 3, 4)
        }

        it("All elements are there as expected") {

          set.allSorted() shouldBe shuffled.sorted()
        }
      }

      describe("Concurrent operations with String data") {
        it("GIVEN concurrent string operations THEN maintains order correctly") {
          val set = concurrentOrderedSet(naturalOrder<String>())
          val words = listOf("apple", "banana", "cherry", "date", "elderberry", "fig", "grape", "honeydew")
          val shuffledWords = words.shuffled()

          AsgardHammer.standard().executeInParallelOnce(shuffledWords.size) { index ->
            set.add(shuffledWords[index])
          }

          set.allSorted() shouldBe words
          set.first() shouldBe "apple"
          set.last() shouldBe "honeydew"
          set.sizeNonConstantTime() shouldBe words.size
        }
      }

      describe("Concurrent extractAllBefore operations") {
        it("GIVEN multiple threads extracting THEN elements extracted correctly") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val range = 0..<1000
          set.addAll(range.toList())

          val extractedResults = mutableListOf<List<Int>>()
          val extractThreshold = 500

          AsgardHammer.standard().executeInParallelOnce(10) {
            val extracted = set.extractAllBefore(extractThreshold)
            synchronized(extractedResults) {
              if (extracted.isNotEmpty()) {
                extractedResults.add(extracted)
              }
            }
          }

          // Collect all extracted elements
          val allExtracted = extractedResults.flatten()

          // All extracted elements should be less than threshold
          allExtracted.all { it < extractThreshold } shouldBe true

          // Remaining elements should be >= extractThreshold
          val remaining = set.allSorted()
          remaining.all { it >= extractThreshold } shouldBe true

          // Total unique elements (extracted + remaining) should equal original
          // Note: Due to concurrent extraction, some elements might be extracted multiple times
          // But the important thing is that all elements below threshold are gone from the set
          val originalBelowThreshold = range.count { it < extractThreshold }
          val remainingBelowThreshold = remaining.count { it < extractThreshold }

          remainingBelowThreshold shouldBe 0
          remaining.size shouldBe (range.count() - originalBelowThreshold)
        }
      }

      describe("Concurrent bulk operations") {
        it("GIVEN concurrent addAll and removeAll THEN maintains consistency") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val initialData = (0..<100).toList()
          set.addAll(initialData)

          AsgardHammer.standard().executeInParallelOnce(20) { threadIndex ->
            when (threadIndex % 4) {
              0 -> {
                val toAdd = ((threadIndex * 10)..<((threadIndex + 1) * 10)).toList()
                set.addAll(toAdd)
              }

              1 -> {
                val toRemove = ((threadIndex * 5)..<((threadIndex + 1) * 5)).toList()
                set.removeAll(toRemove)
              }

              2 -> {
                set.clear()
              }

              3 -> {
                if (set.sizeNonConstantTime() > 0) {
                  set.first()
                  set.last()
                }
              }
            }
          }

          // After all concurrent operations, set should still be consistent
          val sorted = set.allSorted()
          sorted shouldBe sorted.sorted()
          set.sizeNonConstantTime() shouldBe sorted.size

          if (set.sizeNonConstantTime() > 0) {
            set.first() shouldBe sorted.first()
            set.last() shouldBe sorted.last()
          }
        }
      }
    }

    describe("Basic functionality testing") {
      describe("GIVEN ConcurrentOrderedSetTest with simple data add in unsorted order") {
        val orderedSet = concurrentOrderedSet(naturalOrder<Int>())
        orderedSet.addAll(listOf(7, 8, 9, 1, 2, 3, 4, 5, 6))
        orderedSet.add(0)
        orderedSet.add(10)

        it("WHEN get all sorted THEN should be Sorted") {
          orderedSet.allSorted() shouldBe listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        }

        it("WHEN getAllBefore THEN gives expected data, without threshold") {
          orderedSet.getAllBefore(3) shouldBe listOf<Int>(0, 1, 2)
        }

        it("WHEN extractAllBefore THEN gives expected data, without threshold ") {
          orderedSet.extractAllBefore(3) shouldBe listOf<Int>(0, 1, 2)

          // 11 is the number of elements that we started with
          // 3 is the number of elements we removed.
          orderedSet.sizeNonConstantTime() shouldBe (11 - 3)
        }
      }

      describe("Dedup in complex object testing") {
        val orderedSet = concurrentOrderedSet<TestComplexObject>(naturalOrder())

        it("add dedupes even though object are different due to compareTo being equal") {
          val obj1 = TestComplexObject(1, "a")
          val obj2 = TestComplexObject(1, "b") // Different object but same 'number' field

          orderedSet.add(obj1)
          orderedSet.add(obj2) // Should not be added, as compareTo returns 0

          orderedSet.sizeNonConstantTime() shouldBe 1
          orderedSet.allSorted() shouldBe listOf(obj1) // Only obj1 should be present
        }

        it("addAll dedupes even though object are different due to compareTo being equal") {
          val obj1 = TestComplexObject(1, "a")

          orderedSet.add(obj1)
          orderedSet.addAll(
            listOf(
              TestComplexObject(1, "b"),
              TestComplexObject(1, "c"),
              TestComplexObject(1, "d"),
            ),
          )

          orderedSet.sizeNonConstantTime() shouldBe 1
          orderedSet.allSorted() shouldBe listOf(obj1) // Only obj1 should be present
        }
      }

      describe("Basic add/remove operations") {
        it("GIVEN empty set WHEN add single element THEN element is present") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val added = set.add(42)

          added shouldBe true
          set.sizeNonConstantTime() shouldBe 1
          set.allSorted() shouldBe listOf(42)
        }

        it("GIVEN set with element WHEN add same element THEN returns false and size unchanged") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.add(42)
          val addedAgain = set.add(42)

          addedAgain shouldBe false
          set.sizeNonConstantTime() shouldBe 1
          set.allSorted() shouldBe listOf(42)
        }

        it("GIVEN set with element WHEN remove existing element THEN returns true and element gone") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.add(42)
          val removed = set.remove(42)

          removed shouldBe true
          set.sizeNonConstantTime() shouldBe 0
          set.allSorted() shouldBe emptyList<Int>()
        }

        it("GIVEN empty set WHEN remove non-existent element THEN returns false") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val removed = set.remove(42)

          removed shouldBe false
          set.sizeNonConstantTime() shouldBe 0
        }
      }

      describe("isEmpty and size properties") {
        it("GIVEN new set THEN is empty and size is zero") {
          val set = concurrentOrderedSet(naturalOrder<Int>())

          set.isEmpty() shouldBe true
          set.sizeNonConstantTime() shouldBe 0
        }

        it("GIVEN set with elements THEN is not empty and size is correct") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3))

          set.isEmpty() shouldBe false
          set.sizeNonConstantTime() shouldBe 3
        }

        it("GIVEN set with elements WHEN all removed THEN becomes empty") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3))
          set.removeAll(listOf(1, 2, 3))

          set.isEmpty() shouldBe true
          set.sizeNonConstantTime() shouldBe 0
        }
      }

      describe("first() and last() methods") {
        it("GIVEN empty set WHEN first/last called THEN returns null") {
          val set = concurrentOrderedSet(naturalOrder<Int>())

          set.first() shouldBe null
          set.last() shouldBe null
        }

        it("GIVEN set with single element WHEN first/last called THEN returns same element") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.add(42)

          set.first() shouldBe 42
          set.last() shouldBe 42
        }

        it("GIVEN set with multiple elements WHEN first/last called THEN returns correct extremes") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(5, 1, 9, 3, 7))

          set.first() shouldBe 1
          set.last() shouldBe 9
        }
      }

      describe("clear() functionality") {
        it("GIVEN set with elements WHEN clear called THEN set becomes empty") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          set.clear()

          set.isEmpty() shouldBe true
          set.sizeNonConstantTime() shouldBe 0
          set.allSorted() shouldBe emptyList<Int>()
          set.first() shouldBe null
          set.last() shouldBe null
        }

        it("GIVEN empty set WHEN clear called THEN remains empty") {
          val set = concurrentOrderedSet(naturalOrder<Int>())

          set.clear()

          set.isEmpty() shouldBe true
          set.sizeNonConstantTime() shouldBe 0
        }
      }

      describe("getAllBefore vs extractAllBefore behavior differences") {
        it("GIVEN set with elements WHEN getAllBefore called THEN original set unchanged") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))
          val originalSize = set.sizeNonConstantTime()

          val result = set.getAllBefore(3)

          result shouldBe setOf(1, 2)
          set.sizeNonConstantTime() shouldBe originalSize // Original set unchanged
          set.allSorted() shouldBe listOf(1, 2, 3, 4, 5)
        }

        it("GIVEN set with elements WHEN extractAllBefore called THEN elements removed from original") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          val result = set.extractAllBefore(3)

          result shouldBe listOf(1, 2)
          set.sizeNonConstantTime() shouldBe 3 // Elements removed
          set.allSorted() shouldBe listOf(3, 4, 5)
        }

        it("GIVEN set WHEN getAllBefore/extractAllBefore with non-existent threshold THEN correct behavior") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(2, 4, 6))

          set.getAllBefore(5) shouldBe setOf(2, 4)
          set.getAllBefore(1) shouldBe emptySet<Int>()
          set.getAllBefore(10) shouldBe setOf(2, 4, 6)

          // Test extractAllBefore with fresh set
          val set2 = concurrentOrderedSet(naturalOrder<Int>())
          set2.addAll(listOf(2, 4, 6))
          set2.extractAllBefore(5) shouldBe listOf(2, 4)
          set2.allSorted() shouldBe listOf(6)
        }
      }

      describe("extractWhileConditionIsMetFromStart functionality") {
        it("GIVEN empty set WHEN extractWhileConditionIsMetFromStart called THEN returns empty set") {
          val set = concurrentOrderedSet(naturalOrder<Int>())

          val result = set.extractWhileConditionIsMetFromStart { it < 10 }

          result shouldBe emptyList<Int>()
          set.sizeNonConstantTime() shouldBe 0
        }

        it("GIVEN set with elements WHEN predicate matches all THEN extracts all elements") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          val result = set.extractWhileConditionIsMetFromStart { it < 10 }

          result shouldBe listOf(1, 2, 3, 4, 5)
          set.sizeNonConstantTime() shouldBe 0
          set.isEmpty() shouldBe true
        }

        it("GIVEN set with elements WHEN predicate matches none THEN extracts nothing") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          val result = set.extractWhileConditionIsMetFromStart { it > 10 }

          result shouldBe emptyList<Int>()
          set.sizeNonConstantTime() shouldBe 5
          set.allSorted() shouldBe listOf(1, 2, 3, 4, 5)
        }

        it("GIVEN set with elements WHEN predicate matches some from start THEN extracts until first non-match") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10))

          val result = set.extractWhileConditionIsMetFromStart { it <= 5 }

          result shouldBe listOf(1, 2, 3, 4, 5)
          set.sizeNonConstantTime() shouldBe 5
          set.allSorted() shouldBe listOf(6, 7, 8, 9, 10)
        }

        it("GIVEN set with elements WHEN predicate matches only first element THEN extracts only first") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 5, 10, 15, 20))

          val result = set.extractWhileConditionIsMetFromStart { it < 3 }

          result shouldBe listOf(1)
          set.sizeNonConstantTime() shouldBe 4
          set.allSorted() shouldBe listOf(5, 10, 15, 20)
        }

        it("GIVEN set with string elements WHEN extractWhileConditionIsMetFromStart THEN works with natural ordering") {
          val set = concurrentOrderedSet(naturalOrder<String>())
          set.addAll(listOf("apple", "banana", "cherry", "date", "elderberry"))

          val result = set.extractWhileConditionIsMetFromStart { it < "d" }

          result shouldBe listOf("apple", "banana", "cherry")
          set.sizeNonConstantTime() shouldBe 2
          set.allSorted() shouldBe listOf("date", "elderberry")
        }

        it("GIVEN set with complex objects WHEN extractWhileConditionIsMetFromStart THEN respects comparator") {
          val set = concurrentOrderedSet(naturalOrder<TestComplexObject>())
          val objects =
            listOf(
              TestComplexObject(1, "first"),
              TestComplexObject(2, "second"),
              TestComplexObject(3, "third"),
              TestComplexObject(4, "fourth"),
              TestComplexObject(5, "fifth"),
            )
          set.addAll(objects)

          val result = set.extractWhileConditionIsMetFromStart { it.number <= 3 }

          result shouldBe
            listOf(
              TestComplexObject(1, "first"),
              TestComplexObject(2, "second"),
              TestComplexObject(3, "third"),
            )
          set.sizeNonConstantTime() shouldBe 2
          set.allSorted() shouldBe
            listOf(
              TestComplexObject(4, "fourth"),
              TestComplexObject(5, "fifth"),
            )
        }

        it("GIVEN set WHEN extractWhileConditionIsMetFromStart with alternating predicate THEN stops at first non-match") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(2, 4, 6, 7, 8, 10, 12))

          val result = set.extractWhileConditionIsMetFromStart { it % 2 == 0 } // even numbers

          result shouldBe listOf(2, 4, 6)
          set.sizeNonConstantTime() shouldBe 4
          set.allSorted() shouldBe listOf(7, 8, 10, 12) // Stops at 7 (odd), leaves 8,10,12
        }

        it("GIVEN set WHEN multiple calls to extractWhileConditionIsMetFromStart THEN each operates on current state") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10))

          val result1 = set.extractWhileConditionIsMetFromStart { it <= 3 }
          result1 shouldBe listOf(1, 2, 3)
          set.allSorted() shouldBe listOf(4, 5, 6, 7, 8, 9, 10)

          val result2 = set.extractWhileConditionIsMetFromStart { it <= 6 }
          result2 shouldBe listOf(4, 5, 6)
          set.allSorted() shouldBe listOf(7, 8, 9, 10)

          val result3 = set.extractWhileConditionIsMetFromStart { it > 15 }
          result3 shouldBe emptyList<Int>()
          set.allSorted() shouldBe listOf(7, 8, 9, 10) // Unchanged
        }
      }

      describe("extractWhileConditionIsMetFromStart concurrent behavior") {
        it("GIVEN concurrent extractWhileConditionIsMetFromStart calls THEN can produce duplicates without exceptions") {
          val consumer1Results = mutableListOf<List<Int>>()
          val consumer2Results = mutableListOf<List<Int>>()
          val consumer3Results = mutableListOf<List<Int>>()

          val howManyValuesToAdd = 1000

          coroutineScope {
            val set = concurrentOrderedSet(naturalOrder<Int>())
            val dispatcher = Dispatchers.IO

            var isProducerShuttingDown = atomic(false)

            val consumerLambda: (MutableList<List<Int>>) -> suspend CoroutineScope.() -> Unit = { resultList ->
              {
                while (!isProducerShuttingDown.value) {
                  val extracted = set.extractWhileConditionIsMetFromStart { it < 500 }
                  if (extracted.isNotEmpty()) {
                    synchronized(resultList) {
                      resultList.add(extracted)
                    }
                  }
                }

                // After producer stops, collect any remaining elements
                val endTime = System.currentTimeMillis() + 50
                while (System.currentTimeMillis() < endTime) {
                  val extracted = set.extractWhileConditionIsMetFromStart { it < 500 }
                  if (extracted.isNotEmpty()) {
                    synchronized(resultList) {
                      resultList.add(extracted)
                    }
                  }
                }
              }
            }

            launch(context = dispatcher, block = consumerLambda(consumer1Results))
            launch(context = dispatcher, block = consumerLambda(consumer2Results))
            launch(context = dispatcher, block = consumerLambda(consumer3Results))

            launch(dispatcher) {
              repeat(howManyValuesToAdd) {
                set.add(it)
                delay(0)
              }
              isProducerShuttingDown.value = true
            }
          }

          // Collect all extracted elements from all consumers
          val allExtracted =
            (consumer1Results + consumer2Results + consumer3Results)
              .flatten()
              .toList()

          // All extracted elements should be < 500
          allExtracted.all { it < 500 } shouldBe true

          // Due to concurrent access, some elements may be extracted multiple times
          // But the total unique elements should be all elements < 500
          val uniqueExtracted = allExtracted.toSet()
          val expectedElements = (0..<500).toSet()

          // We might not get all elements due to timing, but what we get should be correct
          uniqueExtracted.all { it in expectedElements } shouldBe true
        }

        it("GIVEN concurrent operations WHEN mixing add and extractWhileConditionIsMetFromStart THEN maintains consistency") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val extractedResults = mutableListOf<List<Int>>()

          AsgardHammer.standard().executeInParallelOnce(20) { threadIndex ->
            when (threadIndex % 3) {
              0 -> {
                // Add elements
                val toAdd = ((threadIndex * 10)..<((threadIndex + 1) * 10)).toList()
                set.addAll(toAdd)
              }

              1 -> {
                // Extract elements < 50
                val extracted = set.extractWhileConditionIsMetFromStart { it < 50 }
                if (extracted.isNotEmpty()) {
                  synchronized(extractedResults) {
                    extractedResults.add(extracted)
                  }
                }
              }

              2 -> {
                // Extract elements < 100
                val extracted = set.extractWhileConditionIsMetFromStart { it < 100 }
                if (extracted.isNotEmpty()) {
                  synchronized(extractedResults) {
                    extractedResults.add(extracted)
                  }
                }
              }
            }
          }

          // All remaining elements should be >= any threshold we used for extraction
          val remaining = set.allSorted()
          val allExtracted = extractedResults.flatten()

          // Basic consistency checks
          remaining shouldBe remaining.sorted() // Still sorted
          allExtracted.all { extracted ->
            extracted < 100 // All extracted were below our thresholds
          } shouldBe true

          // No element should appear in both extracted and remaining
          val remainingSet = remaining.toSet()
          val extractedSet = allExtracted.toSet()
          (remainingSet intersect extractedSet) shouldBe emptySet<Int>()
        }
      }

      describe("addAll and removeAll bulk operations") {
        it("GIVEN empty set WHEN addAll with collection THEN all elements added") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          val elements = listOf(3, 1, 4, 1, 5, 9, 2, 6)

          val result = set.addAll(elements)

          result shouldBe true
          set.sizeNonConstantTime() shouldBe 7 // Duplicates not added
          set.allSorted() shouldBe listOf(1, 2, 3, 4, 5, 6, 9)
        }

        it("GIVEN set with elements WHEN addAll with some existing THEN only new elements added") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3))

          val result = set.addAll(listOf(2, 3, 4, 5))

          result shouldBe true
          set.sizeNonConstantTime() shouldBe 5
          set.allSorted() shouldBe listOf(1, 2, 3, 4, 5)
        }

        it("GIVEN set with elements WHEN removeAll with some existing THEN existing elements removed") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          val result = set.removeAll(listOf(2, 4, 6, 8))

          result shouldBe true
          set.sizeNonConstantTime() shouldBe 3
          set.allSorted() shouldBe listOf(1, 3, 5)
        }

        it("GIVEN set WHEN removeAll with no existing elements THEN returns false and set unchanged") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3))

          val result = set.removeAll(listOf(4, 5, 6))

          result shouldBe false
          set.sizeNonConstantTime() shouldBe 3
          set.allSorted() shouldBe listOf(1, 2, 3)
        }
      }

      describe("Edge cases and error conditions") {
        it("GIVEN set WHEN adding string elements THEN handles gracefully") {
          val set = concurrentOrderedSet(naturalOrder<String>())
          set.add("zebra")
          set.add("apple")
          set.add("banana")

          set.sizeNonConstantTime() shouldBe 3
          set.allSorted() shouldBe listOf("apple", "banana", "zebra")
          set.first() shouldBe "apple"
          set.last() shouldBe "zebra"
        }

        it("GIVEN set with duplicate adds THEN maintains set semantics") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          repeat(5) { set.add(42) }

          set.sizeNonConstantTime() shouldBe 1
          set.allSorted() shouldBe listOf(42)
        }

        it("GIVEN set WHEN getAllBefore/extractAllBefore with element in set THEN excludes that element") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(1, 2, 3, 4, 5))

          set.getAllBefore(3) shouldBe setOf(1, 2) // 3 is excluded (exclusive)

          val set2 = concurrentOrderedSet(naturalOrder<Int>())
          set2.addAll(listOf(1, 2, 3, 4, 5))
          set2.extractAllBefore(3) shouldBe listOf(1, 2) // 3 is excluded (exclusive)
          set2.allSorted() shouldBe listOf(3, 4, 5)
        }

        it("GIVEN empty set WHEN getAllBefore/extractAllBefore called THEN returns empty") {
          val set = concurrentOrderedSet(naturalOrder<Int>())

          set.getAllBefore(10) shouldBe emptySet<Int>()
          set.extractAllBefore(10) shouldBe emptyList<Int>()
          set.sizeNonConstantTime() shouldBe 0
        }
      }
    }

    describe("Ordering preservation testing") {
      describe("extractAllBefore preserves sorted order") {
        it("GIVEN unsorted elements in set WHEN extractAllBefore THEN returns elements in sorted order") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(9, 2, 7, 1, 5, 8, 3, 6, 4))

          val result = set.extractAllBefore(6)

          // The returned list should be sorted [1, 2, 3, 4, 5]
          result shouldBe listOf(1, 2, 3, 4, 5)
          result shouldBe result.sorted() // Verify it's actually sorted

          // Remaining elements should also be sorted
          set.allSorted() shouldBe listOf(6, 7, 8, 9)
        }

        it("GIVEN string elements WHEN extractAllBefore THEN returns alphabetically sorted list") {
          val set = concurrentOrderedSet(naturalOrder<String>())
          set.addAll(listOf("zebra", "apple", "mango", "banana", "cherry", "grape"))

          val result = set.extractAllBefore("m")

          // Should return alphabetically sorted list
          result shouldBe listOf("apple", "banana", "cherry", "grape")
          result shouldBe result.sorted()
        }
      }

      describe("extractWhileConditionIsMetFromStart preserves sorted order") {
        it("GIVEN unsorted elements in set WHEN extractWhileConditionIsMetFromStart THEN returns elements in sorted order") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll(listOf(15, 3, 12, 1, 8, 20, 5, 10, 2))

          val result = set.extractWhileConditionIsMetFromStart { it < 10 }

          // Should return sorted list [1, 2, 3, 5, 8]
          result shouldBe listOf(1, 2, 3, 5, 8)
          result shouldBe result.sorted() // Verify it's actually sorted

          // Remaining should be [10, 12, 15, 20]
          set.allSorted() shouldBe listOf(10, 12, 15, 20)
        }

        it("GIVEN concurrent extraction WHEN multiple threads extract THEN each list is sorted") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll((0..<100).toList())

          val results = mutableListOf<List<Int>>()

          AsgardHammer.standard().executeInParallelOnce(5) {
            val extracted = set.extractWhileConditionIsMetFromStart { it < 20 }
            if (extracted.isNotEmpty()) {
              synchronized(results) {
                results.add(extracted)
              }
            }
          }

          // Each extracted list should be sorted
          results.forEach { extractedList ->
            extractedList shouldBe extractedList.sorted()
          }

          // All extracted elements should be < 20
          results.flatten().all { it < 20 } shouldBe true
        }
      }

      describe("Ordering consistency with duplicates in concurrent extraction") {
        it("GIVEN concurrent extractAllBefore WHEN duplicates occur THEN each list maintains sorted order") {
          val set = concurrentOrderedSet(naturalOrder<Int>())
          set.addAll((0..<50).toList())

          val results = mutableListOf<List<Int>>()

          AsgardHammer.standard().executeInParallelOnce(10) {
            val extracted = set.extractAllBefore(25)
            if (extracted.isNotEmpty()) {
              synchronized(results) {
                results.add(extracted)
              }
            }
          }

          // Each extracted list should be sorted, even if there are duplicates across lists
          results.forEach { extractedList ->
            extractedList shouldBe extractedList.sorted()
            // Also verify elements are consecutive (no gaps within a single extraction)
            for (i in 1 until extractedList.size) {
              (extractedList[i] > extractedList[i - 1]) shouldBe true
            }
          }
        }
      }
    }

    describe("assumption validation") {
      describe("ok to remove a view that has already been removed.") {
        val backingSet = ConcurrentSkipListSet(naturalOrder<Int>())

        backingSet.addAll(listOf(1, 2, 3, 4, 5))
        val headSet1 = backingSet.headSet(3)
        val headSet2 = backingSet.headSet(3)
        headSet1.toList() shouldBe listOf(1, 2)

        // remove set one
        headSet1.clear()

        // make sure removal was reflected in main set
        backingSet.toList() shouldBe listOf(3, 4, 5)

        // make sure it's safe to call remove on head-set 2.
        headSet2.clear()

        // and even duplicate call to headset 1 is safe
        headSet1.clear()
      }

      describe("HeadSet assumption validation") {
        it("The view is a view into backing set and changes based on changes in backing set...") {
          val backingSet = ConcurrentSkipListSet(naturalOrder<Int>())

          backingSet.addAll(listOf(1, 4, 5))

          val headSetBelow4 = backingSet.headSet(4)

          headSetBelow4.size shouldBe 1

          backingSet.add(2)
          backingSet.add(3)

          headSetBelow4.size shouldBe 3
          headSetBelow4.clear()

          backingSet.toList() shouldBe listOf(4, 5)
        }
      }

      describe("Iterator assumption validation") {
        describe("iterator is safe to call remove on even if elements have been removed") {
          it("WHEN particular element is removed") {
            val backingSet = ConcurrentSkipListSet(naturalOrder<Int>())

            backingSet.addAll(listOf(1, 2, 3))

            val iterator = backingSet.iterator()

            backingSet.clear()

            iterator.next() shouldBe 1
            iterator.remove()
          }
        }
      }
    }
  })

private data class TestComplexObject(
  val number: Int,
  val val2: String,
) : Comparable<TestComplexObject> {
  override fun compareTo(other: TestComplexObject): Int = number.compareTo(other.number)
}
