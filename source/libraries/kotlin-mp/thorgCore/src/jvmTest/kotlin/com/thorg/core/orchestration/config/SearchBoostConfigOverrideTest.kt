package com.thorg.core.orchestration.config

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

/**
 * Unit tests for [SearchBoostConfigOverride].
 */
class SearchBoostConfigOverrideTest : AsgardDescribeSpec({

  describe("SearchBoostConfigOverride") {

    describe("GIVEN default instance (all fields null)") {

      val override = SearchBoostConfigOverride()

      it("THEN all fields are null") {
        override.noteIdBoost shouldBe null
        override.titleBoost shouldBe null
        override.titleExactBoost shouldBe null
        override.contentBoost shouldBe null
        override.contentExactBoost shouldBe null
        override.noteNameForSearchBoost shouldBe null
        override.noteNameForLookupBoost shouldBe null
        override.vaultNameForSearchBoost shouldBe null
        override.descriptionBoost shouldBe null
        override.descriptionExactBoost shouldBe null
        override.updatedMillisBoost shouldBe null
        override.osUpdatedMillisBoost shouldBe null
        override.visitedMillisBoost shouldBe null
      }
    }

    describe("GIVEN override with single field set") {

      val override = SearchBoostConfigOverride(
        noteNameForSearchBoost = 2.5f,
      )

      it("THEN only that field has value") {
        override.noteNameForSearchBoost shouldBe 2.5f
      }

      it("THEN other fields are null") {
        override.titleBoost shouldBe null
        override.contentBoost shouldBe null
      }
    }

    describe("GIVEN override with multiple fields set") {

      val override = SearchBoostConfigOverride(
        titleBoost = 2.0f,
        contentBoost = 1.5f,
        noteNameForSearchBoost = 3.0f,
      )

      it("THEN specified fields have values") {
        override.titleBoost shouldBe 2.0f
        override.contentBoost shouldBe 1.5f
        override.noteNameForSearchBoost shouldBe 3.0f
      }

      it("THEN unspecified fields are null") {
        override.noteIdBoost shouldBe null
        override.descriptionBoost shouldBe null
      }
    }
  }
})
