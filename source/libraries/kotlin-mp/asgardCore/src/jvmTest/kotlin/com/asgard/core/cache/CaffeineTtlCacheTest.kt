package com.asgard.core.cache

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class CaffeineTtlCacheTest : AsgardDescribeSpec({

    describe("CaffeineTtlCache") {

        describe("GIVEN empty cache") {
            it("WHEN getIfPresent called THEN returns null") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)

                // WHEN
                val result = cache.getIfPresent("key1")

                // THEN
                result shouldBe null
            }
        }

        describe("GIVEN cache with entry") {
            it("WHEN getIfPresent called with existing key THEN returns value") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")

                // WHEN
                val result = cache.getIfPresent("key1")

                // THEN
                result shouldBe "value1"
            }

            it("WHEN getIfPresent called with non-existing key THEN returns null") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")

                // WHEN
                val result = cache.getIfPresent("key2")

                // THEN
                result shouldBe null
            }

            it("WHEN put called with same key THEN value is replaced") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")

                // WHEN
                cache.put("key1", "value2")

                // THEN
                cache.getIfPresent("key1") shouldBe "value2"
            }
        }

        describe("GIVEN cache entry") {
            it("WHEN invalidate called THEN entry is removed") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")
                cache.getIfPresent("key1") shouldBe "value1"

                // WHEN
                cache.invalidate("key1")

                // THEN
                cache.getIfPresent("key1") shouldBe null
            }

            it("WHEN invalidate called with non-existing key THEN no error") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")

                // WHEN/THEN - no exception
                cache.invalidate("nonexistent")
                cache.getIfPresent("key1") shouldBe "value1"
            }
        }

        describe("GIVEN cache with multiple entries") {
            it("WHEN invalidateAll called THEN all entries removed") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 1.seconds)
                cache.put("key1", "value1")
                cache.put("key2", "value2")
                cache.put("key3", "value3")

                // WHEN
                cache.invalidateAll()

                // THEN
                cache.getIfPresent("key1") shouldBe null
                cache.getIfPresent("key2") shouldBe null
                cache.getIfPresent("key3") shouldBe null
            }
        }

        describe("GIVEN cache with short TTL") {
            it("WHEN entry expires THEN getIfPresent returns null") {
                // GIVEN
                val cache = CaffeineTtlCache<String, String>(ttl = 50.milliseconds)
                cache.put("key1", "value1")

                // Verify entry exists
                cache.getIfPresent("key1") shouldBe "value1"

                // WHEN - wait for expiration
                Thread.sleep(100)

                // THEN
                cache.getIfPresent("key1") shouldBe null
            }
        }

        describe("GIVEN data class keys") {
            data class CompositeKey(val part1: String, val part2: Int)

            it("WHEN using data class as key THEN equality works correctly") {
                // GIVEN
                val cache = CaffeineTtlCache<CompositeKey, String>(ttl = 1.seconds)
                val key1 = CompositeKey("foo", 42)
                val key2 = CompositeKey("foo", 42) // Equal by value

                // WHEN
                cache.put(key1, "value")

                // THEN
                cache.getIfPresent(key2) shouldBe "value"
            }
        }
    }
})
