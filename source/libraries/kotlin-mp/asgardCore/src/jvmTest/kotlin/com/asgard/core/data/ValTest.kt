package com.asgard.core.data

import com.asgard.AsgardEnvironment
import com.asgard.core.data.value.HighlightTrait
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.serialization.AsgardCompactSerializable
import com.asgard.core.serialization.AsgardSerializable
import com.asgard.core.util.shouldBeValidJson
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.assertThrows

/** [[ValType.SERIALIZABLE_UNIT_TEST_VALUE]] */
@Serializable
class SerializableUnitTestVal(
  val testProp: String,
) : AsgardSerializable {
  override fun toJson(): String =
    kotlinx.serialization.json.Json
      .encodeToString(serializer(), this)
}

/** [[ValType.UNIT_TEST_VALUE_ANY_TYPED]] */
class NonSerializableUnitTestVal(
  val testProp: String,
) {
  override fun toString() = "NonSerializableUnitTestVal(testProp=$testProp)"
}

class ValueThrowsOnToString {
  override fun toString(): String = throw RuntimeException("ValueThrowsOnToString_toString()_exception_message")
}

/** Test class that implements both AsgardSerializable and AsgardCompactSerializable with default flag (true) */
@Serializable
class CompactSerializableWithDefaultFlag(
  val id: String,
  val verboseField1: String,
  val verboseField2: String,
) : AsgardSerializable,
  AsgardCompactSerializable {
  override fun toJson(): String =
    kotlinx.serialization.json.Json
      .encodeToString(serializer(), this)

  override fun toCompactJson(): String = """{"id":"$id"}"""
  // shouldUseCompactForLogging uses default value of true
}

/** Test class that implements both AsgardSerializable and AsgardCompactSerializable with explicit true flag */
@Serializable
class CompactSerializableWithTrueFlag(
  val id: String,
  val verboseField1: String,
) : AsgardSerializable,
  AsgardCompactSerializable {
  override fun toJson(): String =
    kotlinx.serialization.json.Json
      .encodeToString(serializer(), this)

  override fun toCompactJson(): String = """{"id":"$id","compact":true}"""

  override val shouldUseCompactForLogging: Boolean = true
}

/** Test class that implements both AsgardSerializable and AsgardCompactSerializable with false flag */
@Serializable
class CompactSerializableWithFalseFlag(
  val id: String,
  val importantField: String,
) : AsgardSerializable,
  AsgardCompactSerializable {
  override fun toJson(): String =
    kotlinx.serialization.json.Json
      .encodeToString(serializer(), this)

  override fun toCompactJson(): String = """{"id":"$id","compact":true}"""

  override val shouldUseCompactForLogging: Boolean = false
}

