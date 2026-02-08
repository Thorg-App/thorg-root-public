package com.thorg.core.orchestration.config

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import kotlin.reflect.KMutableProperty
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

/**
 * Unit tests for [SearchBoostConfig], especially [SearchBoostConfig.copyWithOverrides].
 */
class SearchBoostConfigTest : AsgardDescribeSpec({

  describe("SearchBoostConfig") {

    describe("copyWithOverrides") {

      describe("GIVEN null override") {

        val baseConfig = SearchBoostConfig.standard()

        it("THEN returns same instance") {
          val result = baseConfig.copyWithOverrides(null)

          result shouldBeSameInstanceAs baseConfig
        }
      }

      describe("GIVEN empty override (all fields null)") {

        val baseConfig = SearchBoostConfig.standard()
        val emptyOverride = SearchBoostConfigOverride()

        val result = baseConfig.copyWithOverrides(emptyOverride)

        it("THEN returns new instance with same values") {
          result shouldNotBeSameInstanceAs baseConfig
        }

        it("THEN all values match base config") {
          result.noteIdBoost shouldBe baseConfig.noteIdBoost
          result.titleBoost shouldBe baseConfig.titleBoost
          result.titleExactBoost shouldBe baseConfig.titleExactBoost
          result.contentBoost shouldBe baseConfig.contentBoost
          result.contentExactBoost shouldBe baseConfig.contentExactBoost
          result.noteNameForSearchBoost shouldBe baseConfig.noteNameForSearchBoost
          result.noteNameForLookupBoost shouldBe baseConfig.noteNameForLookupBoost
          result.vaultNameForSearchBoost shouldBe baseConfig.vaultNameForSearchBoost
          result.descriptionBoost shouldBe baseConfig.descriptionBoost
          result.descriptionExactBoost shouldBe baseConfig.descriptionExactBoost
          result.updatedMillisBoost shouldBe baseConfig.updatedMillisBoost
          result.osUpdatedMillisBoost shouldBe baseConfig.osUpdatedMillisBoost
          result.visitedMillisBoost shouldBe baseConfig.visitedMillisBoost
        }
      }

      describe("GIVEN partial override with single field") {

        val baseConfig = SearchBoostConfig.standard()
        val override = SearchBoostConfigOverride(
          noteNameForSearchBoost = 2.4f,
        )

        val result = baseConfig.copyWithOverrides(override)

        it("THEN overridden field has override value") {
          result.noteNameForSearchBoost shouldBe 2.4f
        }

        it("THEN non-overridden fields keep base values") {
          result.titleBoost shouldBe baseConfig.titleBoost
          result.contentBoost shouldBe baseConfig.contentBoost
          result.noteIdBoost shouldBe baseConfig.noteIdBoost
        }
      }

      describe("GIVEN partial override with multiple fields") {

        val baseConfig = SearchBoostConfig(
          titleBoost = 1.5f,
          contentBoost = 1.0f,
          noteNameForSearchBoost = 1.6f,
          descriptionBoost = 1.0f,
        )
        val override = SearchBoostConfigOverride(
          titleBoost = 3.0f,
          noteNameForSearchBoost = 2.4f,
        )

        val result = baseConfig.copyWithOverrides(override)

        it("THEN overridden fields have override values") {
          result.titleBoost shouldBe 3.0f
          result.noteNameForSearchBoost shouldBe 2.4f
        }

        it("THEN non-overridden fields keep base values") {
          result.contentBoost shouldBe baseConfig.contentBoost
          result.descriptionBoost shouldBe baseConfig.descriptionBoost
        }
      }

      describe("GIVEN complete override (all fields set)") {

        val baseConfig = SearchBoostConfig.standard()
        val completeOverride = SearchBoostConfigOverride(
          noteIdBoost = 10.0f,
          titleBoost = 11.0f,
          titleExactBoost = 12.0f,
          contentBoost = 13.0f,
          contentExactBoost = 14.0f,
          noteNameForSearchBoost = 15.0f,
          noteNameForLookupBoost = 16.0f,
          vaultNameForSearchBoost = 17.0f,
          descriptionBoost = 18.0f,
          descriptionExactBoost = 19.0f,
          updatedMillisBoost = 20.0f,
          osUpdatedMillisBoost = 21.0f,
          visitedMillisBoost = 22.0f,
        )

        val result = baseConfig.copyWithOverrides(completeOverride)

        it("THEN all fields have override values") {
          result.noteIdBoost shouldBe 10.0f
          result.titleBoost shouldBe 11.0f
          result.titleExactBoost shouldBe 12.0f
          result.contentBoost shouldBe 13.0f
          result.contentExactBoost shouldBe 14.0f
          result.noteNameForSearchBoost shouldBe 15.0f
          result.noteNameForLookupBoost shouldBe 16.0f
          result.vaultNameForSearchBoost shouldBe 17.0f
          result.descriptionBoost shouldBe 18.0f
          result.descriptionExactBoost shouldBe 19.0f
          result.updatedMillisBoost shouldBe 20.0f
          result.osUpdatedMillisBoost shouldBe 21.0f
          result.visitedMillisBoost shouldBe 22.0f
        }
      }
    }

    describe("standard factory method") {

      it("THEN returns config with default values") {
        val config = SearchBoostConfig.standard()

        config.noteIdBoost shouldBe 1.0f
        config.titleBoost shouldBe 1.5f
        config.noteNameForSearchBoost shouldBe 1.6f
        config.vaultNameForSearchBoost shouldBe 0.5f
      }
    }

    describe("legacy factory method") {

      it("THEN returns config with legacy exact boost values") {
        val config = SearchBoostConfig.legacy()

        config.titleExactBoost shouldBe 0.01f
        config.contentExactBoost shouldBe 0.01f
        config.descriptionExactBoost shouldBe 0.01f
      }
    }

    describe("titleWithAncestorsBoost derived values") {

      describe("GIVEN default config") {

        val config = SearchBoostConfig.standard()

        it("THEN titleWithAncestorsBoost is average of contentBoost and titleBoost") {
          val expected = (config.contentBoost + config.titleBoost) / 2

          config.titleWithAncestorsBoost shouldBe expected
        }

        it("THEN titleWithAncestorsBoost is between contentBoost and titleBoost") {
          config.titleWithAncestorsBoost shouldBe 1.25f
          (config.contentBoost < config.titleWithAncestorsBoost) shouldBe true
          (config.titleWithAncestorsBoost < config.titleBoost) shouldBe true
        }

        it("THEN titleWithAncestorsExactBoost is average of contentExactBoost and titleExactBoost") {
          val expected = (config.contentExactBoost + config.titleExactBoost) / 2

          config.titleWithAncestorsExactBoost shouldBe expected
        }
      }

      describe("GIVEN custom content and title boosts") {

        val config = SearchBoostConfig(
          contentBoost = 2.0f,
          titleBoost = 4.0f,
          contentExactBoost = 3.0f,
          titleExactBoost = 5.0f,
        )

        it("THEN titleWithAncestorsBoost is calculated from custom values") {
          config.titleWithAncestorsBoost shouldBe 3.0f
        }

        it("THEN titleWithAncestorsExactBoost is calculated from custom values") {
          config.titleWithAncestorsExactBoost shouldBe 4.0f
        }
      }
    }

    describe("copyWithOverrides completeness (reflection-based)") {
      /**
       * This test uses reflection to ensure every field in [SearchBoostConfigOverride]
       * is properly handled in [SearchBoostConfig.copyWithOverrides].
       *
       * If a new field is added to SearchBoostConfigOverride but not handled in
       * copyWithOverrides, this test will fail.
       *
       * Note: [SearchBoostConfig] has derived properties (titleWithAncestorsBoost,
       * titleWithAncestorsExactBoost) that are intentionally NOT in the override class.
       */

      // Derived properties are calculated from other fields, not user-configurable
      val derivedPropertyNames = setOf("titleWithAncestorsBoost", "titleWithAncestorsExactBoost")

      val overrideProperties = SearchBoostConfigOverride::class.memberProperties
      val configProperties = SearchBoostConfig::class.memberProperties
        .filterNot { it.name == "Companion" } // Exclude companion object

      it("THEN SearchBoostConfigOverride has same properties as SearchBoostConfig (excluding derived)") {
        val overridePropertyNames = overrideProperties.map { it.name }.toSet()
        val configPropertyNames = configProperties.map { it.name }.toSet() - derivedPropertyNames

        overridePropertyNames shouldBe configPropertyNames
      }

      overrideProperties.forEach { overrideProp ->
        describe("GIVEN override with only '${overrideProp.name}' set") {
          val testValue = 99.9f

          // Create override with only this property set using reflection
          val overrideConstructor = SearchBoostConfigOverride::class.primaryConstructor!!
          val args = overrideConstructor.parameters.associateWith { param ->
            if (param.name == overrideProp.name) testValue else null
          }
          val override = overrideConstructor.callBy(args)

          // Base config with different values
          val baseConfig = SearchBoostConfig(
            noteIdBoost = 1.0f,
            titleBoost = 1.5f,
            titleExactBoost = 1.0f,
            contentBoost = 1.0f,
            contentExactBoost = 1.0f,
            noteNameForSearchBoost = 1.6f,
            noteNameForLookupBoost = 1.0f,
            vaultNameForSearchBoost = 0.5f,
            descriptionBoost = 1.0f,
            descriptionExactBoost = 1.0f,
            updatedMillisBoost = 1.0f,
            osUpdatedMillisBoost = 1.0f,
            visitedMillisBoost = 1.0f,
          )

          val result = baseConfig.copyWithOverrides(override)

          it("THEN the '${overrideProp.name}' field is overridden") {
            val resultProp = configProperties.first { it.name == overrideProp.name }
            resultProp.getter.call(result) shouldBe testValue
          }

          it("THEN other fields retain base config values") {
            configProperties
              .filter { it.name != overrideProp.name }
              .forEach { otherProp ->
                val resultValue = otherProp.getter.call(result)
                val baseValue = otherProp.getter.call(baseConfig)
                resultValue shouldBe baseValue
              }
          }
        }
      }
    }
  }
})
