package com.asgard.core.threading

import com.asgard.core.threading.atomic.AsgardAtomicReference
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AsgardAtomicReferenceTest :
  AsgardDescribeSpec({

    describe("AsgardAtomicReferenceTest") {
      val loopedPerCoRoutine = 10000
      val numberOfCoRoutines = 10

      describe("getAndUpdate") {
        it("If we have $numberOfCoRoutines coroutines updating the value") {
          val atomicRef = AsgardAtomicReference(0)

          val coroutines =
            List(numberOfCoRoutines) {
              launch(Dispatchers.Default) {
                repeat(loopedPerCoRoutine) {
                  atomicRef.getAndUpdate { it + 1 }
                }
              }
            }

          coroutines.forEach { it.join() }

          atomicRef.get() shouldBe (numberOfCoRoutines * loopedPerCoRoutine)
        }
      }

      describe("updateAndGet") {
        it("If we have $numberOfCoRoutines coroutines updating the value") {
          val atomicRef = AsgardAtomicReference(0)

          val coroutines =
            List(numberOfCoRoutines) {
              launch(Dispatchers.Default) {
                repeat(loopedPerCoRoutine) {
                  atomicRef.updateAndGet { it + 1 }
                }
              }
            }

          coroutines.forEach { it.join() }
          atomicRef.get() shouldBe (numberOfCoRoutines * loopedPerCoRoutine)
        }
      }
    }
  })
