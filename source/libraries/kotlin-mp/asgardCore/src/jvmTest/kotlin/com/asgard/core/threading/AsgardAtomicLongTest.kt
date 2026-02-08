package com.asgard.core.threading

import com.asgard.core.threading.atomic.AsgardAtomicLong
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class AsgardAtomicLongTest :
  AsgardDescribeSpec({

    describe("constructor and initial value") {
      it("should initialize with default value 0") {
        val atomic = AsgardAtomicLong()
        atomic.get() shouldBe 0L
      }

      it("should initialize with provided value") {
        val atomic = AsgardAtomicLong(42L)
        atomic.get() shouldBe 42L
      }
    }

    describe("get") {
      it("should return current value") {
        val atomic = AsgardAtomicLong(100L)
        atomic.get() shouldBe 100L
      }

      it("should return updated value after set") {
        val atomic = AsgardAtomicLong(10L)
        atomic.set(20L)
        atomic.get() shouldBe 20L
      }
    }

    describe("set") {
      it("should update value") {
        val atomic = AsgardAtomicLong(5L)
        atomic.set(15L)
        atomic.get() shouldBe 15L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong()
        atomic.set(-100L)
        atomic.get() shouldBe -100L
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(42L)
        atomic.set(0L)
        atomic.get() shouldBe 0L
      }

      it("should work with Long.MAX_VALUE") {
        val atomic = AsgardAtomicLong()
        atomic.set(Long.MAX_VALUE)
        atomic.get() shouldBe Long.MAX_VALUE
      }

      it("should work with Long.MIN_VALUE") {
        val atomic = AsgardAtomicLong()
        atomic.set(Long.MIN_VALUE)
        atomic.get() shouldBe Long.MIN_VALUE
      }
    }

    describe("getAndSet") {
      it("should return previous value and set new value") {
        val atomic = AsgardAtomicLong(10L)
        val previous = atomic.getAndSet(20L)
        previous shouldBe 10L
        atomic.get() shouldBe 20L
      }

      it("should work with same value") {
        val atomic = AsgardAtomicLong(15L)
        val previous = atomic.getAndSet(15L)
        previous shouldBe 15L
        atomic.get() shouldBe 15L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(5L)
        val previous = atomic.getAndSet(-10L)
        previous shouldBe 5L
        atomic.get() shouldBe -10L
      }
    }

    describe("incrementAndGet") {
      it("should increment and return new value") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.incrementAndGet()
        result shouldBe 11L
        atomic.get() shouldBe 11L
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        val result = atomic.incrementAndGet()
        result shouldBe 1L
        atomic.get() shouldBe 1L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-5L)
        val result = atomic.incrementAndGet()
        result shouldBe -4L
        atomic.get() shouldBe -4L
      }

      it("should handle multiple increments") {
        val atomic = AsgardAtomicLong(0L)
        atomic.incrementAndGet() shouldBe 1L
        atomic.incrementAndGet() shouldBe 2L
        atomic.incrementAndGet() shouldBe 3L
        atomic.get() shouldBe 3L
      }
    }

    describe("getAndIncrement") {
      it("should return current value then increment") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.getAndIncrement()
        result shouldBe 10L
        atomic.get() shouldBe 11L
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        val result = atomic.getAndIncrement()
        result shouldBe 0L
        atomic.get() shouldBe 1L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-1L)
        val result = atomic.getAndIncrement()
        result shouldBe -1L
        atomic.get() shouldBe 0L
      }
    }

    describe("decrementAndGet") {
      it("should decrement and return new value") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.decrementAndGet()
        result shouldBe 9L
        atomic.get() shouldBe 9L
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        val result = atomic.decrementAndGet()
        result shouldBe -1L
        atomic.get() shouldBe -1L
      }

      it("should work with positive values") {
        val atomic = AsgardAtomicLong(5L)
        val result = atomic.decrementAndGet()
        result shouldBe 4L
        atomic.get() shouldBe 4L
      }

      it("should handle multiple decrements") {
        val atomic = AsgardAtomicLong(3L)
        atomic.decrementAndGet() shouldBe 2L
        atomic.decrementAndGet() shouldBe 1L
        atomic.decrementAndGet() shouldBe 0L
        atomic.get() shouldBe 0L
      }
    }

    describe("getAndDecrement") {
      it("should return current value then decrement") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.getAndDecrement()
        result shouldBe 10L
        atomic.get() shouldBe 9L
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        val result = atomic.getAndDecrement()
        result shouldBe 0L
        atomic.get() shouldBe -1L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-5L)
        val result = atomic.getAndDecrement()
        result shouldBe -5L
        atomic.get() shouldBe -6L
      }
    }

    describe("addAndGet") {
      it("should add positive delta and return new value") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.addAndGet(5L)
        result shouldBe 15L
        atomic.get() shouldBe 15L
      }

      it("should add negative delta and return new value") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.addAndGet(-3L)
        result shouldBe 7L
        atomic.get() shouldBe 7L
      }

      it("should add zero and return same value") {
        val atomic = AsgardAtomicLong(42L)
        val result = atomic.addAndGet(0L)
        result shouldBe 42L
        atomic.get() shouldBe 42L
      }

      it("should work with large values") {
        val atomic = AsgardAtomicLong(1000000L)
        val result = atomic.addAndGet(2000000L)
        result shouldBe 3000000L
        atomic.get() shouldBe 3000000L
      }
    }

    describe("getAndAdd") {
      it("should return current value then add positive delta") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.getAndAdd(5L)
        result shouldBe 10L
        atomic.get() shouldBe 15L
      }

      it("should return current value then add negative delta") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.getAndAdd(-3L)
        result shouldBe 10L
        atomic.get() shouldBe 7L
      }

      it("should return current value when adding zero") {
        val atomic = AsgardAtomicLong(42L)
        val result = atomic.getAndAdd(0L)
        result shouldBe 42L
        atomic.get() shouldBe 42L
      }
    }

    describe("compareAndSet") {
      it("should update value when expected matches current") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.compareAndSet(10L, 20L)
        result shouldBe true
        atomic.get() shouldBe 20L
      }

      it("should not update value when expected does not match current") {
        val atomic = AsgardAtomicLong(10L)
        val result = atomic.compareAndSet(5L, 20L)
        result shouldBe false
        atomic.get() shouldBe 10L
      }

      it("should work with same expected and new values") {
        val atomic = AsgardAtomicLong(15L)
        val result = atomic.compareAndSet(15L, 15L)
        result shouldBe true
        atomic.get() shouldBe 15L
      }

      it("should work with zero values") {
        val atomic = AsgardAtomicLong(0L)
        val result = atomic.compareAndSet(0L, 100L)
        result shouldBe true
        atomic.get() shouldBe 100L
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-5L)
        val result = atomic.compareAndSet(-5L, -10L)
        result shouldBe true
        atomic.get() shouldBe -10L
      }

      it("should return false for incorrect expected negative value") {
        val atomic = AsgardAtomicLong(-5L)
        val result = atomic.compareAndSet(-3L, -10L)
        result shouldBe false
        atomic.get() shouldBe -5L
      }
    }

    describe("toString") {
      it("should return string representation of current value") {
        val atomic = AsgardAtomicLong(42L)
        atomic.toString() shouldBe "42"
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        atomic.toString() shouldBe "0"
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-123L)
        atomic.toString() shouldBe "-123"
      }

      it("should reflect changes in value") {
        val atomic = AsgardAtomicLong(10L)
        atomic.toString() shouldBe "10"
        atomic.set(20L)
        atomic.toString() shouldBe "20"
      }
    }

    describe("toDouble") {
      it("should convert current value to Double") {
        val atomic = AsgardAtomicLong(42L)
        atomic.toDouble() shouldBe 42.0
      }

      it("should work with zero") {
        val atomic = AsgardAtomicLong(0L)
        atomic.toDouble() shouldBe 0.0
      }

      it("should work with negative values") {
        val atomic = AsgardAtomicLong(-123L)
        atomic.toDouble() shouldBe -123.0
      }

      it("should work with large values") {
        val atomic = AsgardAtomicLong(1000000000L)
        atomic.toDouble() shouldBe 1000000000.0
      }
    }
  })
