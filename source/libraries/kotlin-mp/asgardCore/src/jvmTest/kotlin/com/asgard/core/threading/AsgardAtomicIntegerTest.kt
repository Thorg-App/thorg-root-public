package com.asgard.core.threading

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class AsgardAtomicIntegerTest :
  DescribeSpec({
    describe("AsgardAtomicInteger") {
      val initial = 10
      val atomicInteger = AsgardAtomicInteger(initial)

      describe("get operation") {
        it("should return the initial value") {
          atomicInteger.get() shouldBe initial
        }
      }

      describe("set operation") {
        it("should update the atomic integer value") {
          val newValue = 20
          atomicInteger.set(newValue)
          atomicInteger.get() shouldBe newValue
        }
      }

      describe("getAndIncrement operation") {
        it("should increment the value and return the old value") {
          val oldValue = atomicInteger.get()
          atomicInteger.getAndIncrement() shouldBe oldValue
          atomicInteger.get() shouldBe oldValue + 1
        }
      }

      describe("incrementAndGet operation") {
        it("should increment the value and return the new value") {
          val oldValue = atomicInteger.get()
          atomicInteger.incrementAndGet() shouldBe oldValue + 1
        }
      }

      describe("getAndDecrement operation") {
        it("should decrement the value and return the old value") {
          val oldValue = atomicInteger.get()
          atomicInteger.getAndDecrement() shouldBe oldValue
          atomicInteger.get() shouldBe oldValue - 1
        }
      }

      describe("decrementAndGet operation") {
        it("should decrement the value and return the new value") {
          val oldValue = atomicInteger.get()
          atomicInteger.decrementAndGet() shouldBe oldValue - 1
        }
      }

      describe("addAndGet operation") {
        it("should add delta to the value and return the new value") {
          val oldValue = atomicInteger.get()
          val delta = 5
          atomicInteger.addAndGet(delta) shouldBe oldValue + delta
        }
      }
    }
  })