class ValTest :
  DescribeSpec({
    describe("Serialization tests") {
      it("When value throws on to string THEN dont throw") {
        val val1 =
          Val(
            ValueThrowsOnToString(),
            ValType.UNIT_TEST_VALUE_ANY_TYPED,
          )

        val json = val1.toJson()
        json.shouldBeValidJson()
        json shouldContain "ValueThrowsOnToString"
      }

      it("should serialize simple type correctly") {
        val val1 = Val("v1", ValType.FILE_NAME)

        val1.toJson() shouldBe """{"value":"v1","type":"FILE_NAME"}"""
      }

      it("should serialize complex AsgardSerializable type as JSON object") {
        val val1 =
          Val(
            SerializableUnitTestVal(
              testProp = "testPropValue-1",
            ),
            ValType.SERIALIZABLE_UNIT_TEST_VALUE,
          )

        val1.toJson() shouldBe """{"value":{"testProp":"testPropValue-1"},"type":"SERIALIZABLE_UNIT_TEST_VALUE"}"""
      }

      it("should serialize complex NOT AsgardSerializable type as string") {
        val val1 =
          Val(
            NonSerializableUnitTestVal("testPropValue-1"),
            ValType.UNIT_TEST_VALUE_ANY_TYPED,
          )

        val1.toJson() shouldBe
          """{"value":"NonSerializableUnitTestVal(testProp=testPropValue-1)","type":"UNIT_TEST_VALUE_ANY_TYPED"}"""
      }

      it("Val with null Should NOT throw exception") {
        val val1 = Val(null, ValType.FILE_NAME)

        val json = val1.toJson()
        json.shouldBeValidJson()
        json shouldBe """{"value":null,"type":"FILE_NAME"}"""
      }

      it("Should serialize stack trace of exception") {

        val exception =
          assertThrows<RuntimeException> {
            foo1()
          }

        val val1 = Val(exception, ValType.THROWABLE_KT)

        val json = val1.toJson()

        json.shouldContain("java.lang.RuntimeException")
        json.shouldContain("foo1")
        json.shouldContain("foo2")
        json.shouldContain("foo-exc-msg-val")
      }

      it("Should serialize throwable as JSON object not escaped JSON string") {
        val exception = RuntimeException("Test error message")
        val val1 = Val(exception, ValType.THROWABLE_KT)

        val json = val1.toJson()

        // Verify it's valid JSON
        json.shouldBeValidJson()

        // Verify the value field contains a JSON object (not an escaped string)
        // If it were escaped, we'd see: "value":"{\"class\":..."
        // But we want: "value":{"class":...
        json.shouldContain(""""value":{"class":""")
        json.shouldNotContain(""""value":"{\"class\"""")

        // Verify the structure includes expected fields as objects
        json.shouldContain(""""class":"java.lang.RuntimeException"""")
        json.shouldContain(""""message":"Test error message"""")
      }
    }

    describe("AsgardCompactSerializable tests") {
      it("WHEN value implements AsgardCompactSerializable with default flag THEN use compact serialization") {
        val value =
          CompactSerializableWithDefaultFlag(
            id = "test-id-123",
            verboseField1 = "verbose-value-1",
            verboseField2 = "verbose-value-2",
          )

        val val1 = Val(value, ValType.SERIALIZABLE_UNIT_TEST_VALUE)
        val json = val1.toJson()

        // Should use compact JSON
        json.shouldContain("test-id-123")
        json.shouldNotContain("verbose-value-1")
        json.shouldNotContain("verbose-value-2")
        json.shouldBeValidJson()
      }

      it("WHEN value implements AsgardCompactSerializable with explicit true flag THEN use compact serialization") {
        val value =
          CompactSerializableWithTrueFlag(
            id = "test-id-456",
            verboseField1 = "verbose-value",
          )

        val val1 = Val(value, ValType.SERIALIZABLE_UNIT_TEST_VALUE)
        val json = val1.toJson()

        // Should use compact JSON
        json.shouldContain("test-id-456")
        json.shouldContain("\"compact\":true")
        json.shouldNotContain("verbose-value")
        json.shouldBeValidJson()
      }

      it("WHEN value implements AsgardCompactSerializable with false flag THEN use full serialization") {
        val value =
          CompactSerializableWithFalseFlag(
            id = "test-id-789",
            importantField = "important-value",
          )

        val val1 = Val(value, ValType.SERIALIZABLE_UNIT_TEST_VALUE)
        val json = val1.toJson()

        // Should use full JSON (not compact)
        json.shouldContain("test-id-789")
        json.shouldContain("important-value")
        json.shouldNotContain("\"compact\":true")
        json.shouldBeValidJson()
      }

      it("WHEN value only implements AsgardSerializable THEN use full serialization") {
        val value =
          SerializableUnitTestVal(
            testProp = "test-prop-value",
          )

        val val1 = Val(value, ValType.SERIALIZABLE_UNIT_TEST_VALUE)
        val json = val1.toJson()

        // Should use full JSON (standard AsgardSerializable)
        json.shouldContain("test-prop-value")
        json.shouldBeValidJson()
      }
    }

    describe("Regardless of build type") {
      it("Val with null Should NOT throw exception") {
        val val1 = Val(null, ValType.FILE_NAME)

        val1.value shouldBe null
        val1.toString() shouldBe """{"value":null,"type":"FILE_NAME"}"""
      }
    }

    describe("GIVEN that we are running in test environment") {
      AsgardEnvironment.buildType shouldBe AsgardEnvironment.BuildType.TEST_BUILD

      describe("WHEN creating value with appropriate type") {
        it("THEN should not throw exception") {
          Val("test", ValType.FILE_NAME)
        }
      }

      describe("WHEN creating value with inappropriate type") {
        describe("THEN should throw exception") {
          val exception =
            shouldThrow<IllegalArgumentException> {
              Val("test1", ValType.FILE)
            }

          it("WITH correct message") {
            exception.message shouldContain "Value=[test1] is not of expected_class"
          }
        }
      }

      describe("Val.toString() tests") {
        it("Should return correct string representation") {
          val val1 = Val("v1", ValType.FILE_NAME)
          val val2 =
            Val(
              value = "v2",
              valType = ValType.FILE_NAME,
              description = "v2-description-val",
              name = "v2-name-val",
            )

          val1.toString() shouldBe """{"value":"v1","type":"FILE_NAME"}"""
          val2.toString() shouldBe """{"value":"v2","type":"FILE_NAME","description":"v2-description-val","name":"v2-name-val"}"""
        }
      }

      describe("Val.getValuePartAsString() tests") {
        it("Should return correct string representation for Throwable value") {
          val throwable = RuntimeException("Test Exception")
          val val1 = Val(throwable, ValType.THROWABLE_KT)

          val1.getValuePartAsString() shouldContain "java.lang.RuntimeException"
          val1.getValuePartAsString() shouldContain "Test Exception"
          val1.getValuePartAsString().shouldBeValidJson()
        }

        it("Should return 'null' for null value") {
          val val1 = Val(null, ValType.THROWABLE_KT)

          val1.getValuePartAsString() shouldBe "null"
        }

        it("Should return string representation for non-Throwable value") {
          val val1 = Val("testValue", ValType.FILE_NAME)

          val1.getValuePartAsString() shouldBe "testValue"
        }
      }

      describe("Val.hashCode() tests") {
        it("Should return same hash code for identical Val objects") {
          val val1 = Val("test", ValType.FILE_NAME)
          val val2 = Val("test", ValType.FILE_NAME)

          val1.hashCode() shouldBe val2.hashCode()
        }

        it("Should return same hash code for Val objects with all properties identical") {
          val val1 =
            Val(
              value = "test",
              valType = ValType.FILE_NAME,
              description = "test description",
              name = "test name",
              highlightedTrait = HighlightTrait.HIGHLIGHTED,
            )
          val val2 =
            Val(
              value = "test",
              valType = ValType.FILE_NAME,
              description = "test description",
              name = "test name",
              highlightedTrait = HighlightTrait.HIGHLIGHTED,
            )

          val1.hashCode() shouldBe val2.hashCode()
        }

        it("Should return different hash codes for Val objects with different values") {
          val val1 = Val("test1", ValType.FILE_NAME)
          val val2 = Val("test2", ValType.FILE_NAME)

          val1.hashCode() shouldNotBe val2.hashCode()
        }

        it("Should return different hash codes for Val objects with different types") {
          val val1 = Val("test", ValType.FILE_NAME)
          val val2 = Val("test", ValType.STRING_USER_AGNOSTIC)

          val1.hashCode() shouldNotBe val2.hashCode()
        }

        it("Should return different hash codes for Val objects with different descriptions") {
          val val1 = Val("test", ValType.FILE_NAME, description = "desc1")
          val val2 = Val("test", ValType.FILE_NAME, description = "desc2")

          val1.hashCode() shouldNotBe val2.hashCode()
        }

        it("Should return different hash codes for Val objects with different names") {
          val val1 = Val("test", ValType.FILE_NAME, name = "name1")
          val val2 = Val("test", ValType.FILE_NAME, name = "name2")

          val1.hashCode() shouldNotBe val2.hashCode()
        }

        it("Should return different hash codes for Val objects with different highlight traits") {
          val val1 = Val("test", ValType.FILE_NAME, highlightedTrait = HighlightTrait.HIGHLIGHTED)
          val val2 = Val("test", ValType.FILE_NAME, highlightedTrait = null)

          val1.hashCode() shouldNotBe val2.hashCode()
        }

        it("Should handle null values in hash code calculation") {
          val val1 = Val(null, ValType.FILE_NAME)
          val val2 = Val(null, ValType.FILE_NAME)

          val1.hashCode() shouldBe val2.hashCode()
        }
      }

      describe("Val.equals() tests") {
        it("Should return true for identical Val objects") {
          val val1 = Val("test", ValType.FILE_NAME)
          val val2 = Val("test", ValType.FILE_NAME)

          val1.equals(val2) shouldBe true
          val1 shouldBe val2
        }

        it("Should return true for same reference") {
          val val1 = Val("test", ValType.FILE_NAME)

          val1.equals(val1) shouldBe true
          val1 shouldBe val1
        }

        it("Should return true for Val objects with all properties identical") {
          val val1 =
            Val(
              value = "test",
              valType = ValType.FILE_NAME,
              description = "test description",
              name = "test name",
              highlightedTrait = HighlightTrait.HIGHLIGHTED,
            )
          val val2 =
            Val(
              value = "test",
              valType = ValType.FILE_NAME,
              description = "test description",
              name = "test name",
              highlightedTrait = HighlightTrait.HIGHLIGHTED,
            )

          val1.equals(val2) shouldBe true
          val1 shouldBe val2
        }

        it("Should return false for null") {
          val val1 = Val("test", ValType.FILE_NAME)

          val1.equals(null) shouldBe false
        }

        it("Should return false for objects of different types") {
          val val1 = Val("test", ValType.FILE_NAME)
          val other = "test"

          val1.equals(other) shouldBe false
        }

        it("Should return false for Val objects with different values") {
          val val1 = Val("test1", ValType.FILE_NAME)
          val val2 = Val("test2", ValType.FILE_NAME)

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
        }

        it("Should return false for Val objects with different types") {
          val val1 = Val("test", ValType.FILE_NAME)
          val val2 = Val("test", ValType.STRING_USER_AGNOSTIC)

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
        }

        it("Should return false for Val objects with different descriptions") {
          val val1 = Val("test", ValType.FILE_NAME, description = "desc1")
          val val2 = Val("test", ValType.FILE_NAME, description = "desc2")

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
        }

        it("Should return false for Val objects with different names") {
          val val1 = Val("test", ValType.FILE_NAME, name = "name1")
          val val2 = Val("test", ValType.FILE_NAME, name = "name2")

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
        }

        it("Should return false for Val objects with different highlight traits") {
          val val1 = Val("test", ValType.FILE_NAME, highlightedTrait = HighlightTrait.HIGHLIGHTED)
          val val2 = Val("test", ValType.FILE_NAME, highlightedTrait = null)

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
        }

        it("Should handle null values properly") {
          val val1 = Val(null, ValType.FILE_NAME)
          val val2 = Val(null, ValType.FILE_NAME)
          val val3 = Val("test", ValType.FILE_NAME)

          val1.equals(val2) shouldBe true
          val1 shouldBe val2
          val1.equals(val3) shouldBe false
          val1 shouldNotBe val3
        }

        it("Should handle mixed null and non-null descriptions") {
          val val1 = Val("test", ValType.FILE_NAME, description = null)
          val val2 = Val("test", ValType.FILE_NAME, description = "desc")
          val val3 = Val("test", ValType.FILE_NAME, description = null)

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
          val1.equals(val3) shouldBe true
          val1 shouldBe val3
        }

        it("Should handle mixed null and non-null names") {
          val val1 = Val("test", ValType.FILE_NAME, name = null)
          val val2 = Val("test", ValType.FILE_NAME, name = "name")
          val val3 = Val("test", ValType.FILE_NAME, name = null)

          val1.equals(val2) shouldBe false
          val1 shouldNotBe val2
          val1.equals(val3) shouldBe true
          val1 shouldBe val3
        }
      }
    }
  })

private fun foo1() {
  foo2()
}

fun foo2(): Unit = throw RuntimeException("foo-exc-msg-val")
