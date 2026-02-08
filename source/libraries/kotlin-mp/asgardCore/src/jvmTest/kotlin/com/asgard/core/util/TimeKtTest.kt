package com.asgard.core.util

import com.asgard.core.util.time.currentMillis
import com.asgard.core.util.time.currentTimeLocalTZISO8601
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.longs.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldNotBe
import java.lang.System

class TimeKtTest :
  DescribeSpec({

    describe("currentMillis() tests") {
      it("WHEN asking current millis THEN be within expected millis") {
        val beforeMillis = System.currentTimeMillis()

        val stamp = currentMillis()

        val afterMillis = System.currentTimeMillis()

        stamp shouldBeGreaterThanOrEqual beforeMillis
        stamp shouldBeLessThanOrEqual afterMillis
      }
    }

    describe("currentTimeLocalTZISO8601() tests") {
      it("should return a non-null, non-empty string") {
        val result = currentTimeLocalTZISO8601()
        result shouldNotBe null
        result shouldNotBe ""
      }
    }
  })
