package com.asgard.core.serialization.yaml

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class InternalYamlElementSerializerTest :
  AsgardDescribeSpec({

    val json = Json

    describe("serialization") {

      describe("GIVEN InternalYamlNull") {
        it("THEN serializes to JSON null") {
          json.encodeToString(InternalYamlElementSerializer, InternalYamlNull) shouldBe "null"
        }
      }

      describe("GIVEN InternalYamlLiteral with string value") {
        it("THEN serializes to JSON string") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("hello world"),
          ) shouldBe "\"hello world\""
        }
      }

      describe("GIVEN InternalYamlLiteral with integer value") {
        it("THEN serializes to JSON number (Long)") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("42"),
          ) shouldBe "42"
        }
      }

      describe("GIVEN InternalYamlLiteral with decimal value") {
        it("THEN serializes to JSON number (Double)") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("3.14"),
          ) shouldBe "3.14"
        }
      }

      describe("GIVEN InternalYamlLiteral with boolean value") {
        it("THEN serializes true to JSON boolean") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("true"),
          ) shouldBe "true"
        }

        it("THEN serializes false to JSON boolean") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("false"),
          ) shouldBe "false"
        }
      }

      describe("GIVEN InternalYamlLiteral with NaN or Infinity value") {
        it("THEN serializes NaN as a JSON string (not a number)") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("NaN"),
          ) shouldBe "\"NaN\""
        }

        it("THEN serializes Infinity as a JSON string (not a number)") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("Infinity"),
          ) shouldBe "\"Infinity\""
        }

        it("THEN serializes -Infinity as a JSON string (not a number)") {
          json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("-Infinity"),
          ) shouldBe "\"-Infinity\""
        }
      }

      describe("GIVEN InternalYamlList") {
        it("THEN serializes to JSON array") {
          val list = InternalYamlList(
            listOf(
              InternalYamlLiteral("a"),
              InternalYamlLiteral("b"),
            )
          )

          json.encodeToString(InternalYamlElementSerializer, list) shouldBe """["a","b"]"""
        }

        it("THEN serializes list with mixed types") {
          val list = InternalYamlList(
            listOf(
              InternalYamlLiteral("hello"),
              InternalYamlLiteral("42"),
              InternalYamlLiteral("true"),
              InternalYamlNull,
            )
          )

          json.encodeToString(
            InternalYamlElementSerializer,
            list,
          ) shouldBe """["hello",42,true,null]"""
        }
      }

      describe("GIVEN InternalYamlMap") {
        it("THEN serializes to JSON object with string keys") {
          val map = InternalYamlMap(
            mapOf(
              InternalYamlLiteral("host") to InternalYamlLiteral("localhost"),
              InternalYamlLiteral("port") to InternalYamlLiteral("5432"),
            )
          )

          json.encodeToString(
            InternalYamlElementSerializer,
            map,
          ) shouldBe """{"host":"localhost","port":5432}"""
        }
      }

      describe("GIVEN nested structure matching the requirements example") {
        it("THEN serializes to natural JSON form") {
          val element = InternalYamlMap(
            mapOf(
              InternalYamlLiteral("plain") to InternalYamlLiteral("hello world"),
              InternalYamlLiteral("count") to InternalYamlLiteral("42"),
              InternalYamlLiteral("ratio") to InternalYamlLiteral("3.14"),
              InternalYamlLiteral("enabled") to InternalYamlLiteral("true"),
              InternalYamlLiteral("empty") to InternalYamlNull,
              InternalYamlLiteral("block_list") to InternalYamlList(
                listOf(InternalYamlLiteral("a"), InternalYamlLiteral("b"))
              ),
              InternalYamlLiteral("block_map") to InternalYamlMap(
                mapOf(
                  InternalYamlLiteral("host") to InternalYamlLiteral("localhost"),
                  InternalYamlLiteral("port") to InternalYamlLiteral("5432"),
                )
              ),
              InternalYamlLiteral("server") to InternalYamlMap(
                mapOf(
                  InternalYamlLiteral("name") to InternalYamlLiteral("web"),
                  InternalYamlLiteral("ports") to InternalYamlList(
                    listOf(InternalYamlLiteral("80"), InternalYamlLiteral("443"))
                  ),
                )
              ),
            )
          )

          val result = json.encodeToString(InternalYamlElementSerializer, element)

          result shouldBe """{"plain":"hello world","count":42,"ratio":3.14,"enabled":true,"empty":null,"block_list":["a","b"],"block_map":{"host":"localhost","port":5432},"server":{"name":"web","ports":[80,443]}}"""
        }
      }
    }

    describe("deserialization") {

      describe("GIVEN JSON null") {
        it("THEN deserializes to InternalYamlNull") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "null",
          ) shouldBe InternalYamlNull
        }
      }

      describe("GIVEN JSON string") {
        it("THEN deserializes to InternalYamlLiteral") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "\"hello\"",
          ) shouldBe InternalYamlLiteral("hello")
        }
      }

      describe("GIVEN JSON integer") {
        it("THEN deserializes to InternalYamlLiteral with string representation") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "42",
          ) shouldBe InternalYamlLiteral("42")
        }
      }

      describe("GIVEN JSON double") {
        it("THEN deserializes to InternalYamlLiteral with string representation") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "3.14",
          ) shouldBe InternalYamlLiteral("3.14")
        }
      }

      describe("GIVEN JSON boolean") {
        it("THEN deserializes true to InternalYamlLiteral") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "true",
          ) shouldBe InternalYamlLiteral("true")
        }

        it("THEN deserializes false to InternalYamlLiteral") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            "false",
          ) shouldBe InternalYamlLiteral("false")
        }
      }

      describe("GIVEN JSON array") {
        it("THEN deserializes to InternalYamlList") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            """["a","b"]""",
          ) shouldBe InternalYamlList(
            listOf(InternalYamlLiteral("a"), InternalYamlLiteral("b"))
          )
        }
      }

      describe("GIVEN JSON object") {
        it("THEN deserializes to InternalYamlMap with literal keys") {
          json.decodeFromString(
            InternalYamlElementSerializer,
            """{"host":"localhost","port":5432}""",
          ) shouldBe InternalYamlMap(
            mapOf(
              InternalYamlLiteral("host") to InternalYamlLiteral("localhost"),
              InternalYamlLiteral("port") to InternalYamlLiteral("5432"),
            )
          )
        }
      }
    }

    describe("key order preservation") {

      describe("SANITY: test data would fail with unordered HashMap") {
        it("THEN HashMap iteration order differs from insertion order for test keys") {
          // This sanity test proves our test data is valid:
          // If key ordering wasn't preserved, our tests would catch it because
          // HashMap doesn't preserve insertion order (it uses hash-based ordering).
          val testKeys = listOf("zebra", "alpha", "middle")

          // Put keys into a regular HashMap
          val hashMap = HashMap<String, String>()
          testKeys.forEach { hashMap[it] = "value" }

          // HashMap iteration order is NOT guaranteed to match insertion order.
          // For these specific keys, we verify they DON'T come out in insertion order,
          // proving our test data would catch ordering bugs.
          val hashMapKeys = hashMap.keys.toList()

          // This assertion proves HashMap doesn't preserve our insertion order
          // (if it accidentally did, we'd need different test keys)
          hashMapKeys shouldNotBe testKeys
        }
      }

      describe("GIVEN a simple map with specific key order") {
        it("THEN JSON roundtrip preserves key order") {
          // Keys intentionally NOT in alphabetical order
          val original = InternalYamlMap(
            linkedMapOf(
              InternalYamlLiteral("zebra") to InternalYamlLiteral("last"),
              InternalYamlLiteral("alpha") to InternalYamlLiteral("first"),
              InternalYamlLiteral("middle") to InternalYamlLiteral("between"),
            )
          )

          val serialized = json.encodeToString(InternalYamlElementSerializer, original)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          // Verify structure equality
          deserialized shouldBe original

          // Verify key order explicitly
          val keys = (deserialized as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          keys shouldBe listOf("zebra", "alpha", "middle")
        }
      }

      describe("GIVEN nested maps with specific key order") {
        it("THEN JSON roundtrip preserves key order at all nesting levels") {
          val original = InternalYamlMap(
            linkedMapOf(
              InternalYamlLiteral("outer_z") to InternalYamlLiteral("value1"),
              InternalYamlLiteral("outer_a") to InternalYamlMap(
                linkedMapOf(
                  InternalYamlLiteral("inner_z") to InternalYamlLiteral("nested1"),
                  InternalYamlLiteral("inner_a") to InternalYamlLiteral("nested2"),
                  InternalYamlLiteral("inner_m") to InternalYamlLiteral("nested3"),
                )
              ),
              InternalYamlLiteral("outer_m") to InternalYamlLiteral("value2"),
            )
          )

          val serialized = json.encodeToString(InternalYamlElementSerializer, original)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          // Verify outer key order
          val outerKeys = (deserialized as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          outerKeys shouldBe listOf("outer_z", "outer_a", "outer_m")

          // Verify inner key order
          val innerMap = deserialized.value[InternalYamlLiteral("outer_a")] as InternalYamlMap
          val innerKeys = innerMap.value.keys.map { (it as InternalYamlLiteral).value }
          innerKeys shouldBe listOf("inner_z", "inner_a", "inner_m")
        }
      }

      describe("GIVEN deeply nested structure with 3+ levels") {
        it("THEN JSON roundtrip preserves key order at all depths") {
          val original = InternalYamlMap(
            linkedMapOf(
              InternalYamlLiteral("level1_b") to InternalYamlMap(
                linkedMapOf(
                  InternalYamlLiteral("level2_z") to InternalYamlMap(
                    linkedMapOf(
                      InternalYamlLiteral("level3_c") to InternalYamlLiteral("deep"),
                      InternalYamlLiteral("level3_a") to InternalYamlLiteral("deeper"),
                    )
                  ),
                  InternalYamlLiteral("level2_a") to InternalYamlLiteral("value"),
                )
              ),
              InternalYamlLiteral("level1_a") to InternalYamlLiteral("top"),
            )
          )

          val serialized = json.encodeToString(InternalYamlElementSerializer, original)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          // Verify level 1 order
          val level1Keys = (deserialized as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          level1Keys shouldBe listOf("level1_b", "level1_a")

          // Verify level 2 order
          val level2 = deserialized.value[InternalYamlLiteral("level1_b")] as InternalYamlMap
          val level2Keys = level2.value.keys.map { (it as InternalYamlLiteral).value }
          level2Keys shouldBe listOf("level2_z", "level2_a")

          // Verify level 3 order
          val level3 = level2.value[InternalYamlLiteral("level2_z")] as InternalYamlMap
          val level3Keys = level3.value.keys.map { (it as InternalYamlLiteral).value }
          level3Keys shouldBe listOf("level3_c", "level3_a")
        }
      }

      describe("GIVEN map containing list containing maps") {
        it("THEN JSON roundtrip preserves key order in maps within lists") {
          val original = InternalYamlMap(
            linkedMapOf(
              InternalYamlLiteral("items") to InternalYamlList(
                listOf(
                  InternalYamlMap(
                    linkedMapOf(
                      InternalYamlLiteral("z_field") to InternalYamlLiteral("first_item"),
                      InternalYamlLiteral("a_field") to InternalYamlLiteral("first_value"),
                    )
                  ),
                  InternalYamlMap(
                    linkedMapOf(
                      InternalYamlLiteral("y_field") to InternalYamlLiteral("second_item"),
                      InternalYamlLiteral("b_field") to InternalYamlLiteral("second_value"),
                    )
                  ),
                )
              ),
              InternalYamlLiteral("metadata") to InternalYamlLiteral("info"),
            )
          )

          val serialized = json.encodeToString(InternalYamlElementSerializer, original)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          // Verify top-level order
          val topKeys = (deserialized as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          topKeys shouldBe listOf("items", "metadata")

          // Verify first list item map order
          val list = deserialized.value[InternalYamlLiteral("items")] as InternalYamlList
          val firstItemKeys = (list.value[0] as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          firstItemKeys shouldBe listOf("z_field", "a_field")

          // Verify second list item map order
          val secondItemKeys = (list.value[1] as InternalYamlMap).value.keys.map {
            (it as InternalYamlLiteral).value
          }
          secondItemKeys shouldBe listOf("y_field", "b_field")
        }
      }
    }

    describe("round-trip") {

      describe("GIVEN a complex nested structure") {
        it("THEN serialization followed by deserialization preserves the structure") {
          val original = InternalYamlMap(
            mapOf(
              InternalYamlLiteral("title") to InternalYamlLiteral("My Note"),
              InternalYamlLiteral("id") to InternalYamlLiteral("abc123"),
              InternalYamlLiteral("tags") to InternalYamlList(
                listOf(InternalYamlLiteral("kotlin"), InternalYamlLiteral("serialization"))
              ),
              InternalYamlLiteral("metadata") to InternalYamlMap(
                mapOf(
                  InternalYamlLiteral("created") to InternalYamlLiteral("1700000000"),
                  InternalYamlLiteral("draft") to InternalYamlLiteral("false"),
                )
              ),
              InternalYamlLiteral("description") to InternalYamlNull,
            )
          )

          val serialized = json.encodeToString(InternalYamlElementSerializer, original)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          deserialized shouldBe original
        }
      }

      describe("GIVEN InternalYamlNull") {
        it("THEN round-trips correctly") {
          val serialized = json.encodeToString(InternalYamlElementSerializer, InternalYamlNull)
          val deserialized = json.decodeFromString(InternalYamlElementSerializer, serialized)

          deserialized shouldBe InternalYamlNull
        }
      }

      describe("GIVEN InternalYamlLiteral with leading-zero numeric string") {
        // "007".toLongOrNull() returns 7, so it serializes as integer 7.
        // Round-trip produces InternalYamlLiteral("7"), not "007".
        // This is consistent with YAML-to-JSON conversion semantics.
        it("THEN serializes as integer (leading zeros are not preserved)") {
          val serialized = json.encodeToString(
            InternalYamlElementSerializer,
            InternalYamlLiteral("007") as InternalYamlElement,
          )

          serialized shouldBe "7"
        }
      }
    }
  })
