package com.asgard.core.threading

import com.asgard.core.threading.collections.MutableSynchronizedMapToList
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking

/**
 * Unit tests for [com.asgard.core.threading.collections.MutableSynchronizedMapToList] using kotest DescribeSpec style.
 */
class MutableSynchronizedMapToListTest :
  DescribeSpec({
    describe("MutableSynchronizedMapToList") {

      it("GIVEN a map with multiple keys WHEN checking size THEN the correct size is returned") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          map.addToList("key1", 1)
          map.addToList("key2", 2)
          map.addToList("key3", 3)
          // WHEN
          val size = map.size()
          // THEN
          size shouldBe 3
        }
      }

      it("GIVEN an empty map WHEN checking size THEN the size is zero") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          // WHEN
          val size = map.size()
          // THEN
          size shouldBe 0
        }
      }

      it("GIVEN a map with multiple keys WHEN retrieving values THEN all values are returned") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          map.addToList("key1", 1)
          map.addToList("key2", 2)
          map.addToList("key3", 3)
          // WHEN
          val values = map.values()
          // THEN
          values shouldContainExactly listOf(listOf(1), listOf(2), listOf(3))
        }
      }

      it("GIVEN an empty map WHEN retrieving values THEN an empty collection is returned") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          // WHEN
          val values = map.values()
          // THEN
          values shouldBe emptyList()
        }
      }

      it("GIVEN an empty map WHEN adding a value to a new key THEN the value is retrievable") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          // WHEN
          map.addToList("key1", 100)
          // THEN
          map.get("key1") shouldBe listOf(100)
        }
      }

      it("GIVEN a map with a key WHEN adding multiple values THEN the values are appended correctly") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          // WHEN
          map.addToList("key1", 1)
          map.addToList("key1", 2)
          map.addToList("key1", 3)
          // THEN
          map.get("key1") shouldContainExactly listOf(1, 2, 3)
        }
      }

      it("GIVEN a map WHEN removing a key THEN the key is no longer present") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          map.addToList("key1", 10)
          map.addToList("key2", 20)
          // WHEN
          val removed = map.removeKey("key1")
          // THEN
          removed shouldBe listOf(10)
          map.get("key1") shouldBe null
          // Also verify that other keys remain intact.
          map.get("key2") shouldBe listOf(20)
        }
      }

      it("GIVEN a map WHEN clearing THEN no entries remain") {
        runBlocking {
          // GIVEN
          val map = MutableSynchronizedMapToList<String, Int>()
          map.addToList("key1", 1)
          map.addToList("key2", 2)
          // WHEN
          map.clear()
          // THEN
          map.get("key1") shouldBe null
          map.get("key2") shouldBe null
        }
      }
    }
  })
