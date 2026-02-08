package com.asgard.core.threading.collections

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe

class MutableSynchronizedSetTest :
  AsgardDescribeSpec({

    describe("GIVEN empty set") {
      describe("WHEN add element") {
        val set = MutableSynchronizedSet<String>()
        val result = set.add("alpha")

        it("THEN returns true") {
          result shouldBe true
        }

        it("THEN size is 1") {
          set.size() shouldBe 1
        }
      }
    }

    describe("GIVEN set with existing element") {
      describe("WHEN add same element") {
        val set = MutableSynchronizedSet<String>()
        set.add("alpha")
        val result = set.add("alpha")

        it("THEN returns false") {
          result shouldBe false
        }

        it("THEN size remains 1") {
          set.size() shouldBe 1
        }
      }
    }

    describe("GIVEN set with three elements") {
      describe("WHEN remove existing element") {
        val set = MutableSynchronizedSet<String>()
        set.add("alpha")
        set.add("beta")
        set.add("gamma")
        val result = set.remove("beta")

        it("THEN returns true") {
          result shouldBe true
        }

        it("THEN size decreases by 1") {
          set.size() shouldBe 2
        }

        it("THEN removed element is no longer contained") {
          set.contains("beta") shouldBe false
        }
      }
    }

    describe("GIVEN set for removeAll") {
      describe("WHEN removeAll [beta, delta]") {
        val set = MutableSynchronizedSet<String>()
        set.addAll(listOf("alpha", "beta", "gamma", "delta"))
        val result = set.removeAll(listOf("beta", "delta"))

        it("THEN returns true") {
          result shouldBe true
        }

        it("THEN size is 2") {
          set.size() shouldBe 2
        }

        it("THEN remaining elements are [alpha, gamma]") {
          set.toSet() shouldBe setOf("alpha", "gamma")
        }
      }
    }

    describe("GIVEN set for retainAll") {
      describe("WHEN retainAll [beta, gamma]") {
        val set = MutableSynchronizedSet<String>()
        set.addAll(listOf("alpha", "beta", "gamma", "delta"))
        val result = set.retainAll(listOf("beta", "gamma"))

        it("THEN returns true") {
          result shouldBe true
        }

        it("THEN size is 2") {
          set.size() shouldBe 2
        }

        it("THEN remaining elements are [beta, gamma]") {
          set.toSet() shouldBe setOf("beta", "gamma")
        }
      }
    }

    describe("GIVEN set for contains check") {
      describe("WHEN contains is called") {
        val set = MutableSynchronizedSet<String>()
        set.addAll(listOf("alpha", "beta"))

        it("THEN returns true for present element") {
          set.contains("alpha") shouldBe true
        }

        it("THEN returns false for absent element") {
          set.contains("gamma") shouldBe false
        }
      }
    }

    describe("GIVEN set constructed with starting values") {
      val startingValues = listOf("alpha", "beta", "gamma")
      val set = MutableSynchronizedSet(startingValues)

      describe("WHEN toSet is called") {
        val result = set.toSet()

        it("THEN returns those starting values") {
          result shouldBe setOf("alpha", "beta", "gamma")
        }
      }
    }

    describe("GIVEN set for clear") {
      describe("WHEN clear") {
        val set = MutableSynchronizedSet<String>()
        set.addAll(listOf("alpha", "beta", "gamma"))
        set.clear()

        it("THEN isEmpty returns true") {
          set.isEmpty() shouldBe true
        }

        it("THEN size is 0") {
          set.size() shouldBe 0
        }
      }
    }
  })
