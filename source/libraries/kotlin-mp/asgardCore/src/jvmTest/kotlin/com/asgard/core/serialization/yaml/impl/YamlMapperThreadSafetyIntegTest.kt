package com.asgard.core.serialization.yaml.impl

import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.threading.AsgardHammer
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class YamlMapperThreadSafetyIntegTest :
  AsgardDescribeSpec({

    describe("yamlMapper() thread safety").config(enabledIf = { isIntegTestEnabled() }) {

      it("WHEN multiple threads serialize and deserialize concurrently THEN each thread gets correct results") {
        // GIVEN
        val hammer = AsgardHammer.standard()
        val howMany = 1000

        val mapper = yamlMapper()

        // WHEN - hammer on yamlMapper with parallel operations
        hammer.executeInParallelOnce(howMany) { index ->
          // Create unique data for this thread using the index
          val originalMap =
            InternalYamlMap(
              mapOf(
                InternalYamlLiteral("thread_id") to InternalYamlLiteral(index.toString()),
                InternalYamlLiteral("name") to InternalYamlLiteral("thread_$index"),
                InternalYamlLiteral("value") to InternalYamlLiteral((index * 100).toString()),
              ),
            )

          // Serialize
          val yamlString = mapper.toYamlString(originalMap)

          // Deserialize
          val deserializedMap = mapper.fromYamlString(yamlString)

          // THEN - verify the data matches what this thread created
          // If there's thread safety issue (shared state), different threads may corrupt each other's results
          (deserializedMap.value[InternalYamlLiteral("thread_id")] as InternalYamlLiteral).value shouldBe index.toString()
          (deserializedMap.value[InternalYamlLiteral("name")] as InternalYamlLiteral).value shouldBe "thread_$index"
          (deserializedMap.value[InternalYamlLiteral("value")] as InternalYamlLiteral).value shouldBe (index * 100).toString()
        }
      }
    }
  })
